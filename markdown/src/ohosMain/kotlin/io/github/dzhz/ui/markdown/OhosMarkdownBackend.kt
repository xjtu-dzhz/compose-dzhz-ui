package io.github.dzhz.ui.markdown

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.Density
import com.hrm.latex.renderer.Latex
import com.hrm.latex.renderer.measure.LatexMeasurerState
import com.hrm.latex.renderer.model.LatexConfig
import kotlinx.collections.immutable.persistentListOf
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes as Block
import org.intellij.markdown.MarkdownTokenTypes as Token
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.MarkdownFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMMarkerProcessor
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.flavours.gfm.lexer._GFMLexer
import org.intellij.markdown.html.GeneratingProvider
import org.intellij.markdown.html.URI
import org.intellij.markdown.lexer.MarkdownLexer
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.LinkMap
import org.intellij.markdown.parser.MarkdownParser
import org.intellij.markdown.parser.sequentialparsers.SequentialParser
import org.intellij.markdown.parser.sequentialparsers.SequentialParserManager

/** 只启用 CPF 的 GFM 块解析。行内样式由 Compose 处理，链接时不需要 HTML 生成器和实体表。 */
private object GfmBlocks : MarkdownFlavourDescriptor {
    override val markerProcessorFactory = GFMMarkerProcessor.Factory
    override val sequentialParserManager = object : SequentialParserManager() {
        override fun getParserSequence(): List<SequentialParser> = emptyList()
    }

    override fun createInlinesLexer() = MarkdownLexer(_GFMLexer())

    override fun createHtmlGeneratingProviders(linkMap: LinkMap, baseURI: URI?): Map<IElementType, GeneratingProvider> =
        emptyMap()
}

private val headings = listOf(Block.ATX_1, Block.ATX_2, Block.ATX_3, Block.ATX_4, Block.ATX_5, Block.ATX_6)

/** 只让 GFM 切块。行内标记、数学定界符、链接和图片仍走 UI 库原有的处理。 */
internal fun parseBlocks(text: String, parseMath: Boolean = true): List<MdBlock> {
    if (text.isBlank()) return emptyList()
    val source = text.replace("\r\n", "\n")
    val parser = MarkdownParser(GfmBlocks, cancellationToken = CancellationToken.NonCancellable)
    val document = parser.parse(Block.MARKDOWN_FILE, source as CharSequence, parseInlines = false)
    val out = persistentListOf<MdBlock>().builder()
    fun ASTNode.raw() = source.substring(startOffset, endOffset)
    fun ASTNode.cells() = children.filter { it.type == GFMTokenTypes.CELL }.map { it.raw().trim() }

    for (node in document.children) {
        val kind = node.type
        when {
            kind == Token.EOL -> continue
            kind == Token.HORIZONTAL_RULE -> out.add(MdBlock.Rule)
            kind in headings -> {
                val title = node.children.firstOrNull { it.type == Token.ATX_CONTENT }?.raw()?.trim().orEmpty()
                out.add(MdBlock.Heading(headings.indexOf(kind) + 1, title))
            }
            kind == Block.SETEXT_1 || kind == Block.SETEXT_2 -> {
                val title = node.raw().substringBeforeLast('\n').trim()
                out.add(MdBlock.Heading(if (kind == Block.SETEXT_1) 1 else 2, title))
            }
            kind == Block.CODE_FENCE -> {
                val language = node.children.firstOrNull { it.type == Token.FENCE_LANG }?.raw()?.trim().orEmpty()
                val end = node.children.lastOrNull { it.type == Token.CODE_FENCE_END }?.startOffset ?: node.endOffset
                val code = source.substring(node.startOffset, end).substringAfter('\n', "").trimEnd('\n')
                out.add(MdBlock.Code(code, language))
            }
            kind == GFMElementTypes.TABLE -> {
                val header = node.children.firstOrNull { it.type == GFMElementTypes.HEADER }?.cells().orEmpty()
                val rows = node.children.filter { it.type == GFMElementTypes.ROW }.map { it.cells() }
                if (header.isEmpty()) out.addAll(parseBasicBlocks(node.raw(), parseMath))
                else out.add(MdBlock.Table(header, rows))
            }
            // 保留应用的列表缩进、任务项、引用及分行公式语义。
            else -> out.addAll(parseBasicBlocks(node.raw(), parseMath))
        }
    }
    return out.build()
}

/** CPF LaTeX 1.4 提供测量和排版，行内占位由 Compose 按当前窗口密度计算。 */
internal fun LatexMeasurerState.inlineFormula(
    tex: String, config: LatexConfig, dark: Boolean, density: Density,
): InlineTextContent? {
    val size = measure(tex, config, dark) ?: return null
    if (size.widthPx <= 0f || size.heightPx <= 0f || !size.widthPx.isFinite() || !size.heightPx.isFinite()) return null
    val box = with(density) {
        Placeholder(size.widthPx.toSp(), size.heightPx.toSp(), PlaceholderVerticalAlign.TextCenter)
    }
    return InlineTextContent(box) { Latex(tex, config = config, isDarkTheme = dark) }
}

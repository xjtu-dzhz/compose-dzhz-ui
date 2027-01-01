package io.github.dzhz.ui.markdown

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.dzhz.ui.platform.LocalMemoryPressure
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withAnnotation
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.hrm.latex.parser.LatexParser
import com.hrm.latex.parser.model.LatexNode
import com.hrm.latex.renderer.Latex
import com.hrm.latex.renderer.measure.rememberLatexMeasurer
import com.hrm.latex.renderer.model.LatexConfig
import com.hrm.latex.renderer.model.LatexTheme
import io.github.dzhz.ui.effect.BlurRevealState
import io.github.dzhz.ui.effect.blurReveal
import io.github.dzhz.ui.effect.head
import io.github.dzhz.ui.effect.rememberLine
import io.github.dzhz.ui.effect.rememberRevealQueue
import io.github.dzhz.ui.effect.revealBlock
import io.github.dzhz.ui.lists.SectionDivider
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay

/**
 * 轻量 Markdown 渲染器（按主流实现自写）。覆盖 LLM 回复常见语法：
 * 标题 #~######、**粗** *斜* ***粗斜*** ~~删除~~ `行内码` [链接](url)、
 * 代码块 ```、引用 >、有序/无序列表（含缩进嵌套）、分隔线 ---、表格、
 * 独占一行的 https 图片。
 * 公式（行内 $…$ \(…\)，块级 $$…$$ \[…\]）由 huarangmeng/latex 排版，失败或流式输出中显示源码。
 */
@Composable
fun MarkdownText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    onLink: (String) -> Unit = {},
    /** 内联图的取图引擎（见 [MarkdownImageLoader]）：默认没有 ⇒ 图退成一行可点的链接。 */
    images: MarkdownImageLoader = MarkdownImageLoader.None,
    /** 为 false 时跳过块级和行内公式解析。 */
    typesetMath: Boolean = true,
    /** 正文字号；标题不会比它小。思考块传小一号的，和流式阶段的纯文本一致。 */
    bodyStyle: TextStyle = DzhzTheme.type.body,
    /** 还在生成：新到的几个字先糊后清，已经在的不动。代码块、公式和表格不加。 */
    reveal: Boolean = false,
) {
    val blocks = rememberMarkdownBlocks(text, typesetMath) ?: return
    // 小字正文里标题不放大，只加粗
    val compact = bodyStyle.fontSize < DzhzTheme.type.body.fontSize
    // 文本停止变化后才排版公式，排版过就不再退回源码
    var stableText by remember { mutableStateOf(text) }
    var typesetOnce by remember { mutableStateOf(false) }
    val mathLive = typesetMath && (typesetOnce || text == stableText)
    if (typesetMath) {
        LaunchedEffect(text) {
            if (text != stableText) { delay(MATH_SETTLE_MS); stableText = text }
        }
        LaunchedEffect(mathLive) { if (mathLive) typesetOnce = true }
    }
    // 链接回调做成稳定引用，否则每次重组 onLink 是新 lambda，下面按块缓存的 AnnotatedString 全部失效
    val currentOnLink = rememberUpdatedState(onLink)
    val linkHandler = remember { { url: String -> currentOnLink.value(url) } }
    val linkColor = DzhzTheme.colors.accent
    val errorColor = DzhzTheme.colors.danger
    val codeBg = DzhzTheme.colors.ink.copy(alpha = 0.08f)
    val quoteColor = DzhzTheme.colors.muted

    // 正文放松行距（照 my_blog 的 post-md：行高约 1.8、字距 0.01em）；思考块那种小字保持紧凑
    val body = if (compact) bodyStyle else bodyStyle.copy(
        lineHeight = bodyStyle.fontSize * BODY_LINE_HEIGHT,
        letterSpacing = 0.01.em,
    )
    val accent = DzhzTheme.colors.accent
    // 第一次显示时已经有不少字的（滚出屏幕又滚回来、打开历史），那些直接清楚；之后新长出来的块才从头显
    // 从没生成过的（历史消息）不排队
    val live = remember { booleanArrayOf(false) }.also { if (reveal) it[0] = true }[0]
    val queue = if (live) rememberRevealQueue(reveal, settledBlocks = remember { if (text.length <= RevealFromStart) 0 else blocks.size }) else null
    MarkdownColumn(modifier) {
        blocks.forEachIndexed { index, block ->
            // 块前留白按类型给：标题前空得多、同一列表里的项挨得紧（spacedBy 一刀切 4dp 时标题贴着上一段）
            if (index > 0) Spacer(Modifier.height(if (compact) 4.dp else blockGap(blocks[index - 1], block)))
            // 文字逐个字放；其余的块等前面的字放完，整块淡入
            val line = if (queue != null && block.revealsByGlyph) key(index) { queue.rememberLine(index) } else null
            val whole = if (queue != null && line == null) key(index) { Modifier.revealBlock(queue, index) } else Modifier
            when (block) {
                is MdBlock.Heading -> MdHeading(
                    block.level, compact, body, color, accent, if (line == null) Modifier else Modifier.graphicsLayer { alpha = line.head },
                ) { style, headingColor ->
                    MdText(
                        mathLive, rememberInline(block.text, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), reveal = line,
                        color = headingColor, style = style, fontWeight = if (compact) FontWeight.Bold else FontWeight.Medium,
                        textAlign = if (!compact && block.level == 1) TextAlign.Center else null,
                        modifier = if (!compact && block.level == 1) Modifier.fillMaxWidth() else Modifier,
                    )
                }
                is MdBlock.Bullet -> ListRow(block.indent, "•", body, accent, line) {
                    MdText(mathLive, rememberInline(block.text, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), reveal = line, color = color,
                        style = body, modifier = Modifier.weight(1f))
                }
                is MdBlock.Task -> ListRow(block.indent, if (block.checked) "☑" else "☐", body, accent, line) {
                    MdText(
                        mathLive, rememberInline(block.text, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), reveal = line,
                        color = if (block.checked) DzhzTheme.colors.muted else color,
                        style = body,
                        textDecoration = if (block.checked) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                is MdBlock.Numbered -> ListRow(block.indent, "${block.num}.", body, accent, line) {
                    MdText(mathLive, rememberInline(block.text, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), reveal = line, color = color,
                        style = body, modifier = Modifier.weight(1f))
                }
                // 引用：大圆角浅底色块，左侧一根圆头的主题色短条，不描边
                is MdBlock.Quote -> Row(
                    (if (line == null) Modifier else Modifier.graphicsLayer { alpha = line.head }).fillMaxWidth().height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.06f))
                        .padding(start = 10.dp, top = 10.dp, end = 14.dp, bottom = 10.dp),
                ) {
                    Box(Modifier.padding(vertical = 4.dp).width(4.dp).fillMaxHeight()
                        .background(accent.copy(alpha = 0.45f), RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(10.dp))
                    MdText(mathLive, rememberInline(block.text, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), reveal = line, color = quoteColor,
                        style = if (compact) DzhzTheme.type.small
                        else DzhzTheme.type.small.let { it.copy(lineHeight = it.fontSize * BODY_LINE_HEIGHT) })
                }
                // 还在往外冒字时先不上色，停稳了一次染好
                is MdBlock.Code -> CodeBlock(block.text, whole, block.language.takeIf { !typesetMath || mathLive }.orEmpty(), codeBg, color)
                MdBlock.Rule -> SectionDivider(0.dp, 0.dp, whole.padding(vertical = 4.dp))
                is MdBlock.Table -> Column(
                    whole.fillMaxWidth()
                        .background(DzhzTheme.colors.ink.copy(alpha = 0.04f), ContinuousRoundedShape(Corners.Block))
                        .then(if (block.headers.size > SQUEEZED_COLUMNS) Modifier.wideTable(block.headers.size) else Modifier)
                        .padding(vertical = 4.dp)
                ) {
                    val cols = block.headers.size.coerceAtLeast(1)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)) {
                        block.headers.forEach { h ->
                            MdText(mathLive, rememberInline(h, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), color = color, fontWeight = FontWeight.Bold,
                                style = DzhzTheme.type.note,
                                modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
                        }
                    }
                    SectionDivider(0.dp, 0.dp)
                    block.rows.forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
                            for (ci in 0 until cols) {
                                MdText(mathLive, rememberInline(row.getOrElse(ci) { "" }, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), color = color,
                                    style = DzhzTheme.type.note,
                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
                            }
                        }
                    }
                }
                is MdBlock.Para -> MdText(mathLive, rememberInline(block.text, linkColor, codeBg, errorColor, linkHandler, parseMath = typesetMath), reveal = line, color = color,
                    style = body)
                is MdBlock.Math -> Box(whole) { MathBlock(block.tex, block.raw, color, codeBg, mathLive) }
                is MdBlock.Image -> Box(whole) { MdImage(block.alt, block.url, images, linkColor, onClick = { linkHandler(block.url) }) }
            }
        }
    }
}

@Composable
private fun MarkdownColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val density = LocalDensity.current
    val cache = if (LocalMemoryPressure.current) null else remember(density.density, density.fontScale) { MarkdownCache() }
    CompositionLocalProvider(LocalMarkdownCache provides cache) {
        Column(modifier, content = content)
    }
}

/** 里面是一行行文字，能逐个字放。 */
private val MdBlock.revealsByGlyph: Boolean
    get() = this is MdBlock.Heading || this is MdBlock.Bullet || this is MdBlock.Task || this is MdBlock.Numbered || this is MdBlock.Quote || this is MdBlock.Para

@Composable
private fun ListRow(indent: Int, marker: String, style: TextStyle, markerColor: Color, reveal: BlurRevealState?, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = (indent.coerceIn(0, 4) * 16).dp)) {
        Text("$marker ", style = style, color = markerColor, modifier = if (reveal == null) Modifier else Modifier.graphicsLayer { alpha = reveal.head })
        content()
    }
}

/** 正文行高倍数：中文正文行距常取字号的 0.5～1 倍（行高 1.5～2.0），手机上对话取偏紧的 1.6，一屏多放几行。 */
private const val BODY_LINE_HEIGHT = 1.6f

/** 第一次显示时不超过这么多字的算刚开始生成，从头由糊变清。 */
private const val RevealFromStart = 24

/**
 * 块前留白：标题前空得多（层级越高越多），同一列表的相邻项挨得紧，其余段落之间 8dp（约半行）。
 * 照 my_blog 的 post-md：h2 前 2.6em、h3 前 38px、p 14px、li 5px，按手机正文换算后收紧。
 */
private fun blockGap(prev: MdBlock, next: MdBlock): Dp {
    fun isList(b: MdBlock) = b is MdBlock.Bullet || b is MdBlock.Numbered || b is MdBlock.Task
    return when {
        next is MdBlock.Heading -> when (next.level) { 1 -> 18.dp; 2 -> 16.dp; 3 -> 14.dp; else -> 10.dp }
        prev is MdBlock.Heading -> 6.dp
        isList(prev) && isList(next) -> 3.dp
        else -> 8.dp
    }
}

/**
 * 标题：字重统一中等，靠字号和留白分层级，不靠加粗（my_blog：h1–h5 都是 520）。
 * H1 居中、下面一道渐变细线；H2 不加装饰；H3 左侧一小段主题色短横；H4 实心圆点；H5 空心圆点；H6 正文大小、次要色。
 */
@Composable
private fun MdHeading(
    level: Int,
    compact: Boolean,
    body: TextStyle,
    color: Color,
    accent: Color,
    modifier: Modifier,
    text: @Composable (TextStyle, Color) -> Unit,
) {
    if (compact) { text(body, color); return }
    val size = body.fontSize
    fun style(scale: Float) = body.copy(fontSize = size * scale, lineHeight = size * scale * 1.35f, letterSpacing = (-0.01).em)
    when (level) {
        1 -> Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            text(style(1.45f), color)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(48.dp).height(2.dp).background(
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.2f), accent, accent.copy(alpha = 0.2f))),
                RoundedCornerShape(1.dp),
            ))
        }
        2 -> text(style(1.3f), color)
        3, 4, 5 -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            when (level) {
                3 -> Box(Modifier.width(10.dp).height(2.dp).background(accent.copy(alpha = 0.48f), RoundedCornerShape(1.dp)))
                4 -> Box(Modifier.size(8.dp).background(accent, CircleShape))
                else -> Box(Modifier.size(8.dp).border(2.dp, accent, CircleShape))
            }
            Spacer(Modifier.width(8.dp))
            text(style(when (level) { 3 -> 1.16f; 4 -> 1.07f; else -> 1.03f }), color)
        }
        else -> text(style(1f), DzhzTheme.colors.muted)
    }
}

internal sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Bullet(val text: String, val indent: Int) : MdBlock
    data class Task(val checked: Boolean, val text: String, val indent: Int) : MdBlock
    data class Numbered(val num: Int, val text: String, val indent: Int) : MdBlock
    data class Quote(val text: String) : MdBlock
    /** [language] 是围栏后面写的那个词。 */
    data class Code(val text: String, val language: String = "") : MdBlock
    data object Rule : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data class Para(val text: String) : MdBlock
    /** 块级公式；[raw] 为含定界符的原文。 */
    data class Math(val tex: String, val raw: String) : MdBlock
    /** 独占一行的图片 `![说明](https://…)`。行内夹在文字里的图片仍按链接显示。 */
    data class Image(val alt: String, val url: String) : MdBlock
}

private val imageLineRe = Regex("""^!\[([^\]]*)]\((https://[^)\s]+)\)$""")

private val tableSepCharsRe = Regex("""[\s|:-]""")

private fun isTableSep(line: String): Boolean =
    line.contains("-") && line.replace(tableSepCharsRe, "").isEmpty()

private fun splitCells(line: String): List<String> =
    line.trim().trim('|').split("|").map { it.trim() }

private val headingRe = Regex("""^(#{1,6})\s+(.*)""")
private val bulletRe = Regex("""^[-*+]\s+(.*)""")
private val numberedRe = Regex("""^(\d+)[.)]\s+(.*)""")
private val ruleRe = Regex("""^(-{3,}|\*{3,}|_{3,})$""")
private val taskRe = Regex("""^\[([ xX])]\s+(.*)""")

// 流式切段和基础解析必须对同一行作出相同判断，避免把代码内的空行当成提交边界。
private fun String.openingFence(): String? {
    val line = trimStart()
    if (!line.startsWith("```") && !line.startsWith("~~~")) return null
    val fence = line.takeWhile { it == line[0] }
    return fence.takeUnless { line[0] == '`' && line.indexOf('`', fence.length) >= 0 }
}

private fun String.closesFence(fence: String): Boolean =
    trim().let { line -> line.length >= fence.length && line.all { it == fence[0] } }

/** 单个文档串行使用。只扫描新完成的行，改写或回退时丢弃旧进度。 */
internal class GrowingBlocks(private val parseMath: Boolean) {
    private var previous = ""
    private var committed = 0
    private var scanned = 0
    private var blocks = emptyList<MdBlock>()
    private var fence: String? = null
    private var language = ""
    private var bodyStart = 0

    fun parse(text: String): List<MdBlock> {
        if (!text.startsWith(previous)) {
            committed = 0
            scanned = 0
            blocks = emptyList()
            fence = null
        }
        previous = text
        var cut = committed
        while (true) {
            val end = text.indexOf('\n', scanned)
            if (end < 0) break
            val line = text.substring(scanned, end).trim()
            val marker = fence
            val opening = if (marker == null) line.openingFence() else null
            when {
                marker != null -> if (line.closesFence(marker)) {
                    fence = null
                    cut = end + 1
                }
                opening != null -> {
                    cut = scanned
                    fence = opening
                    language = line.drop(opening.length).trim()
                    bodyStart = end + 1
                }
                line.isEmpty() -> cut = end + 1
                // 表格、引用和未闭合公式可能跨行，后续内容一起留到空行再提交。
                scanned == cut && !line.startsWith('|') && !line.startsWith('>') &&
                    (!parseMath || ("$$" !in line && "\\[" !in line)) -> cut = end + 1
            }
            scanned = end + 1
        }
        if (cut > committed) {
            blocks = blocks + parseBlocks(text.substring(committed, cut), parseMath)
            committed = cut
        }
        val marker = fence
        if (marker != null) {
            // 当前最后一行可能暂时是闭合围栏，追加字符后又变回代码。
            val end = if (text.substring(scanned).closesFence(marker)) scanned else text.length
            val code = text.substring(bodyStart, end).replace("\r\n", "\n").trimEnd('\n')
            return blocks + MdBlock.Code(code, language)
        }
        if (cut == text.length) return blocks
        val tail = parseBlocks(text.substring(cut), parseMath)
        return if (blocks.isEmpty()) tail else blocks + tail
    }
}

internal fun parseBlocks(text: String, parseMath: Boolean = true): List<MdBlock> {
    if (text.isBlank()) return emptyList()
    val out = ArrayList<MdBlock>()
    val lines = text.replace("\r\n", "\n").split("\n")
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val line = raw.trimStart()
        val indent = (raw.length - line.length) / 2
        if (line.isEmpty()) {
            i++
            continue
        }
        val first = line.first()
        val fence = line.openingFence()

        // 表格：| 表头 | 行，下一行是 | --- | --- | 分隔
        if (line.startsWith("|") && i + 1 < lines.size && isTableSep(lines[i + 1].trim())) {
            val headers = splitCells(line)
            var j = i + 2
            val rows = ArrayList<List<String>>()
            while (j < lines.size && lines[j].trimStart().startsWith("|")) {
                rows.add(splitCells(lines[j].trim())); j++
            }
            out.add(MdBlock.Table(headers, rows))
            i = j
            continue
        }

        when {
            first == '!' && imageLineRe.matches(line.trimEnd()) -> {
                val m = imageLineRe.find(line.trimEnd())!!
                out.add(MdBlock.Image(m.groupValues[1], m.groupValues[2]))
            }
            fence != null -> {
                val language = line.drop(fence.length).trim()
                val sb = StringBuilder()
                i++
                while (i < lines.size && !lines[i].closesFence(fence)) {
                    sb.appendLine(lines[i]); i++
                }
                out.add(MdBlock.Code(sb.toString().trimEnd('\n'), language))
            }
            first in "-*_" && ruleRe.matches(line) -> out.add(MdBlock.Rule)
            first == '#' && headingRe.matches(line) -> {
                val m = headingRe.find(line)!!
                out.add(MdBlock.Heading(m.groupValues[1].length, m.groupValues[2]))
            }
            line.startsWith(">") -> {
                // 连着的几行是同一段引用，空的 > 是里面的空行
                val quoted = mutableListOf(line)
                while (i + 1 < lines.size && lines[i + 1].trimStart().startsWith(">")) quoted.add(lines[++i].trimStart())
                out.add(MdBlock.Quote(quoted.joinToString("\n") { it.removePrefix(">").trim() }.trim('\n')))
            }
            first in "-*+" && bulletRe.matches(line) -> {
                val t = bulletRe.find(line)!!.groupValues[1]
                val task = taskRe.find(t)
                if (task != null)
                    out.add(MdBlock.Task(task.groupValues[1].equals("x", true), task.groupValues[2], indent))
                else out.add(MdBlock.Bullet(t, indent))
            }
            first.isDigit() && numberedRe.matches(line) -> {
                val m = numberedRe.find(line)!!
                out.add(MdBlock.Numbered(m.groupValues[1].toIntOrNull() ?: 1, m.groupValues[2], indent))
            }
            parseMath -> i = parseParaWithMath(lines, i, out)
            else -> out.add(MdBlock.Para(line.trimEnd()))
        }
        i++
    }
    return out
}

// 块级公式开头 $$ / \[（不含 \\[ 与 \$）
private val displayOpenRe = Regex("""(?<!\\)(\$\$|\\\[)""")

private val inlineCodeRe = Regex("`[^`]*`")

/** 解析段落行并切出其中的块级公式，返回最后消费的行号；未闭合的定界符按普通文字处理。 */
private fun parseParaWithMath(lines: List<String>, start: Int, out: MutableList<MdBlock>): Int {
    var i = start
    var rest = lines[i].trim()
    if (rest.length > MAX_MATH_LINE || ("$$" !in rest && "\\[" !in rest)) { out.add(MdBlock.Para(rest)); return i }
    while (true) {
        val code = inlineCodeRe.findAll(rest).map { it.range }.toList()
        val m = displayOpenRe.findAll(rest).firstOrNull { o -> code.none { o.range.first in it } }
        if (m == null) {
            if (rest.isNotBlank()) out.add(MdBlock.Para(rest))
            return i
        }
        val open = m.value
        val close = if (open == "$$") "$$" else "\\]"
        val sb = StringBuilder()
        var body = rest.substring(m.range.last + 1)
        var idx = body.indexOf(close)
        var j = i
        // 跨行找结束定界符，遇空行、代码围栏、标题即放弃
        while (idx < 0 && j + 1 < lines.size && !lines[j + 1].isMathStop()) {
            sb.append(body).append('\n')
            j++
            body = lines[j]
            idx = body.indexOf(close)
        }
        if (idx < 0) {
            out.add(MdBlock.Para(rest))
            return i
        }
        i = j
        val before = rest.substring(0, m.range.first).trim()
        if (before.isNotEmpty()) out.add(MdBlock.Para(before))
        sb.append(body, 0, idx)
        val tex = sb.toString().trim()
        if (tex.isNotEmpty()) out.add(MdBlock.Math(tex, open + sb + close))
        rest = body.substring(idx + close.length).trim()
    }
}

private fun String.isMathStop(): Boolean = trimStart().let { it.isBlank() || it.openingFence() != null || headingRe.matches(it) }

/** 这么多列以内平分宽度，再多每列至少 [COLUMN_WIDTH]，放不下就横着滑。 */
private const val SQUEEZED_COLUMNS = 4
private val COLUMN_WIDTH = 72.dp

@Composable
private fun Modifier.wideTable(columns: Int): Modifier = clip(ContinuousRoundedShape(Corners.Block))
    .ownsHorizontalDrag().horizontalScroll(rememberScrollState())
    // 横滑的容器不限宽，最小宽度仍是外面给的那么宽
    .layout { measurable, constraints ->
        val width = maxOf(constraints.minWidth, (COLUMN_WIDTH * columns).roundToPx())
        val table = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(width, table.height) { table.place(0, 0) }
    }

// 顺序即优先级：图片 | ***粗斜*** | **粗** | ~~删除~~ | `码` | *斜* | _斜_ | [文字](链接) | 网址 | 行内公式
private const val INLINE_BASE =
    """!\[([^\]]*)]\(([^)]+)\)""" +          // 1 img-alt, 2 img-url
        """|\*\*\*(.+?)\*\*\*""" +           // 3 bold-italic
        """|\*\*(.+?)\*\*""" +               // 4 bold
        """|~~(.+?)~~""" +                   // 5 strike
        """|`([^`]+)`""" +                   // 6 code
        """|\*(?!\s)(.+?)(?<!\s)\*""" +     // 7 italic：两头是空格的是乘号
        // 8 italic：挨着字母、数字的是文件名和网址里的下划线
        """|(?<![\p{L}\p{N}_])_(?!\s)(.+?)(?<!\s)_(?![\p{L}\p{N}_])""" +
        """|\[([^\]]+)]\(([^)]+)\)""" +     // 9 link-text, 10 link-url
        // 11 直接写出来的网址：只认 ASCII，后面紧跟的中文不算；* 留给强调
        """|(?<![A-Za-z0-9])(https?://[A-Za-z0-9\-._~:/?#\[\]@!$&'()+,;=%]+)"""
private val inlineNoMathRe = Regex(INLINE_BASE)
private val inlineRe = Regex(
    INLINE_BASE +
        // 12 行内公式 $…$：紧挨 $ 的不能是空格，免得把「$5 和 $10」这种美元金额当公式
        """|\$(?! )([^$\n]+?)(?<! )\$""" +
        """|\\\((.+?)\\\)"""                 // 13 行内公式 \(…\)
)

/**
 * 仅允许 http(s) / mailto / tel scheme。其他（javascript: / data: / file: / intent: ...）
 * 一律不形成可点击 LinkAnnotation——模型被 prompt injection 注入的恶意 URL 不该被执行。
 */
private fun isSafeLinkScheme(url: String): Boolean {
    val s = url.trim()
    if (s.isEmpty()) return false
    // 纯相对路径或井号锚点——onLink 调用方负责解析
    if (s.startsWith("#") || s.startsWith("/") || s.startsWith("?")) return true
    val scheme = s.substringBefore(":", missingDelimiterValue = "").lowercase()
    if (scheme.isEmpty()) return true   // 没 scheme 默认相对 URL
    return when (scheme) {
        "http", "https", "mailto", "tel" -> true
        else -> false
    }
}

/**
 * 行内样式按文本缓存。流式输出时每次只有最后一两个块在变，前面已经定型的块
 * 直接复用上次构建的 AnnotatedString，不再每次重组都整段重跑行内正则。
 */
@Composable
private fun rememberInline(
    s: String,
    linkColor: Color,
    codeBg: Color,
    errorColor: Color,
    onLink: (String) -> Unit,
    parseMath: Boolean,
): AnnotatedString {
    val words = LocalMarkdownWords.current
    return remember(s, linkColor, codeBg, errorColor, onLink, parseMath, words) {
        inlineMarkdown(s, linkColor, codeBg, errorColor, onLink, parseMath = parseMath, words = words)
    }
}

internal fun inlineMarkdown(
    s: String, linkColor: Color, codeBg: Color, errorColor: Color, onLink: (String) -> Unit,
    depth: Int = 0,
    parseMath: Boolean = true,
    words: MarkdownWords = MarkdownWords(),
): AnnotatedString = buildAnnotatedString {
    if (depth >= 16 || (s.none { it in "*_~[`$\\" } && "://" !in s)) { append(s); return@buildAnnotatedString }
    fun nested(text: String) = inlineMarkdown(text, linkColor, codeBg, errorColor, onLink, depth + 1, parseMath, words)
    fun link(url: String, label: String) = withLink(LinkAnnotation.Clickable(
        tag = url,
        styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
        linkInteractionListener = { onLink(url) }
    )) { append(label) }
    var last = 0
    for (m in (if (!parseMath || s.length > MAX_MATH_LINE) inlineNoMathRe else inlineRe).findAll(s)) {
        if (m.range.first > last) append(s.substring(last, m.range.first))
        val g = m.groupValues
        when {
            // 夹在文字里的图片不内嵌（会把一行字撑开），显示成可点的链接
            g[2].isNotEmpty() -> if (isSafeLinkScheme(g[2])) {
                withLink(LinkAnnotation.Clickable(
                    tag = g[2],
                    styles = TextLinkStyles(SpanStyle(color = linkColor)),
                    linkInteractionListener = { onLink(g[2]) }
                )) { append("🖼 ${g[1].ifBlank { words.picture }}") }
            } else {
                withStyle(SpanStyle(color = linkColor)) { append("🖼 ${g[1].ifBlank { words.picture }}") }
            }
            g.size > 12 && (g[12].isNotEmpty() || g[13].isNotEmpty()) -> {
                val tex = g[12].ifEmpty { g[13] }.trim()
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                    withAnnotation(TEX_TAG, tex) { appendInlineContent(TEX_ID_PREFIX + tex, m.value) }
                }
            }
            g[3].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) { append(nested(g[3])) }
            g[4].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(nested(g[4])) }
            g[5].isNotEmpty() -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(nested(g[5])) }
            g[6].isNotEmpty() -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) { append(" ${g[6]} ") }
            g[7].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(nested(g[7])) }
            g[8].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(nested(g[8])) }
            g[9].isNotEmpty() -> {
                val url = g[10]
                if (!isSafeLinkScheme(url)) {
                    // 文本照常显示，URL 标为「被阻止」并用 error 色渲染——不形成可点击 LinkAnnotation。
                    withStyle(SpanStyle(color = errorColor)) {
                        append("[${g[9]}（${words.linkBlocked}）]")
                    }
                } else {
                    link(url, g[9])
                }
            }
            g[11].isNotEmpty() -> {
                val url = g[11].withoutTrailingMarks()
                if (url.endsWith("://")) append(url) else link(url, url)
                last = m.range.first + url.length
                continue
            }
        }
        last = m.range.last + 1
    }
    if (last < s.length) append(s.substring(last))
}

/** 网址末尾的标点是句子的；右括号只有在网址里有左括号和它配对时才算网址的。 */
private fun String.withoutTrailingMarks(): String {
    var end = length
    while (end > 0) {
        val c = this[end - 1]
        val open = when (c) { ')' -> '('; ']' -> '['; else -> null }
        val extra = if (open == null) c in ".,;:!?'" else (0 until end).count { this[it] == c } > (0 until end).count { this[it] == open }
        if (!extra) break
        end--
    }
    return substring(0, end)
}

private const val TEX_TAG = "agent-tex"
private const val TEX_ID_PREFIX = "tex:"
/** 文本静止多久后排版公式。 */
private const val MATH_SETTLE_MS = 600L
/** 超长的行不识别公式（扫描最坏平方级）。 */
private const val MAX_MATH_LINE = 10_000
/** 超长公式不排版，直接显示源码。 */
private const val MAX_TEX_LENGTH = 2000
/** Android 用 ICU 正则：未转义的 } 会抛 PatternSyntaxException，必须写成 \} */
private val envRe = Regex("""\\(begin|end)\{([^}]*)\}""")

/** 行内公式源码（去重）。 */
internal fun inlineTexOf(s: AnnotatedString): List<String> =
    s.getStringAnnotations(TEX_TAG, 0, s.length).map { it.item }.distinct()

/** 长度合适、环境配对、无错误诊断且不含未知命令 / 错误节点时才可排版。 */
internal fun texParses(tex: String): Boolean = tex.isNotBlank() && tex.length <= MAX_TEX_LENGTH && envBalanced(tex) && runCatching {
    val r = LatexParser().parseWithDiagnostics(tex)
    r.errors.isEmpty() && !r.document.hasUnrenderable()
}.getOrDefault(false)

private fun envBalanced(tex: String): Boolean {
    val stack = ArrayList<String>()
    for (m in envRe.findAll(tex)) {
        val name = m.groupValues[2]
        if (m.groupValues[1] == "begin") stack.add(name)
        else if (stack.removeLastOrNull() != name) return false
    }
    return stack.isEmpty()
}

private fun LatexNode.hasUnrenderable(depth: Int = 0): Boolean =
    this is LatexNode.Command || this is LatexNode.Error ||
        (depth < 64 && children().any { it.hasUnrenderable(depth + 1) })

private fun mathConfig(color: Color, fontSize: TextUnit) = LatexConfig(
    fontSize = fontSize,
    theme = LatexTheme.light(color = color, backgroundColor = Color.Transparent),
)

/** 行内 Markdown 文本，行内公式经 inlineContent 排版。 */
@Composable
private fun MdText(
    live: Boolean,
    text: AnnotatedString,
    /** 新字由糊变清；表格传 null。 */
    reveal: BlurRevealState? = null,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
) {
    val texes = remember(text) { inlineTexOf(text) }
    if (texes.isEmpty()) {
        Text(text, color = color, style = style, fontWeight = fontWeight,
            textDecoration = textDecoration, textAlign = textAlign, onTextLayout = { reveal?.onTextLayout(it) },
            modifier = if (reveal == null) modifier else modifier.blurReveal(reveal))
        return
    }
    val config = remember(color, style.fontSize) { mathConfig(color, style.fontSize) }
    val measurer = rememberLatexMeasurer(config)
    val dark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    // CPF 的占位符只捕获公式、颜色和尺寸，不保留创建它的测量器。
    val cache = LocalMarkdownCache.current
    val content: Map<String, InlineTextContent> = remember(texes, measurer, config, density, dark, live) {
        if (!live) emptyMap() else texes.mapNotNull { tex ->
            fun measure(): InlineTextContent? {
                if (!texParses(tex)) return null
                return runCatching { measurer.inlineFormula(tex, config, dark, density) }.getOrNull()
            }
            val item = if (cache == null || !cacheInlineFormula) measure()
            else cache.inline.getOrCompute(FormulaKey(tex, color, style.fontSize, dark), ::measure)
            item?.let { TEX_ID_PREFIX + tex to it }
        }.toMap()
    }
    // 带行内公式的整段一起出现：公式不是字，没法逐个放
    if (reveal != null) SideEffect { reveal.measured(1) }
    // 缺 content 的公式显示 alternateText（源码）
    BasicText(
        text,
        modifier = if (reveal == null) modifier else modifier.graphicsLayer { alpha = reveal.head },
        style = style.merge(color = color, fontWeight = fontWeight, textDecoration = textDecoration, textAlign = textAlign ?: TextAlign.Unspecified),
        inlineContent = content,
    )
}

/**
 * 一块公式：能排版就居中画，太宽的左右滑；不能就显示源码 [raw]（含定界符）。
 *
 * @param live false 时先不排版，只显示源码：正在一个字一个字往外冒的时候用
 */
@Composable
fun MathBlock(tex: String, raw: String = tex, color: Color = DzhzTheme.colors.ink, background: Color = DzhzTheme.colors.fill, live: Boolean = true) {
    val fontSize = DzhzTheme.type.body.fontSize
    val config = remember(color, fontSize) { mathConfig(color, fontSize * 1.1f) }
    val measurer = rememberLatexMeasurer(config)
    val dark = LocalIsDarkTheme.current
    val cache = LocalMarkdownCache.current
    val density = LocalDensity.current
    val ok = remember(tex, measurer, config, density, dark, live) {
        fun measure() = texParses(tex) && runCatching { measurer.measure(tex, config, dark) != null }.getOrDefault(false)
        when {
            !live || tex.length > MAX_TEX_LENGTH -> false
            cache == null -> measure()
            // 字体可能尚未就绪，只复用确认成功的测量结果。
            else -> cache.displays.getOrCompute(FormulaKey(tex, color, fontSize, dark)) {
                if (measure()) true else null
            } == true
        }
    }
    val scroll = rememberScrollState()
    if (ok) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val minW = maxWidth
            Column {
                Box(
                    Modifier.ownsHorizontalDrag().horizontalScroll(scroll).widthIn(min = minW).padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Latex(tex, config = config, isDarkTheme = dark)
                }
                HorizontalScrollHint(scroll, color)
            }
        }
    } else {
        Column {
            Box(
                Modifier.fillMaxWidth()
                    .background(background, RoundedCornerShape(6.dp))
                    .ownsHorizontalDrag().horizontalScroll(scroll)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(raw, color = color, style = DzhzTheme.type.note,
                    fontFamily = FontFamily.Monospace)
            }
            HorizontalScrollHint(scroll, color)
        }
    }
}

/** 图片由 [MarkdownImageLoader] 加载，拿不到就退成一行可点的链接。 */
@Composable
private fun MdImage(alt: String, url: String, images: MarkdownImageLoader, linkColor: Color, onClick: () -> Unit) {
    val words = LocalMarkdownWords.current
    var bitmap by remember(url, images) { mutableStateOf(images.cached(url)) }
    var failed by remember(url, images) { mutableStateOf(images.hasFailed(url)) }
    // 外链图片点了才加载：网页、资料里藏的指令能让模型把数据拼进图片地址，自动加载就等于自动发出去
    var allowed by remember(url, images) { mutableStateOf(bitmap != null) }
    LaunchedEffect(url, images, allowed) {
        if (allowed && bitmap == null && !failed) {
            bitmap = images.load(url)
            failed = bitmap == null
        }
    }
    val bmp = bitmap
    when {
        images === MarkdownImageLoader.None -> Text(
            "🖼 ${alt.ifBlank { words.picture }}",
            color = linkColor,
            style = DzhzTheme.type.small,
            modifier = Modifier.clickable(onClick = onClick),
        )
        !allowed -> Text(
            "🖼 ${alt.ifBlank { words.picture }} · ${url.substringAfter("://", "").substringBefore('/').substringBefore('?').substringAfterLast('@').ifBlank { words.otherSite }}（${words.tapToLoad}）",
            color = linkColor,
            style = DzhzTheme.type.small,
            modifier = Modifier.clickable { allowed = true },
        )
        bmp != null -> androidx.compose.foundation.Image(
            bitmap = bmp,
            contentDescription = alt.ifBlank { words.picture },
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .clip(ContinuousRoundedShape(Corners.Block))
                .clickable(onClick = onClick),
        )
        failed -> Text(
            "🖼 ${alt.ifBlank { words.picture }}（${words.pictureFailed}）",
            color = linkColor,
            style = DzhzTheme.type.small,
            modifier = Modifier.clickable(onClick = onClick),
        )
        else -> Box(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(DzhzTheme.colors.ink.copy(alpha = 0.06f), ContinuousRoundedShape(Corners.Block)),
        )
    }
}

/** 横向可滑内容下方的细条：只在内容超宽时出现，滑块长度与位置跟随可见区域，提示「这里能左右滑」。 */
@Composable
fun HorizontalScrollHint(state: ScrollState, color: Color) {
    if (state.maxValue <= 0 || state.maxValue == Int.MAX_VALUE) return
    val viewport = state.viewportSize.toFloat().coerceAtLeast(1f)
    val fraction = viewport / (viewport + state.maxValue)
    val offset = state.value.toFloat() / state.maxValue * (1f - fraction)
    Box(
        Modifier.fillMaxWidth().padding(top = 4.dp).height(3.dp)
            .background(color.copy(alpha = 0.08f), RoundedCornerShape(2.dp)),
    ) {
        Box(
            Modifier.fillMaxWidth(fraction).height(3.dp)
                .graphicsLayer { translationX = offset * size.width / fraction }
                .background(color.copy(alpha = 0.32f), RoundedCornerShape(2.dp)),
        )
    }
}

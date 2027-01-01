package io.github.dzhz.ui.controls

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints

/**
 * [TextDecorator] 的返回结果：替换后的展示文本、可选内联内容，以及在文字上方叠加绘制的回调。
 */
@Immutable
data class DecoratedText(
    val text: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent> = emptyMap(),
    val drawOverlay: (DrawScope.(layout: TextLayoutResult, color: Color) -> Unit)? = null,
)

/**
 * 可选的文本纯视觉装饰钩子，通过 [LocalTextDecorator] 注入。
 * 返回 `null` 时表示不处理，[Text] 直接走原始绘制路径。
 */
@Immutable
interface TextDecorator {
    fun decorate(text: String): DecoratedText?
    fun decorate(text: AnnotatedString): DecoratedText? = null
}

/** 文本视觉装饰钩子，默认 `null`（零额外开销）。 */
val LocalTextDecorator = staticCompositionLocalOf<TextDecorator?> { null }

@Composable
internal fun rememberDecoratedText(text: String): DecoratedText? {
    val decorator = LocalTextDecorator.current ?: return null
    return remember(decorator, text) { decorator.decorate(text) }
}

@Composable
internal fun rememberDecoratedText(text: AnnotatedString): DecoratedText? {
    val decorator = LocalTextDecorator.current ?: return null
    return remember(decorator, text) { decorator.decorate(text) }
}

/** 样式已经定好的文字，只接上 [LocalTextDecorator]。附加绘制用 [style] 里的字色。 */
@Composable
internal fun DecoratedBasicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle,
    decorated: DecoratedText? = rememberDecoratedText(text),
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
) {
    if (decorated == null) {
        BasicText(text, modifier, style, onTextLayout, overflow, softWrap, maxLines)
        return
    }
    WithTextOverlay(modifier, onTextLayout, decorated.drawOverlay, { style.color.takeOrElse { Color.Black } }) { mod, layout ->
        BasicText(decorated.text, mod, style, layout, overflow, softWrap, maxLines, inlineContent = decorated.inlineContent)
    }
}

/** 按实际显示的样子量一行：有装饰时量装饰后的文字，并算上内联内容占的位置。 */
internal fun TextMeasurer.measureLine(
    text: String,
    decorated: DecoratedText?,
    style: TextStyle,
    softWrap: Boolean = true,
    constraints: Constraints = Constraints(),
): TextLayoutResult {
    val shown = decorated?.text ?: AnnotatedString(text)
    val placeholders: List<AnnotatedString.Range<Placeholder>> = if (decorated == null || decorated.inlineContent.isEmpty()) emptyList()
    else shown.getStringAnnotations(InlineContentTag, 0, shown.length).mapNotNull { mark ->
        decorated.inlineContent[mark.item]?.let { AnnotatedString.Range(it.placeholder, mark.start, mark.end) }
    }
    return measure(shown, style, softWrap = softWrap, maxLines = 1, placeholders = placeholders, constraints = constraints)
}

/** `appendInlineContent` 写进文字的标记名，Compose 没有公开。 */
private const val InlineContentTag = "androidx.compose.foundation.text.inlineContent"

@Composable
internal fun WithTextOverlay(
    modifier: Modifier,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    drawOverlay: (DrawScope.(TextLayoutResult, Color) -> Unit)?,
    color: () -> Color,
    content: @Composable (Modifier, ((TextLayoutResult) -> Unit)?) -> Unit,
) {
    val effectiveModifier: Modifier
    val effectiveOnTextLayout: ((TextLayoutResult) -> Unit)?
    if (drawOverlay == null) {
        effectiveModifier = modifier
        effectiveOnTextLayout = onTextLayout
    } else {
        val layoutState = remember { mutableStateOf<TextLayoutResult?>(null) }
        effectiveModifier = modifier.drawWithContent {
            drawContent()
            layoutState.value?.let { layout ->
                // 和 BasicText 裁字的条件一致，放不下的那截文字被裁掉时，装饰不留在外面
                if (layout.hasVisualOverflow && layout.layoutInput.overflow != TextOverflow.Visible) clipRect { drawOverlay(layout, color()) }
                else drawOverlay(layout, color())
            }
        }
        effectiveOnTextLayout = { result ->
            layoutState.value = result
            onTextLayout?.invoke(result)
        }
    }
    content(effectiveModifier, effectiveOnTextLayout)
}

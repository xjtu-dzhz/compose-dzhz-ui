package io.github.dzhz.ui.controls

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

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

@Composable
internal fun WithTextOverlay(
    modifier: Modifier,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    drawOverlay: (DrawScope.(TextLayoutResult, Color) -> Unit)?,
    color: () -> Color,
    overflow: TextOverflow = TextOverflow.Clip,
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
                if (overflow == TextOverflow.Clip) {
                    clipRect { drawOverlay(layout, color()) }
                } else {
                    drawOverlay(layout, color())
                }
            }
        }
        effectiveOnTextLayout = { result ->
            layoutState.value = result
            onTextLayout?.invoke(result)
        }
    }
    content(effectiveModifier, effectiveOnTextLayout)
}

@Composable
internal fun DecoratedBasicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    autoSize: TextAutoSize? = null,
    overlayColor: Color = style.color,
) {
    val decorated = rememberDecoratedText(text)
    if (decorated == null) {
        BasicText(text, modifier, style, onTextLayout, overflow, softWrap, maxLines, minLines, autoSize = autoSize)
        return
    }
    WithTextOverlay(modifier, onTextLayout, decorated.drawOverlay, { overlayColor }, overflow) { mod, layout ->
        BasicText(decorated.text, mod, style, layout, overflow, softWrap, maxLines, minLines, decorated.inlineContent, autoSize = autoSize)
    }
}

private const val INLINE_CONTENT_TAG = "androidx.compose.foundation.text.inlineContent"

internal fun DecoratedText.placeholders(): List<AnnotatedString.Range<Placeholder>> {
    if (inlineContent.isEmpty()) return emptyList()
    return text.getStringAnnotations(INLINE_CONTENT_TAG, 0, text.length).mapNotNull { range ->
        inlineContent[range.item]?.placeholder?.let { AnnotatedString.Range(it, range.start, range.end) }
    }
}

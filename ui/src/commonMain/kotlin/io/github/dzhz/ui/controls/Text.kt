package io.github.dzhz.ui.controls

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor

/** 一段文字。不给 [color] 用所在位置的字色（[LocalContentColor]），不给 [style] 是正文；其余参数盖过 [style] 里的同一项。 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    autoSize: TextAutoSize? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = DzhzTheme.type.body,
) {
    val resolvedColor = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val mergedStyle = style.over(resolvedColor, fontSize, fontWeight, textAlign, lineHeight, fontFamily, textDecoration, fontStyle, letterSpacing)
    val decorated = rememberDecoratedText(text)
    if (decorated == null) {
        BasicText(text, modifier, mergedStyle, onTextLayout, overflow, softWrap, maxLines, minLines, autoSize = autoSize)
        return
    }
    WithTextOverlay(modifier, onTextLayout, decorated.drawOverlay, { resolvedColor }, overflow) { mod, layout ->
        BasicText(decorated.text, mod, mergedStyle, layout, overflow, softWrap, maxLines, minLines, decorated.inlineContent, autoSize = autoSize)
    }
}

/** 颜色每帧都在变时用这个：[color] 在画的时候才读，不重组。 */
@Composable
fun Text(
    text: String,
    color: ColorProducer,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = DzhzTheme.type.body,
) {
    val mergedStyle = style.over(Color.Unspecified, fontSize, fontWeight, textAlign, lineHeight)
    val decorated = rememberDecoratedText(text)
    if (decorated == null) {
        BasicText(text, modifier, mergedStyle, onTextLayout, overflow, softWrap, maxLines, minLines, color)
        return
    }
    WithTextOverlay(modifier, onTextLayout, decorated.drawOverlay, { color() }, overflow) { mod, layout ->
        BasicText(decorated.text, mod, mergedStyle, layout, overflow, softWrap, maxLines, minLines, decorated.inlineContent, color)
    }
}

/** 一段里有几种样式、夹着图标或链接的文字。没单独给样式的链接是主题色加下划线。 */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    autoSize: TextAutoSize? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = DzhzTheme.type.body,
) {
    val accent = DzhzTheme.colors.accent
    val resolvedColor = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val mergedStyle = style.over(resolvedColor, fontSize, fontWeight, textAlign, lineHeight, fontFamily, textDecoration, fontStyle, letterSpacing)
    val decorated = rememberDecoratedText(text)
    val effectiveText = decorated?.text ?: text
    val linked = remember(effectiveText, accent) { effectiveText.withLinkColor(accent) }
    if (decorated == null) {
        BasicText(linked, modifier, mergedStyle, onTextLayout, overflow, softWrap, maxLines, minLines, inlineContent, autoSize = autoSize)
        return
    }
    val mergedInline = when {
        decorated.inlineContent.isEmpty() -> inlineContent
        inlineContent.isEmpty() -> decorated.inlineContent
        else -> remember(decorated.inlineContent, inlineContent) { decorated.inlineContent + inlineContent }
    }
    WithTextOverlay(modifier, onTextLayout, decorated.drawOverlay, { resolvedColor }, overflow) { mod, layout ->
        BasicText(linked, mod, mergedStyle, layout, overflow, softWrap, maxLines, minLines, mergedInline, autoSize = autoSize)
    }
}

private fun TextStyle.over(
    color: Color, fontSize: TextUnit, fontWeight: FontWeight?, textAlign: TextAlign?, lineHeight: TextUnit, fontFamily: FontFamily? = null,
    textDecoration: TextDecoration? = null, fontStyle: FontStyle? = null, letterSpacing: TextUnit = TextUnit.Unspecified,
) = merge(
    color = color, fontSize = fontSize, fontWeight = fontWeight, fontStyle = fontStyle, fontFamily = fontFamily, letterSpacing = letterSpacing,
    textDecoration = textDecoration, textAlign = textAlign ?: TextAlign.Unspecified, lineHeight = lineHeight,
)

private fun AnnotatedString.withLinkColor(accent: Color): AnnotatedString {
    if (!hasLinkAnnotations(0, length)) return this
    val look = TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline))
    return mapAnnotations { range ->
        when (val link = range.item) {
            is LinkAnnotation.Url if link.styles == null -> AnnotatedString.Range(link.copy(styles = look), range.start, range.end, range.tag)
            is LinkAnnotation.Clickable if link.styles == null -> AnnotatedString.Range(link.copy(styles = look), range.start, range.end, range.tag)
            else -> range
        }
    }
}

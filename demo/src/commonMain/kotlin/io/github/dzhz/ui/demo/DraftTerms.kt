package io.github.dzhz.ui.demo

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.dzhz.ui.controls.DecoratedText
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.TextDecorator
import io.github.dzhz.ui.theme.DzhzTheme

/** 只有这份行程用 [?地点?] 表示待定。 */
internal object DraftTerms : TextDecorator {
    private val marker = Regex("""\[\?([^\[\]\r\n]+?)\?\]""")
    private const val badge = "itinerary.draft"
    private val icons = mapOf(
        badge to InlineTextContent(Placeholder(0.8.em, 0.8.em, PlaceholderVerticalAlign.TextTop)) {
            Icon(SoftIcons.Question.outline, null, Modifier.fillMaxSize(), DzhzTheme.colors.accent)
        },
    )

    override fun decorate(text: String): DecoratedText? =
        if ("[?" in text) decorate(AnnotatedString(text)) else null

    override fun decorate(text: AnnotatedString): DecoratedText? {
        if ("[?" !in text.text) return null
        val terms = mutableListOf<IntRange>()
        val clean = buildAnnotatedString {
            var cursor = 0
            for (match in marker.findAll(text.text)) {
                val range = match.range
                if (cursor < range.first) append(text, cursor, range.first)
                val start = length
                append(text, range.first + 2, range.last - 1)
                terms += start until length
                // 不让读屏念出方括号和问号，角标跟文字一起测量和省略。
                appendInlineContent(badge, "\u2060")
                cursor = range.last + 1
            }
            if (cursor < text.length) append(text, cursor, text.length)
        }
        if (terms.isEmpty()) return null
        return DecoratedText(clean, icons) { layout, color ->
            val stroke = 1.25.dp.toPx()
            val dots = PathEffect.dashPathEffect(floatArrayOf(stroke * 0.25f, stroke * 2.5f))
            val visibleEnd = layout.getLineEnd(layout.lineCount - 1, visibleEnd = true)
            clipRect {
                for (term in terms) {
                    if (term.first >= visibleEnd) break
                    val last = minOf(term.last, visibleEnd - 1)
                    for (line in layout.getLineForOffset(term.first)..layout.getLineForOffset(last)) {
                        val start = maxOf(term.first, layout.getLineStart(line))
                        val end = minOf(term.last + 1, layout.getLineEnd(line, visibleEnd = true))
                        if (start >= end) continue
                        // 双向文字的同一段在视觉上可能不连续，按选区裁切，避免划到相邻文字。
                        val path = layout.getPathForRange(start, end)
                        val bounds = path.getBounds()
                        // Skia 可能把省略号并入最后一个可见字符的选区，按可见行边界收紧。
                        val left = maxOf(bounds.left, layout.getLineLeft(line))
                        val right = minOf(bounds.right, layout.getLineRight(line))
                        if (right <= left) continue
                        val radius = minOf(stroke, right - left) / 2
                        val y = minOf(layout.getLineBaseline(line) + 2.dp.toPx(), bounds.bottom - radius)
                        clipPath(path) {
                            if (right - left <= stroke) {
                                drawCircle(color, radius, Offset(left + radius, y))
                            } else {
                                drawLine(color, Offset(left + radius, y), Offset(right - radius, y), stroke, StrokeCap.Round, dots)
                            }
                        }
                    }
                }
            }
        }
    }
}

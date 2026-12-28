package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.motion.rememberRevealProgress
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import kotlin.math.abs
import kotlin.math.max

/** 一根小柱子，能分几段颜色。[note] 读屏念，例如「第 3 周，两次」。 */
@Immutable
class MiniBar(val parts: List<Pair<Float, Color>>, val label: String = "", val note: String = "", val known: Boolean = true)

/**
 * 一排小柱子，没有坐标：每节课空几间、每周跑几次。给了 [onPick] 能点，也能按住横着划，手指下的那根最亮。
 * 要看走势、带标题和读数的用 [TouchChart]。
 *
 * @param max 顶到头是多少
 * @param isPicked 哪几根亮着；都不亮时全是正常的
 * @param columns 一行几根，多了折行
 */
@Composable
fun MiniBars(
    bars: List<MiniBar>, max: Float, modifier: Modifier = Modifier, height: Dp = 64.dp, columns: Int = bars.size.coerceAtLeast(1), isPicked: (Int) -> Boolean = { false }, onPick: ((Int) -> Unit)? = null,
) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val pick by rememberUpdatedState(onPick)
    val any = bars.indices.any(isPicked)
    val rest = LayerColors.button
    bars.indices.chunked(columns).forEach { row ->
        Row(
            Modifier.fillMaxWidth().then(
                if (onPick == null) Modifier else Modifier.ownsHorizontalDrag().sweepAcross(row.size) { i -> if (i in row.indices) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); pick?.invoke(row[i]) } },
            ),
        ) {
            for (i in row) {
                val bar = bars[i]
                // 隔几根才写一个字时，字能伸到两边空着的格子里
                val roomy = listOf(i - 1, i + 1).none { it in row && bars[it].label.isNotBlank() }
                val on = isPicked(i)
                val seen = animateFloatAsState(if (!any || on) 1f else 0.3f, tween(220))
                val tall = animateFloatAsState(if (on) 1.06f else 1f, spring(0.6f, 420f))
                val grown = rememberRevealProgress(bars.size, i * 22L)
                val sum = bar.parts.sumOf { it.first.toDouble() }.toFloat()
                Column(
                    Modifier.weight(1f).then(if (onPick == null) Modifier else Modifier.selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onPick(i) })
                        .semantics { if (bar.note.isNotBlank()) contentDescription = bar.note },
                    Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.fillMaxWidth().height(height)) {
                        val wide = minOf(size.width * 0.62f, 22.dp.toPx())
                        val x = (size.width - wide) / 2f
                        val r = minOf(wide / 2f, 7.dp.toPx())
                        val top = 0.94f / 1.06f
                        // 没数据的只有一小截底，和「0」分得开
                        if (!bar.known || sum <= 0f) {
                            val low = 2.dp.toPx()
                            drawRoundRect(rest, Offset(x, size.height - low), Size(wide, low), CornerRadius(low / 2f), alpha = if (bar.known) 1f else 0.5f)
                            return@Canvas
                        }
                        val whole = (size.height * top * (sum / max).coerceIn(0f, 1f) * tall.value * grown.value).coerceAtLeast(3.dp.toPx())
                        clipPath(Path().apply { addContinuousRoundRect(Rect(x, size.height - whole, x + wide, size.height), r, r) }) {
                            var y = size.height
                            for ((value, color) in bar.parts) {
                                if (value <= 0f) continue
                                val part = whole * value / sum
                                drawRect(Brush.verticalGradient(listOf(color, color.copy(alpha = color.alpha * 0.66f)), y - part, y), Offset(x, y - part), Size(wide, part), seen.value)
                                y -= part
                            }
                        }
                    }
                    if (bar.label.isNotBlank()) Text(bar.label, if (roomy) Modifier.wrapContentWidth(unbounded = true) else Modifier, color = if (on) scheme.ink else scheme.muted, fontSize = 11.sp, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1, softWrap = !roomy)
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** 横着划过一排等宽的东西：每到新的一个叫一次。先竖着动就让给页面。 */
internal fun Modifier.sweepAcross(count: Int, onReach: (Int) -> Unit): Modifier = pointerInput(count) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (!change.pressed || change.isConsumed) return@awaitEachGesture
            val moved = change.position - down.position
            if (abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) >= abs(moved.x)) return@awaitEachGesture
            if (abs(moved.x) > viewConfiguration.touchSlop) { change.consume(); break }
        }
        var last = -1
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            val i = (change.position.x / size.width * count).toInt().coerceIn(0, count - 1)
            if (i != last) { last = i; onReach(i) }
            change.consume()
            if (!change.pressed) break
        }
    }
}

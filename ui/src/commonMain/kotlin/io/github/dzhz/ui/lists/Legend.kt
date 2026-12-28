package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.theme.TextSizes
import io.github.dzhz.ui.theme.deepened
import kotlin.math.abs
import kotlin.math.roundToInt

/** 一颗小圆点：标分类、标状态。[hollow] 只画一圈，表示还没有。 */
@Composable
fun Dot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp, hollow: Boolean = false) = Canvas(modifier.size(size)) {
    val ring = 1.5.dp.toPx()
    if (hollow) drawCircle(color, this.size.minDimension / 2f - ring / 2f, style = Stroke(ring)) else drawCircle(color)
}

/**
 * @param value 点中时圆点拉长成小胶囊，里面写它，例如「48 km」
 * @param mark 图上画的是什么形状就给什么，图例和图上是同一笔；不给是圆点
 */
@Immutable
class LegendItem(val label: String, val color: Color, val value: String = "", val mark: (DrawScope.() -> Unit)? = null)

/**
 * 图例，放不下时折行。给了 [onPick] 就能点，也能按住横着划过去挨个看；再点一次取消，回调给 -1。图上怎么跟着动由外面画。
 *
 * @param picked 点中了第几个，-1 是没有
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(items: List<LegendItem>, modifier: Modifier = Modifier, picked: Int = -1, onPick: ((Int) -> Unit)? = null) {
    val haptics = LocalHapticFeedback.current
    val places = remember(items.size) { arrayOfNulls<Rect>(items.size) }
    val pick by rememberUpdatedState(onPick)
    val now by rememberUpdatedState(picked)
    FlowRow(
        if (onPick == null) modifier else modifier.selectableGroup().ownsHorizontalDrag().pointerInput(items.size) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                    if (!change.pressed || change.isConsumed) return@awaitEachGesture
                    val moved = change.position - down.position
                    if (abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) >= abs(moved.x)) return@awaitEachGesture
                    if (abs(moved.x) > viewConfiguration.touchSlop) { change.consume(); break }
                }
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    val over = places.indexOfFirst { it != null && change.position.x in it.left..it.right && change.position.y in it.top..it.bottom }
                    if (over >= 0 && over != now) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); pick?.invoke(over) }
                    change.consume()
                    if (!change.pressed) break
                }
            }
        },
        horizontalArrangement = Arrangement.spacedBy(if (onPick != null) 6.dp else 14.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(if (onPick != null) 0.dp else 6.dp),
    ) {
        items.forEachIndexed { index, item ->
            val on = index == picked
            val open = animateFloatAsState(if (on && item.value.isNotBlank()) 1f else 0f, spring(0.72f, 420f))
            val fade = animateFloatAsState(if (picked in items.indices && !on) 0.45f else 1f, tween(220))
            val ink by animateColorAsState(if (on) DzhzTheme.colors.ink else DzhzTheme.colors.muted, tween(200))
            Row(
                (if (onPick == null) Modifier else Modifier.onPlaced { places[index] = it.boundsInParent() }.selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton) {
                    haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    onPick(if (on) -1 else index)
                }.heightIn(min = 40.dp).padding(horizontal = 6.dp)).graphicsLayer { alpha = fade.value },
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                if (item.mark != null) Canvas(Modifier.size(12.dp), item.mark) else ValueDot(item.color, item.value, open)
                Text(item.label, style = DzhzTheme.type.note, color = ink, maxLines = 1)
            }
        }
    }
}

/** 平时是圆点，[open] 到 1 时长成写着 [value] 的小胶囊。宽高在测量里读，不重组。 */
@Composable
private fun ValueDot(color: Color, value: String, open: State<Float>) {
    // 长成胶囊时底色跟着压深，上面的白字才看得清
    val ground = remember(color) { deepened(color, 4.5f) }
    Layout({ if (value.isNotBlank()) Text(value, Modifier.graphicsLayer { alpha = ((open.value - 0.55f) / 0.45f).coerceIn(0f, 1f) }, color = Color.White, fontSize = TextSizes.Note, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false) },
        Modifier.clip(ContinuousCapsule).drawBehind { drawRect(lerp(color, ground, open.value.coerceIn(0f, 1f))) },
    ) { measurables, _ ->
        val text = measurables.firstOrNull()?.measure(Constraints())
        val t = open.value.coerceAtLeast(0f)
        val dot = 9.dp.toPx()
        val wide = (dot + ((text?.width ?: 0) + 16.dp.toPx() - dot) * t).roundToInt().coerceAtLeast(1)
        val tall = (dot + (22.dp.toPx() - dot) * t).roundToInt().coerceAtLeast(1)
        layout(wide, tall) { text?.place((wide - text.width) / 2, (tall - text.height) / 2) }
    }
}

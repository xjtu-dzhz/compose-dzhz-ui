package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.input.LocalInputProfile
import io.github.dzhz.ui.input.detectReorderDragGestures
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.Corners
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * 能拖动排序的几行，行一样高。右边的圆钮一碰就能拖，长按整行也能拎起来（鼠标直接拖）；拎着的浮起来，别的让开，换位轻震一下。
 * 几十行、要滚动的长列表不用它。
 *
 * @param onMove 从第几个挪到第几个，当场改好 [items] 的顺序
 * @param canMove 哪些能拖；不能拖的不会被挤开
 */
@Composable
fun <T : Any> ReorderRows(items: List<T>, key: (T) -> Any, onMove: (Int, Int) -> Unit, modifier: Modifier = Modifier, rowHeight: Dp = 56.dp, canMove: (T) -> Boolean = { true }, row: @Composable RowScope.(T) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val words = LocalUiWords.current
    val step = with(LocalDensity.current) { rowHeight.toPx() }
    val grid = rememberUpdatedState(step)
    var held by remember { mutableStateOf<Any?>(null) }
    // 圆钮拿着时，长按整行那一套不许插手
    val byKnob = remember { booleanArrayOf(false) }
    // 每行现在在哪（像素）。拖着的跟手走，别的滑向自己那一格，都是同一个数
    val places = remember { HashMap<Any, Animatable<Float, AnimationVector1D>>() }
    val list by rememberUpdatedState(items)
    val move by rememberUpdatedState(onMove)
    val movable by rememberUpdatedState(canMove)
    val pointer = LocalInputProfile.current.isPointer
    // 拖动中的顺序自己记着：一帧里连换两格时，外面的列表还没来得及送回来
    val order = remember { mutableListOf<Any>() }

    fun lift(id: Any) { order.clear(); list.forEach { order += key(it) }; held = id; haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    fun pull(id: Any, dy: Float) {
        val place = places[id] ?: return
        if (held != id) return
        val h = grid.value
        var i = order.indexOf(id)
        var y = place.value + dy
        while (true) {
            val way = if (y > (i + 0.5f) * h) 1 else if (y < (i - 0.5f) * h) -1 else break
            val other = order.getOrNull(i + way)?.let { k -> list.firstOrNull { key(it) == k } }
            // 到头了，或者那行不让位：停在自己这一格附近
            if (other == null || !movable(other)) { y = y.coerceIn((i - 0.3f) * h, (i + 0.3f) * h); break }
            order.add(i + way, order.removeAt(i))
            move(i, i + way)
            i += way
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { place.snapTo(y) }
    }
    fun drop(id: Any) { if (held == id) held = null }

    Box(modifier.fillMaxWidth().height(rowHeight * items.size)) {
        items.forEachIndexed { i, item ->
            val id = key(item)
            key(id) {
                val up = held == id
                val able = canMove(item)
                val place = remember { places.getOrPut(id) { Animatable(i * step) } }
                DisposableEffect(id) { onDispose { places.remove(id); drop(id) } }
                LaunchedEffect(i, up, step) { if (!up) place.animateTo(i * step, spring(0.82f, 420f)) }
                val raised = animateFloatAsState(if (up) 1f else 0f, spring(0.8f, 420f))
                val floats = raised.value > 0.01f
                val touch = rememberTouch(able, SpotlightPreset.OpaqueMedium1, follow = false, press = false)
                val lifted = LayerColors.tint()
                Row(
                    Modifier.zIndex(if (up) 2f else if (floats) 1f else 0f).fillMaxWidth().height(rowHeight).graphicsLayer { translationY = place.value; val s = 1f + 0.02f * raised.value; scaleX = s; scaleY = s }
                        .touchable(touch).then(if (floats) Modifier.solidSurface(touch, ContinuousRoundedShape(Corners.Menu), lifted, elevation = 14.dp, raised = { raised.value }) else Modifier)
                        .then(
                            if (!able) Modifier else Modifier.pointerInput(id, pointer) {
                                detectReorderDragGestures(
                                    pointer, { if (!byKnob[0]) lift(id) }, { change, by -> if (!byKnob[0]) { change.consume(); pull(id, by.y) } }, { if (!byKnob[0]) drop(id) }, { if (!byKnob[0]) drop(id) },
                                )
                            }.semantics {
                                customActions = listOfNotNull(
                                    if (i > 0 && canMove(items[i - 1])) CustomAccessibilityAction(words.moveUp) { onMove(i, i - 1); true } else null,
                                    if (i < items.lastIndex && canMove(items[i + 1])) CustomAccessibilityAction(words.moveDown) { onMove(i, i + 1); true } else null,
                                )
                            },
                        ).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    row(item)
                    if (able) Box(
                        Modifier.size(rowHeight).pointerInput(id) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                byKnob[0] = true
                                lift(id)
                                try { drag(down.id) { val dy = it.positionChange().y; it.consume(); pull(id, dy) } } finally { drop(id); byKnob[0] = false }
                            }
                        },
                        Alignment.Center,
                    ) { Knob { raised.value } }
                }
            }
        }
    }
}

/** 拖动的圆钮：和按钮同一块底，里面上下两个小箭头；拿起来变主色，箭头张开。 */
@Composable
private fun Knob(held: () -> Float) {
    val scheme = DzhzTheme.colors
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall1, follow = false)
    val t = held().coerceIn(0f, 1f)
    val ink = lerp(scheme.muted, scheme.onAccent, t)
    Canvas(Modifier.touchable(touch).size(34.dp).solidSurface(touch, ContinuousCapsule, lerp(LayerColors.button, scheme.accent, t), t > 0.5f)) {
        val half = 3.6.dp.toPx()
        val rise = 3.dp.toPx()
        val away = 3.4.dp.toPx() + 1.8.dp.toPx() * held()
        for (way in intArrayOf(-1, 1)) {
            val y = center.y + way * away
            val arrow = Path().apply { moveTo(center.x - half, y); lineTo(center.x, y + way * rise); lineTo(center.x + half, y) }
            drawPath(arrow, ink, style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

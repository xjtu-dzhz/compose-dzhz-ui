package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.page.ownsHorizontalDrag
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlinx.coroutines.launch

/** @param weight 0 到 1，越大字越大、越靠前 */
@Immutable
data class WallWord(val text: String, val weight: Float)

/**
 * 一墙的名字，居中成一团，大的浓、小的淡。手指横着划过去像一面放大镜：手指下的浮上来变大，旁边的让开，更远的退淡；
 * 松手停在最近的那个，再点一次放开。竖着划仍然是滚页面。
 *
 * @param picked 停在第几个，-1 是没有
 * @param onHover 手指正看着第几个，划动时一直在变，-1 是离开了；下面那行说明跟着它换
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordWall(words: List<WallWord>, modifier: Modifier = Modifier, picked: Int = -1, onHover: ((Int) -> Unit)? = null, onPick: ((Int) -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val centers = remember(words) { arrayOfNulls<Offset>(words.size) }
    val lens = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val on = remember { Animatable(0f) }
    val pick by rememberUpdatedState(onPick)
    val hover by rememberUpdatedState(onHover)
    val held by rememberUpdatedState(picked)
    // 停住时放大镜对着那个名字，只留它一个
    val rest = animateFloatAsState(if (picked in words.indices) 1f else 0f, tween(260))
    fun nearest(at: Offset): Int = centers.indices.minByOrNull { i -> centers[i]?.let { (it - at).run { hypot(x, y * 1.3f) } } ?: Float.MAX_VALUE } ?: -1
    FlowRow(
        modifier.fillMaxWidth().then(
            if (onPick == null) Modifier else Modifier.ownsHorizontalDrag().pointerInput(words) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var tapped = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (change.isConsumed) return@awaitEachGesture
                        if (!change.pressed) { change.consume(); tapped = true; break }
                        val moved = change.position - down.position
                        if (abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) >= abs(moved.x)) return@awaitEachGesture
                        if (abs(moved.x) > viewConfiguration.touchSlop) { change.consume(); break }
                    }
                    if (tapped) {
                        val i = nearest(down.position)
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        pick?.invoke(if (i == held) -1 else i)
                        return@awaitEachGesture
                    }
                    var over = -1
                    scope.launch { lens.snapTo(down.position); on.animateTo(1f, tween(180)) }
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val at = change.position
                            scope.launch { lens.snapTo(at) }
                            val i = nearest(at)
                            if (i != over) { over = i; haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick); hover?.invoke(i) }
                            change.consume()
                            if (!change.pressed) break
                        }
                    } finally {
                        scope.launch { on.animateTo(0f, spring(1f, 200f)) }
                        hover?.invoke(-1)
                    }
                    if (over >= 0) pick?.invoke(over)
                }
            },
        ),
        Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        words.forEachIndexed { i, word ->
            val share = word.weight.coerceIn(0f, 1f)
            val base = 0.45f + 0.55f * share
            val chosen = animateFloatAsState(if (i == picked) 1f else 0f, spring(0.62f, 300f))
            Text(
                word.text,
                Modifier.onPlaced { centers[i] = it.boundsInParent().center }.graphicsLayer {
                    val c = centers[i] ?: return@graphicsLayer
                    val live = on.value
                    val gap = c - lens.value
                    val d = hypot(gap.x, gap.y * 1.25f)
                    val near = 58.dp.toPx()
                    val wide = 90.dp.toPx()
                    val g = exp(-d * d / (2f * near * near))
                    val push = if (d > 1f) live * 26.dp.toPx() * (d / near) * exp(-d * d / (2f * wide * wide)) / d else 0f
                    val grow = 1.15f - 0.5f * share
                    scaleX = 1f + live * g * grow + (1f - live) * chosen.value * grow * 0.7f
                    scaleY = scaleX
                    translationX = gap.x * push
                    translationY = gap.y * push * 0.6f
                    // 划着时按远近，停住时只留那一个，平时按自己的分量
                    val still = base + ((if (i == picked) 1f else 0.32f) - base) * rest.value
                    alpha = still + ((0.28f + 0.9f * g).coerceAtMost(1f) - still) * live
                }.then(if (onPick == null) Modifier else Modifier.semantics { selected = i == picked; onClick { onPick(if (i == picked) -1 else i); true } }),
                color = scheme.ink, fontSize = (14f + 19f * share).sp, fontWeight = if (share > 0.55f) FontWeight.Medium else FontWeight.Normal, maxLines = 1,
            )
        }
    }
}

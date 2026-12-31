package io.github.dzhz.ui.media

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.input.onWheelZoom
import io.github.dzhz.ui.page.ownsHorizontalDrag

/**
 * 全屏看图用的缩放层：双指缩放、放大后拖动，双击在 1 倍和 2.5 倍之间切换，平移不超出放大后多出来的部分。
 * 缩放都以碰到的那一点为中心：双击的地方、两指中间、指针底下。没放大时单指拖动留给外面。
 * 指针档下另有 Ctrl+滚轮：缩放；放大后按住拖动平移。
 * [content] 拿到的 Modifier 已经带上缩放和平移，挂到图片上即可。看原图这类都用它。
 *
 * @param key 换了图就把缩放复位
 * @param onTap 单击（没放大时常用来关闭）
 */
@Composable
fun ZoomableBox(
    modifier: Modifier = Modifier,
    key: Any? = Unit,
    onTap: (() -> Unit)? = null,
    content: @Composable (Modifier) -> Unit,
) {
    var scale by remember(key) { mutableFloatStateOf(1f) }
    var offset by remember(key) { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val latestTap by rememberUpdatedState(onTap)

    fun clamp(o: Offset, s: Float): Offset {
        val maxX = boxSize.width * (s - 1f) / 2f
        val maxY = boxSize.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    val scope = rememberCoroutineScope()
    var settling by remember { mutableStateOf<Job?>(null) }

    /** 放大到 [next] 时 [focus] 底下那一点不动，图该挪到哪。 */
    fun offsetFor(focus: Offset, next: Float): Offset {
        val fromCenter = focus - Offset(boxSize.width / 2f, boxSize.height / 2f)
        return clamp(fromCenter - (fromCenter - offset) * (next / scale), next)
    }

    fun zoomBy(focus: Offset, factor: Float, pan: Offset = Offset.Zero) {
        settling?.cancel()
        val next = (scale * factor).coerceIn(1f, 6f)
        offset = clamp(offsetFor(focus, next) + pan, next)
        scale = next
    }

    fun settle(focus: Offset, next: Float) {
        val fromScale = scale
        val fromOffset = offset
        val to = if (next <= 1f) Offset.Zero else offsetFor(focus, next)
        settling?.cancel()
        settling = scope.launch {
            animate(0f, 1f, animationSpec = spring(1f, 380f, 0.0005f)) { t, _ ->
                scale = fromScale + (next - fromScale) * t
                offset = lerp(fromOffset, to, t)
            }
        }
    }

    Box(
        modifier.ownsHorizontalDrag()
            .onWheelZoom { center, factor -> zoomBy(center, factor) }
            .onSizeChanged { boxSize = it }
            .pointerInput(key) {
                detectTapGestures(
                    onTap = { if (scale <= 1f) latestTap?.invoke() },
                    onDoubleTap = { settle(it, if (scale > 1f) 1f else 2.5f) },
                )
            }
            .pointerInput(key) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var zoomed = 1f
                    var panned = Offset.Zero
                    var started = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed } || event.changes.none { it.pressed }) break
                        // 没放大时一根手指拖动不归这里管，外面翻页、下拉关闭照常
                        val multi = event.changes.count { it.pressed } >= 2
                        if (scale <= 1f && !multi) continue
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (!started) {
                            zoomed *= zoom
                            panned += pan
                            started = abs(1f - zoomed) * event.calculateCentroidSize(useCurrent = false) > viewConfiguration.touchSlop ||
                                panned.getDistance() > viewConfiguration.touchSlop
                            if (!started) {
                                // 一指移动可能先越过列表的滚动阈值，两指中心和指距尚未越过。保留双指手势。
                                if (multi) event.changes.forEach { it.consume() }
                                continue
                            }
                        }
                        val focus = event.calculateCentroid(useCurrent = false)
                        if (focus != Offset.Unspecified) zoomBy(focus, zoom, pan)
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            },
    ) {
        content(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
        )
    }
}

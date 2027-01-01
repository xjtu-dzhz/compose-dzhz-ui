package io.github.dzhz.ui.board

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** 只在已连续纵向移动时，给看板的滚动节点一次较短的起步距离。子控件和长按仍看系统的配置。 */
@Composable
internal fun BoardScrollColumn(board: BoardState, modifier: Modifier, content: @Composable () -> Unit) {
    val base = LocalViewConfiguration.current
    val floorPx = with(LocalDensity.current) { 8.dp.toPx() }
    val config = remember(base, floorPx) { ScrollConfig(base, floorPx) }
    CompositionLocalProvider(LocalViewConfiguration provides config) {
        Column(
            modifier.watchBoardScroll(board, config).verticalScroll(board.scroll).then(board.place.content),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompositionLocalProvider(LocalViewConfiguration provides base, content = content)
        }
    }
}

private class ScrollConfig(val base: ViewConfiguration, floorPx: Float) : ViewConfiguration by base {
    // 不再缩短本来就小的系统阈值，也不把一次很小的移动当作滚动。
    val directedSlop = maxOf(base.touchSlop * 0.6f, floorPx)
    var directed = false
    override val touchSlop: Float get() = if (directed) directedSlop else base.touchSlop
}

private fun Modifier.watchBoardScroll(board: BoardState, config: ScrollConfig): Modifier {
    if (config.directedSlop >= config.base.touchSlop) return this
    return pointerInput(board, config) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.type != PointerType.Touch || board.editShown || board.session.active) return@awaitEachGesture
            var largest = 0f
            var samples = 0
            var dy = 0f
            var lastTime = down.uptimeMillis
            var continuous = true
            while (true) {
                val move = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                if (move.id != down.id || !move.pressed || move.isConsumed) break
                val delta = move.position - move.previousPosition
                if (delta.y == 0f || abs(delta.x) * 2f > abs(delta.y) || dy * delta.y < 0f) break
                dy += delta.y
                largest = maxOf(largest, abs(delta.y))
                val elapsed = move.uptimeMillis - down.uptimeMillis
                if (abs(dy) >= config.base.touchSlop) break
                samples++
                // 慢拖可能要超过 150 ms 才够起步距离。只接纳从按下就一直在动的轨迹，
                // 按住后再挪、零散的抖动和接近长按的手势继续交给系统判断。
                if (move.uptimeMillis - lastTime > 40L) continuous = false
                lastTime = move.uptimeMillis
                if (elapsed > 150L &&
                    (!continuous || samples < 6 || elapsed > config.base.longPressTimeoutMillis * 3 / 4)
                ) break
                // 一次大挪动加几下抖动不算稳定的纵向意图。到边缘后仍沿用下拉刷新等原有手感。
                if (samples < 3 || elapsed < 24 || largest * 2f > abs(dy) || abs(dy) <= config.directedSlop) {
                    if (awaitPointerEvent(PointerEventPass.Final).changes.any { it.isConsumed }) break
                    continue
                }
                val canScroll = if (dy < 0f) board.scroll.canScrollForward else board.scroll.canScrollBackward
                if (!canScroll) break
                // 只影响本次 Main Pass 里内侧的 verticalScroll，识别、消费和惯性仍由它处理。
                try {
                    config.directed = true
                    awaitPointerEvent(PointerEventPass.Main)
                } finally {
                    config.directed = false
                }
                break
            }
        }
    }
}

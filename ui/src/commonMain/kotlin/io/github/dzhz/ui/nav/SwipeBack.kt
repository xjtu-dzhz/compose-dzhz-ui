package io.github.dzhz.ui.nav

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.math.abs

/**
 * 在页面任何地方往右滑都是返回，和从屏幕边缘拉出来的系统返回手势走同一条路：发给系统的返回分发器，
 * 谁在最上层谁先接——面板、页内的下一级先退，都没有才轮到整页。不直接退整页，否则会跳过页面自己的上一级。
 *
 * 只收子节点没要的横滑：标签页、滑杆、横向列表优先。按住超过长按的时间再动是长按拖动，不算；鼠标拖动是选字，也不算。
 *
 * 挂在导航宿主外面：页面跟着手指缩小时坐标不跟着变。
 */
fun Modifier.swipeBack(enabled: () -> Boolean): Modifier =
    swipeBack(enabled = enabled, onStart = {}, onCancel = {}, onCommit = {})

internal fun Modifier.swipeBack(
    enabled: () -> Boolean,
    onStart: () -> Unit = {},
    onCancel: () -> Unit = {},
    onCommit: () -> Unit = {},
): Modifier = composed {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return@composed this
    val input = remember(dispatcher) { SwipeBackInput() }
    DisposableEffect(dispatcher, input) {
        dispatcher.addInput(input)
        onDispose { input.detach() }
    }
    val allowed by rememberUpdatedState(enabled)
    val latestStart by rememberUpdatedState(onStart)
    val latestCancel by rememberUpdatedState(onCancel)
    val latestCommit by rememberUpdatedState(onCommit)
    pointerInput(input) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type == PointerType.Mouse || !allowed()) return@awaitEachGesture
            val origin = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                awaitBackStart(down)
            } ?: return@awaitEachGesture
            val width = size.width.toFloat().coerceAtLeast(1f)
            // 系统手势总从屏幕边上起手，拉得满；这里可能从中间起，按剩下的路算，滑到头也是满的
            val reach = (width - origin.x).coerceIn(width * MIN_REACH, width)
            fun event(at: Offset) = NavigationEvent(
                swipeEdge = NavigationEvent.EDGE_LEFT, progress = ((at.x - origin.x) / reach).coerceIn(0f, 1f), touchX = at.x, touchY = at.y,
            )
            val tracker = VelocityTracker()
            var at = origin
            var lifted = false
            latestStart()
            input.backStarted(event(at))
            try {
                while (true) {
                    // 已经接管后在页面防误触层之前读取，祖先或系统接走的抬手只能取消。
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    tracker.addPosition(change.uptimeMillis, change.position)
                    at = change.position
                    change.consume()
                    if (!change.pressed) {
                        lifted = true
                        break
                    }
                    input.backProgressed(event(at))
                }
            } finally {
                val speed = tracker.calculateVelocity().x
                val fling = FlingBack.toPx()
                // 起手靠右时剩下的路可能不够这么宽，过半就算
                val far = at.x - origin.x > minOf(width * COMMIT_FRACTION, reach / 2f)
                // 往回甩算反悔
                if (lifted && (speed > fling || far && speed > -fling)) {
                    latestCommit()
                    input.backCompleted()
                } else {
                    latestCancel()
                    input.backCancelled()
                }
            }
        }
    }
}

/** 首次越过阈值就定方向。先竖滑、向左翻页或加入第二指后，不在同一次操作中改判为返回。 */
private suspend fun AwaitPointerEventScope.awaitBackStart(down: PointerInputChange): Offset? {
    val slop = viewConfiguration.touchSlop
    while (true) {
        val change = awaitPointerEvent().changes.singleOrNull() ?: return null
        if (change.id != down.id || !change.pressed || change.isConsumed) return null
        val delta = change.position - down.position
        if (maxOf(abs(delta.x), abs(delta.y)) > slop) {
            if (delta.x <= abs(delta.y)) return null
            change.consume()
            return change.position
        }
        if (awaitPointerEvent(PointerEventPass.Final).changes.any { it.isConsumed }) return null
    }
}

// 嵌套页面退出时，父分发器可能先于子页面的 DisposableEffect 释放输入。
// 以 onRemoved 为准，页面稍后销毁时就不会再访问已释放的分发器。
internal class SwipeBackInput : NavigationEventInput() {
    private var owner: NavigationEventDispatcher? = null

    override fun onAdded(dispatcher: NavigationEventDispatcher) { owner = dispatcher }
    override fun onRemoved() { owner = null }
    fun detach() { owner?.removeInput(this) }

    fun backStarted(event: NavigationEvent) = dispatchOnBackStarted(event)
    fun backProgressed(event: NavigationEvent) = dispatchOnBackProgressed(event)
    fun backCompleted() = dispatchOnBackCompleted()
    fun backCancelled() = dispatchOnBackCancelled()
}

/** 滑过这么宽（占屏宽），松手就返回。 */
private const val COMMIT_FRACTION = 0.35f

/** 起手离右边太近时至少按这么宽算，免得动一点就拉满。 */
private const val MIN_REACH = 0.4f

/** 甩得比它快（每秒），没滑够也返回。 */
private val FlingBack = 500.dp

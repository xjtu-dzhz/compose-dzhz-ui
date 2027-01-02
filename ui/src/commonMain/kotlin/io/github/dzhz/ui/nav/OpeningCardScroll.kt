package io.github.dzhz.ui.nav

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Velocity
import io.github.dzhz.ui.background.pageBackgroundColor
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@RequiresOptIn("仅用于不透明卡片详情的单个主列表，需与其滚动和回弹行为一起验证。")
@Retention(AnnotationRetention.BINARY)
annotation class ExperimentalOpeningCardScrollApi

/**
 * 卡片展开的最后一小段，手指从正文起滑时允许主列表先接走竖向滚动，按压和点击仍归防误触层。
 * 只给不透明页里正向、可触摸的单个 LazyColumn 使用。传入与列表相同的状态、回弹和惯性行为。
 * [canStartOnItem] 按起手时命中的列表项下标排除图表、滑杆等区域。遮挡、禁用滚动或嵌套列表时不要登记。
 */
@ExperimentalOpeningCardScrollApi
@Composable
fun Modifier.openingCardScroll(
    route: PageRoute,
    state: LazyListState,
    overscrollEffect: OverscrollEffect?,
    flingBehavior: FlingBehavior = ScrollableDefaults.flingBehavior(),
    canStartOnItem: (index: Int) -> Boolean = { true },
): Modifier {
    val owner = LocalOpeningScroll.current ?: return this
    if (pageBackgroundColor.alpha != 1f) return this
    val accepts by rememberUpdatedState(canStartOnItem)
    val target = remember(owner, route, state, overscrollEffect, flingBehavior) {
        OpeningList(route, state, overscrollEffect, flingBehavior) { accepts(it) }
    }
    DisposableEffect(target) {
        owner.targets.add(target)
        onDispose {
            owner.targets.remove(target)
            target.worker?.cancel()
        }
    }
    return nestedScroll(target, target.parent).onGloballyPositioned { target.layout = it }
}

internal val LocalOpeningScroll = staticCompositionLocalOf<OpeningScroll?> { null }

/** 每个宿主独立持有。旧页退场时的注销不能撤掉新页，预组合但尚未放置的列表也不能接手。 */
internal class OpeningScroll(val stack: PageStack) {
    val targets = mutableListOf<OpeningList>()
    var heldBy by mutableStateOf<PageRoute?>(null)
    var viewport = Rect.Zero
}

internal class OpeningList(
    val route: PageRoute,
    val state: LazyListState,
    val edge: OverscrollEffect?,
    val fling: FlingBehavior,
    val accepts: (Int) -> Boolean,
) : NestedScrollConnection {
    val parent = NestedScrollDispatcher()
    var worker: Job? = null
    var layout: LayoutCoordinates? = null

    fun bounds(): Rect? = layout?.takeIf { it.isAttached }?.boundsInRoot()
}

private fun ExpandOrigins.ContentTransition.coversPage(): Boolean {
    if (popping || held || origin.round || origin.snapshot == null || !overlayReady) return false
    val w = window
    return abs(w.left) < .5f && abs(w.top) < .5f && abs(w.right - full.width) < .5f &&
        abs(w.bottom - full.height) < .5f && CardZoom.fillAlpha(grown) == 1f &&
        CardZoom.pageAlpha(grown) == 1f && CardZoom.veilAlpha(grown) == 0f
}

// 未放置的挡层可能收不到抬手。换页后重新监听，不能把上次未结束的触点带到下一张卡上。
internal fun Modifier.guardOpeningScroll(owner: OpeningScroll, top: Any?, cornerPx: Float): Modifier =
    onGloballyPositioned { owner.viewport = it.boundsInRoot() }.pointerInput(owner, top, cornerPx) {
        coroutineScope {
            val scope = this
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (down.type != PointerType.Touch || down.isConsumed || currentEvent.changes.size != 1 ||
                    top !is PageRoute || owner.stack.lastOrNull() !== top) return@awaitEachGesture
                val live = ExpandOrigins.contentTransition.value ?: return@awaitEachGesture
                if (live.ending || live.openingAtRest || !live.coversPage() ||
                    ExpandOrigins.originOf(top::class) !== live.origin ||
                    owner.viewport.topLeft != Offset.Zero || owner.viewport.size != live.full) return@awaitEachGesture
                val list = owner.targets.singleOrNull { it.route == top && it.layout?.isAttached == true }
                    ?: return@awaitEachGesture
                val info = list.state.layoutInfo
                if (info.reverseLayout || info.orientation != Orientation.Vertical || !list.state.canScrollForward ||
                    list.state.isScrollInProgress || list.edge?.isInProgress == true) return@awaitEachGesture
                val area = list.bounds() ?: return@awaitEachGesture
                val margin = maxOf(cornerPx, viewConfiguration.minimumTouchTargetSize.width.toPx() / 2f)
                val p = down.position
                if (p.x <= area.left + margin || p.x >= area.right - margin ||
                    p.y <= area.top + info.beforeContentPadding + margin ||
                    p.y >= area.bottom - info.afterContentPadding - margin) return@awaitEachGesture

                val yInList = p.y - area.top + info.viewportStartOffset
                val item = info.visibleItemsInfo.singleOrNull { yInList >= it.offset && yInList < it.offset + it.size }
                    ?: return@awaitEachGesture
                if (!list.accepts(item.index)) return@awaitEachGesture
                val drag = OpeningDrag(owner, top, live, list, area)
                val tracker = VelocityTracker().apply { addPointerInputChange(down) }
                val slop = viewConfiguration.touchSlop
                var y = p.y - slop
                var worker: Job? = null
                owner.heldBy = top
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.singleOrNull() ?: break
                        if (change.id != down.id || change.isConsumed || !drag.valid()) break
                        tracker.addPointerInputChange(change)
                        if (!change.pressed) {
                            if (worker != null) {
                                val max = viewConfiguration.maximumFlingVelocity
                                drag.velocity = tracker.calculateVelocity().y.coerceIn(-max, max)
                                change.consume()
                            }
                            break
                        }
                        if (worker == null) {
                            if (change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) break
                            val delta = change.position - p
                            if (maxOf(abs(delta.x), abs(delta.y)) <= slop) continue
                            // 首次越过阈值就定向。右滑仍由宿主接手，斜滑、下拉和第二指不改判。
                            if (-delta.y <= 1.5f * abs(delta.x)) break
                            worker = scope.launch(start = CoroutineStart.UNDISPATCHED) { drag.run() }
                            list.worker = worker
                        }
                        if (!worker.isActive || !drag.moves.trySend(change.position.y - y).isSuccess) break
                        y = change.position.y
                        change.consume()
                    }
                } finally {
                    if (drag.velocity == null) worker?.cancel()
                    drag.moves.close()
                    try {
                        // 第二指也留在挡层，不能在落稳后突然按到按钮。
                        while (currentEvent.changes.any { it.pressed }) awaitPointerEvent()
                    } finally {
                        owner.heldBy = null
                    }
                }
            }
        }
    }

/** 只转交位移，不合成第二次按下。列表自身的 MutatorMutex 仍可让下一次真实触摸打断惯性。 */
private class OpeningDrag(
    private val owner: OpeningScroll,
    private val entry: PageRoute,
    private val opening: ExpandOrigins.ContentTransition,
    private val list: OpeningList,
    private val area: Rect,
) {
    val moves = Channel<Float>(Channel.UNLIMITED)
    var velocity: Float? = null
    private val full = opening.full
    private val parent = list.parent
    private var nestedY = 0f
    private var minY = 0f
    private var maxY = 0f

    fun valid(): Boolean {
        if (owner.stack.lastOrNull() !== entry || list !in owner.targets) return false
        val rect = list.bounds() ?: return false
        // 顶栏先消费的距离可能改变列表上沿，也可能在玻璃下整体平移正文。只容许这段位移和末帧亚像素误差。
        fun moved(dy: Float) = dy < minY - 1f || dy > maxY + 1f
        if (owner.viewport.size != full || abs(rect.left - area.left) > 1f || abs(rect.right - area.right) > 1f ||
            moved(rect.top - area.top) || moved(rect.bottom - area.bottom)) return false
        val live = ExpandOrigins.contentTransition.value ?: return true
        return live === opening && live.full == full && live.coversPage() &&
            ExpandOrigins.originOf(entry::class) === live.origin
    }

    private fun ScrollScope.move(delta: Offset, source: NestedScrollSource): Offset {
        if (!valid()) return Offset.Zero
        val pre = parent.dispatchPreScroll(delta, source)
        val body = Offset(0f, -scrollBy(pre.y - delta.y))
        val post = parent.dispatchPostScroll(body, delta - pre - body, source)
        nestedY += pre.y + post.y
        minY = minOf(minY, nestedY)
        maxY = maxOf(maxY, nestedY)
        return pre + body + post
    }

    private suspend fun fling(speed: Velocity): Velocity {
        val available = speed - parent.dispatchPreFling(speed)
        var left = available
        if (available.y != 0f && valid()) list.state.scroll {
            val body = this
            val linked = object : ScrollScope {
                override fun scrollBy(pixels: Float) =
                    -body.move(Offset(0f, -pixels), NestedScrollSource.SideEffect).y
            }
            left = Velocity(0f, -with(list.fling) { linked.performFling(-available.y) })
        }
        return speed - left + parent.dispatchPostFling(available - left, left)
    }

    suspend fun run() {
        val edge = list.edge
        try {
            list.state.scroll(MutatePriority.UserInput) {
                for (dy in moves) {
                    if (!valid()) return@scroll
                    val delta = Offset(0f, dy)
                    val source = NestedScrollSource.UserInput
                    if (edge == null) move(delta, source)
                    else edge.applyToScroll(delta, source) { move(it, source) }
                }
            }
            if (!valid()) return
            val speed = Velocity(0f, velocity ?: 0f)
            if (edge == null) fling(speed) else edge.applyToFling(speed, ::fling)
        } finally {
            moves.cancel()
            if (velocity == null && list.layout?.isAttached == true) {
                parent.dispatchPostFling(Velocity.Zero, Velocity.Zero)
                if (edge?.isInProgress == true) edge.applyToFling(Velocity.Zero) { Velocity.Zero }
            }
        }
    }
}

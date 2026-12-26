package io.github.dzhz.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import io.github.dzhz.ui.rememberHaptics
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import io.github.dzhz.ui.motion.springOver
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 滑到头的回弹：越拉越紧，松手弹回，甩到头也会冲出去一点再回来。上下到头时轻震一下，一次手势最多一次。
 *
 * 主题里装上，所有能滚的都有，不用一处处写。外面的下拉刷新、会折叠的顶栏、面板先用滚动，用剩下的才轮到回弹。
 * 内容不满一屏时系统不会用到它，整页的主列表要短了也能拉，见 [overScrollVertical]。
 */
internal class EdgeOverscrollFactory(private val tick: () -> Unit) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = EdgeOverscroll(tick)

    override fun equals(other: Any?) = other is EdgeOverscrollFactory && other.tick === tick

    override fun hashCode() = tick.hashCode()
}

private class EdgeOverscroll(private val tick: () -> Unit) : OverscrollEffect {
    val x = Stretch()
    val y = Stretch()

    override val node: DelegatableNode = StretchNode(this)
    override val isInProgress get() = x.out || y.out

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        if (source != NestedScrollSource.UserInput) return performScroll(delta)
        // 往回推先把推开的收掉，剩下的才滚内容，内容也滚到头了再推开
        val back = Offset(x.giveBack(delta.x), y.giveBack(delta.y))
        val rest = delta - back
        val left = rest - performScroll(rest)
        x.drag(left.x)
        y.drag(left.y)
        return delta
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        val held = y.out
        if (held) tick()
        val into = Velocity(x.letGo(velocity.x), y.letGo(velocity.y))
        val left = into - performFling(into)
        if (!held && abs(left.y) > 1f) tick()
        x.crash(left.x)
        y.crash(left.y)
    }
}

/**
 * 挂在一页的主滚动容器上：内容不满一屏也能拉一下再弹回。和默认的回弹同一个手感；外面有 [DropRefresh] 时，顶上往下拉归它。
 * 只认手指，滚轮不回弹。
 */
@Composable
fun Modifier.overScrollVertical(): Modifier {
    val haptics by rememberUpdatedState(rememberHaptics())
    val scope = rememberCoroutineScope()
    val edge = remember(scope) { PageStretch(scope) { haptics.lowTick() } }
    edge.y.range = LocalWindowInfo.current.containerSize.height.toFloat()
    edge.pull = LocalPull.current
    return clipToBounds()
        .pointerInput(edge) {
            awaitPointerEventScope { while (true) edge.pressed(awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) }
        }
        .nestedScroll(edge)
        .layout { measurable, constraints ->
            val content = measurable.measure(constraints)
            layout(content.width, content.height) { push(content, 0f, edge.y.offset) }
        }
}

private class PageStretch(scope: CoroutineScope, private val tick: () -> Unit) : NestedScrollConnection {
    val y = Stretch().also { it.scope = scope }
    var pull: DropRefreshState? = null
    private var held = false
    private var ticked = false

    fun pressed(now: Boolean) {
        if (now == held) return
        held = now
        if (now) ticked = false
        // 松手没带出惯性时没有别的事件来收，先弹回；有惯性的话 onPreFling 会接手
        else if (y.out) letGo(0f)
    }

    private fun tickOnce() {
        if (!ticked) tick()
        ticked = true
    }

    private fun letGo(velocity: Float): Float {
        tickOnce()
        return y.letGo(velocity)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource) =
        if (source == NestedScrollSource.UserInput && held) Offset(0f, y.giveBack(available.y)) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || !held || available.y == 0f || available.y > 0f && pull?.takesPull == true) return Offset.Zero
        y.drag(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity) = if (y.out) Velocity(0f, available.y - letGo(available.y)) else Velocity.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (abs(available.y) <= 1f) return Velocity.Zero
        tickOnce()
        y.crash(available.y)
        return Velocity(0f, available.y)
    }
}

/** 一个方向上被推开了多少。 */
private class Stretch {
    /** 拉到头要走多远：一屏。 */
    var range = 0f
    var scope: CoroutineScope? = null

    /** 内容被推开多少像素。 */
    var offset by mutableFloatStateOf(0f)
        private set

    /** 手指实际拉了多少，收紧之前的。 */
    private var raw = 0f
    private var rebound: Job? = null
    val out get() = abs(offset) > 1f

    /** 走满一屏只推开三分之一，越拉跟得越少。 */
    fun drag(delta: Float) {
        if (delta == 0f || range <= 0f) return
        grab()
        raw = (raw + delta).coerceIn(-range, range)
        val far = min(abs(raw) / range, 1f)
        offset = sign(raw) * range * (far - far * far + far * far * far / 3f)
    }

    /** 往回推的 [delta] 里，有多少用来收掉推开的那截。 */
    fun giveBack(delta: Float): Float {
        if (delta == 0f || !out) return 0f
        grab()
        if (sign(delta) == sign(raw)) return 0f
        if (abs(raw) <= abs(delta)) return (-raw).also { reset() }
        drag(delta)
        return delta
    }

    /** 弹回途中又按住：从此刻的位置接着拉，反推手指算拉了多少。 */
    private fun grab() {
        if (rebound?.isActive != true) return
        rebound?.cancel()
        val far = (abs(offset) / range.coerceAtLeast(1f)).coerceAtMost(1f / 3f)
        raw = sign(offset) * range * (1f - cbrt(1f - 3f * far))
    }

    /** 推开着松手：弹回去，返回还能用来滚内容的速度。往回甩的分一半给内容。 */
    fun letGo(velocity: Float): Float {
        if (!out) return velocity
        settle(velocity)
        return if (sign(velocity) == sign(offset)) 0f else velocity / 2.13f
    }

    /** 内容滚到头还剩速度：冲出去一点再回来。 */
    fun crash(velocity: Float) {
        if (velocity != 0f) settle(velocity / 1.53f) else if (!out) reset()
    }

    /** 临界阻尼弹回原位；甩得很猛的放慢一点。 */
    private fun settle(velocity: Float) {
        rebound?.cancel()
        val home = sign(if (out) offset else velocity)
        rebound = scope?.launch {
            AnimationState(offset, velocity).animateTo(0f, springOver(1f, if (abs(velocity) > 5000f) 0.55f else 0.4f, 1f)) {
                // 回到原位就停，不冲到另一头去
                if (value * home < 0f) cancelAnimation() else offset = value
            }
            reset()
        }
    }

    fun reset() {
        raw = 0f
        offset = 0f
    }
}

private class StretchNode(private val effect: EdgeOverscroll) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {
    override fun onAttach() {
        effect.x.scope = coroutineScope
        effect.y.scope = coroutineScope
    }

    override fun onDetach() {
        effect.x.scope = null
        effect.y.scope = null
        effect.x.reset()
        effect.y.reset()
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val screen = currentValueOf(LocalWindowInfo).containerSize
        effect.x.range = screen.width.toFloat()
        effect.y.range = screen.height.toFloat()
        val content = measurable.measure(constraints)
        return layout(content.width, content.height) {
            push(content, effect.x.offset, effect.y.offset)
        }
    }
}

/** 推开时才套图层，平时照常摆。 */
private fun Placeable.PlacementScope.push(content: Placeable, x: Float, y: Float) {
    val dx = round(x)
    val dy = round(y)
    if (dx == 0f && dy == 0f) content.place(0, 0) else content.placeWithLayer(0, 0) {
        translationX = dx
        translationY = dy
        clip = true
    }
}

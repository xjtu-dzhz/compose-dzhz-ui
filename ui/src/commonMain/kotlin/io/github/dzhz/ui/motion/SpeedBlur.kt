/*
 * 移植自 Mochi（mochi-compose contributors，Apache-2.0）的 MochiVelocityBlur、MochiAxisBlur：速度怎么量、多快开始糊、缩小了再糊都照原样，
 * 只留顺着滚动方向的那一轴；内容在边上不往外溢，直接接着边上的颜色糊。
 */
package io.github.dzhz.ui.motion

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 列表甩得很快时，顺着滚动方向糊一点，眼睛看到的是连起来的一片，不是一格一格的重影。慢慢滑着看不受影响，一停立刻清楚。
 * 挂在列表自己上（裁剪范围和它一样大）。[io.github.dzhz.ui.lists.PageList] 和自适应网格已经带了，自己搭的列表才要手动挂。
 */
fun Modifier.speedBlur(state: LazyListState, orientation: Orientation = Orientation.Vertical, enabled: Boolean = true): Modifier =
    if (enabled) this then SpeedBlurElement(state, orientation) else this

fun Modifier.speedBlur(state: LazyGridState, orientation: Orientation = Orientation.Vertical, enabled: Boolean = true): Modifier =
    if (enabled) this then SpeedBlurElement(state, orientation) else this

fun Modifier.speedBlur(state: LazyStaggeredGridState, orientation: Orientation = Orientation.Vertical, enabled: Boolean = true): Modifier =
    if (enabled) this then SpeedBlurElement(state, orientation) else this

fun Modifier.speedBlur(state: ScrollState, orientation: Orientation = Orientation.Vertical, enabled: Boolean = true): Modifier =
    if (enabled) this then SpeedBlurElement(state, orientation) else this

/** 一秒滑过这么远才开始糊、糊满；最多糊多少。 */
private val StartSpeed = 650.dp
private val FullSpeed = 3600.dp
private val MostBlur = 6.dp

private data class SpeedBlurElement(val state: ScrollableState, val orientation: Orientation) : ModifierNodeElement<SpeedBlurNode>() {
    override fun create() = SpeedBlurNode(state, orientation)

    override fun update(node: SpeedBlurNode) {
        val changed = node.state !== state
        node.state = state
        node.orientation = orientation
        if (changed) node.watch()
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() { name = "speedBlur" }
}

private class SpeedBlurNode(var state: ScrollableState, var orientation: Orientation) : Modifier.Node(), DrawModifierNode {
    /** 像素/秒，平滑过。 */
    private val speed = mutableFloatStateOf(0f)
    private var job: Job? = null
    private var layer: GraphicsLayer? = null
    private var effect: BlurEffect? = null
    private var effectRadius = -1f

    override fun onAttach() = watch()

    override fun onDetach() {
        job?.cancel()
        speed.floatValue = 0f
        release()
    }

    fun watch() {
        job?.cancel()
        speed.floatValue = 0f
        val source = state
        job = coroutineScope.launch {
            snapshotFlow { source.isScrollInProgress }.collectLatest { moving ->
                if (!moving) {
                    speed.floatValue = 0f
                    return@collectLatest
                }
                val track = trackOf(source)
                var last = 0L
                var still = 0
                while (true) {
                    val now = withFrameNanos { it }
                    val moved = track.moved()
                    if (last != 0L) {
                        val dt = ((now - last) / 1e9f).coerceIn(1e-4f, 0.05f)
                        if (moved < 0.5f) {
                            speed.floatValue = if (++still >= 2) 0f else speed.floatValue * exp(-dt / 0.01f)
                        } else {
                            still = 0
                            val fast = moved / dt
                            val before = speed.floatValue
                            // 快起来跟得慢一点，慢下来马上清楚
                            speed.floatValue = before + (fast - before) * (1f - exp(-dt / if (fast >= before) 0.022f else 0.01f))
                        }
                    }
                    last = now
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val density = requireDensity()
        val from = with(density) { StartSpeed.toPx() }
        val blur = with(density) { MostBlur.toPx() * ramp(speed.floatValue, from, FullSpeed.toPx()) }
        if (blur < 0.75f || size.width < 1f || size.height < 1f) {
            release()
            drawContent()
            return
        }
        // 糊得越多，先缩得越小再糊：看不出差别，省一大半
        val sigma = 0.57735f * blur + 0.5f
        val k = if (sigma >= 6.5f) 4 else if (sigma >= 3f) 2 else 1
        val low = if (k == 1) blur else ((sqrt((sigma * sigma - (k / 2.45f) * (k / 2.45f)).coerceAtLeast(0f)) / k - 0.5f) / 0.57735f).coerceAtLeast(0.5f)
        val radius = (low * 2f).roundToInt() / 2f
        val upright = orientation == Orientation.Vertical
        if (effect == null || effectRadius != radius) {
            // 另一轴留一点点：给 0 有的显卡驱动会整个跳过
            effect = if (upright) BlurEffect(0.1f, radius, TileMode.Clamp) else BlurEffect(radius, 0.1f, TileMode.Clamp)
            effectRadius = radius
        }
        val sx = if (upright) 1f else 1f / k
        val sy = if (upright) 1f / k else 1f
        val picture = layer ?: requireGraphicsContext().createGraphicsLayer().also {
            it.compositingStrategy = CompositingStrategy.Offscreen
            layer = it
        }
        picture.renderEffect = effect
        picture.record(IntSize(ceil(size.width * sx).toInt().coerceAtLeast(1), ceil(size.height * sy).toInt().coerceAtLeast(1))) {
            scale(sx, sy, Offset.Zero) { this@draw.drawContent() }
        }
        // 糊出边界的部分在这里裁；图层自己开裁剪，在电脑和网页上会把整张都裁没
        clipRect { scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(picture) } }
    }

    private fun release() {
        val old = layer ?: return
        if (isAttached) requireGraphicsContext().releaseGraphicsLayer(old)
        layer = null
    }
}

/** 和上一帧比走了多远。 */
private interface Track { fun moved(): Float }

private class ScrollTrack(val state: ScrollState) : Track {
    private var last = state.value
    override fun moved(): Float = abs(state.value - last).toFloat().also { last = state.value }
}

private fun trackOf(state: ScrollableState): Track = when (state) {
    is LazyListState -> ItemTrack({ state.firstVisibleItemIndex }, { state.firstVisibleItemScrollOffset }) { index ->
        val items = state.layoutInfo.visibleItemsInfo
        Around(items.firstOrNull { it.index == index }?.offset, items.size, items.sumOf { it.size }, state.layoutInfo.mainAxisItemSpacing)
    }
    is LazyGridState -> ItemTrack({ state.firstVisibleItemIndex }, { state.firstVisibleItemScrollOffset }) { index ->
        val upright = state.layoutInfo.orientation == Orientation.Vertical
        val items = state.layoutInfo.visibleItemsInfo
        Around(items.firstOrNull { it.index == index }?.offset?.let { if (upright) it.y else it.x }, items.size, items.sumOf { if (upright) it.size.height else it.size.width }, state.layoutInfo.mainAxisItemSpacing)
    }
    is LazyStaggeredGridState -> ItemTrack({ state.firstVisibleItemIndex }, { state.firstVisibleItemScrollOffset }) { index ->
        val upright = state.layoutInfo.orientation == Orientation.Vertical
        val items = state.layoutInfo.visibleItemsInfo
        Around(items.firstOrNull { it.index == index }?.offset?.let { if (upright) it.y else it.x }, items.size, items.sumOf { if (upright) it.size.height else it.size.width }, state.layoutInfo.mainAxisItemSpacing)
    }
    else -> ScrollTrack(state as ScrollState)
}

/** [at] 是上一帧的首项现在在哪，已经滑出去了就是 null；后面三个用来估一项多高。 */
private class Around(val at: Int?, val count: Int, val sizes: Int, val gap: Int)

private class ItemTrack(val first: () -> Int, val scrolled: () -> Int, val around: (Int) -> Around) : Track {
    private var index = first()
    private var offset = scrolled()

    override fun moved(): Float {
        val nowIndex = first()
        val nowOffset = scrolled()
        val seen = around(index)
        val far = when {
            nowIndex == index -> nowOffset - offset
            seen.at != null -> seen.at + offset
            seen.count == 0 -> 0
            else -> ((nowIndex - index) * (seen.sizes.toFloat() / seen.count + seen.gap)).roundToInt() + nowOffset - offset
        }
        index = nowIndex
        offset = nowOffset
        return abs(far).toFloat()
    }
}

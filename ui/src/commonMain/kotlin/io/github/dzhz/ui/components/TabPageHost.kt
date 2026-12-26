/*
 * 换页的缩放、淡出曲线和松手判定参考 Mochi（mochi-compose contributors，Apache-2.0）的 MochiTabPageTransition，按盒子的规则重写手势仲裁。
 */
package io.github.dzhz.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** 换页的样子。[Slide] 是以前的整排平移，留着给试验场对比。 */
enum class TabPageStyle { Depth, Slide }

/**
 * 底栏各页的宿主：去过的页留在组合里，点底栏或左右滑换页，新旧两页各自缩一点、淡一点交接。
 *
 * 左右滑归谁（[swipeEnabled] 时）：
 * - 从 [tabSwipeZone]（顶栏）或屏幕两侧 [EdgeBand] 内起手，归换页，哪怕页面里有能横滑的内容；
 * - 其他地方页面里的横滑优先，没人要才换页；
 * - [ownsHorizontalDrag]（切换条、滑杆）上起手，永远归它自己。
 */
@Composable
fun TabPageHost(
    pageCount: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: TabPageStyle = TabPageStyle.Depth,
    swipeEnabled: Boolean = true,
    page: @Composable (Int) -> Unit,
) {
    val state = remember(pageCount) { TabPageState(pageCount, selected) }
    // 每页各记各的：藏着的页上也有切换条，不能挡住当前页
    val regions = remember(pageCount) { List(pageCount) { SwipeRegions() } }
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val saved = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(state, selected, style) { state.settle(selected, style) }
    Box(
        modifier.fillMaxSize()
            .onGloballyPositioned { place[0] = it }
            .then(if (!swipeEnabled) Modifier else Modifier.pointerInput(state) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    // 鼠标拖页面是选字、拖东西，不换页
                    if (down.type == PointerType.Mouse) return@awaitEachGesture
                    val here = regions[current]
                    val at = place[0]?.takeIf { it.isAttached }?.localToWindow(down.position) ?: return@awaitEachGesture
                    if (here.hit(at, prefersTabs = false)) return@awaitEachGesture
                    val first = here.hit(at, prefersTabs = true) ||
                        down.position.x < EdgeBand.toPx() || down.position.x > size.width - EdgeBand.toPx()
                    val claimed = (
                        if (first) awaitClaim(down.id, viewConfiguration.touchSlop)
                        else awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }?.position?.x
                    ) ?: return@awaitEachGesture
                    val tracker = VelocityTracker()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val from = current
                    state.grab(from)
                    var moved = 0f
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        if (!change.pressed) break
                        moved = (change.position.x - claimed) / width
                        state.drag(from, moved)
                    }
                    val speed = tracker.calculateVelocity().x / width
                    val next = from - moved.sign.toInt()
                    val go = next in 0 until pageCount && moved != 0f &&
                        (abs(moved) > 0.5f || abs(speed) > FLING_PAGES_PER_SECOND && speed.sign == moved.sign)
                    state.letGo(if (go) abs(speed) else 0f)
                    if (go) select(next) else scope.launch { state.settle(from, TabPageStyle.Depth) }
                }
            }),
    ) {
        for (index in state.alive) key(index) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    when (style) {
                        TabPageStyle.Depth -> {
                            val v = state.shown(index)
                            alpha = depthAlpha(v)
                            val s = MIN_SCALE + (1f - MIN_SCALE) * v
                            scaleX = s
                            scaleY = s
                            // 整页一起变淡，里面叠着的卡片不会各淡各的
                            compositingStrategy = if (alpha > 0f && alpha < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                        }
                        TabPageStyle.Slide -> {
                            val at = index - state.slide.value
                            translationX = at * size.width
                            alpha = if (abs(at) >= 1f) 0f else 1f
                        }
                    }
                },
            ) {
                CompositionLocalProvider(LocalSwipeRegions provides regions[index]) {
                    saved.SaveableStateProvider(index) { page(index) }
                }
                // 不是当前页就盖一层：它还留在组合里，上面那页的空白处点下去会漏到它身上
                if (index != selected) Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown() } })
            }
        }
    }
}

/** 顶栏之类：在这上面左右滑一律是换页。 */
fun Modifier.tabSwipeZone(): Modifier = swipeRegion(prefersTabs = true)

/** 自己要横着拖的控件（切换条、滑杆）：在它上面起手，换页不抢。 */
fun Modifier.ownsHorizontalDrag(): Modifier = swipeRegion(prefersTabs = false)

private fun Modifier.swipeRegion(prefersTabs: Boolean): Modifier = composed {
    val regions = LocalSwipeRegions.current ?: return@composed this
    val place = remember { SwipeRegions.Region(prefersTabs) }
    DisposableEffect(regions) {
        regions.all += place
        onDispose { regions.all -= place }
    }
    onGloballyPositioned { place.coordinates = it }
}

/** 抢在页面内容前面等一次横向拖动：横着走过起步距离就占住，返回那一刻的 x；竖着走、抬手、多指都放弃。 */
private suspend fun AwaitPointerEventScope.awaitClaim(id: PointerId, slop: Float): Float? {
    var travelled = Offset.Zero
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val change = event.changes.firstOrNull { it.id == id } ?: return null
        if (!change.pressed || event.changes.size > 1) return null
        travelled += change.position - change.previousPosition
        if (abs(travelled.y) > slop && abs(travelled.y) >= abs(travelled.x)) return null
        if (abs(travelled.x) > slop) {
            change.consume()
            return change.position.x
        }
    }
}

internal val LocalSwipeRegions = staticCompositionLocalOf<SwipeRegions?> { null }

internal class SwipeRegions {
    class Region(val prefersTabs: Boolean) { var coordinates: LayoutCoordinates? = null }

    val all = mutableListOf<Region>()

    fun hit(at: Offset, prefersTabs: Boolean) = all.any {
        it.prefersTabs == prefersTabs && it.coordinates?.takeIf { c -> c.isAttached }?.boundsInWindow()?.contains(at) == true
    }
}

@Stable
private class TabPageState(private val count: Int, first: Int) {
    private val pages = List(count) { mutableFloatStateOf(if (it == first) 1f else 0f) }

    /** 整排平移的位置（旧样子）。 */
    val slide = Animatable(first.toFloat())

    /** 去过的、正要露出来的页，最后一个画在最上面。 */
    val alive = mutableStateListOf(first)
    private var job: Job? = null

    /** 松手时的速度（页 / 秒），接下来那一程从它走起。 */
    private var speed = 0f

    fun shown(index: Int): Float = pages[index].floatValue.coerceIn(0f, 1f)

    suspend fun settle(target: Int, style: TabPageStyle) = coroutineScope {
        job?.cancel()
        raise(target)
        val start = speed
        speed = 0f
        job = launch {
            if (style == TabPageStyle.Slide) {
                pages.forEachIndexed { i, page -> page.floatValue = if (i == target) 1f else 0f }
                slide.animateTo(target.toFloat(), tween(360, easing = SlideEasing))
            } else {
                slide.snapTo(target.toFloat())
                pages.forEachIndexed { i, page ->
                    val to = if (i == target) 1f else 0f
                    val from = page.floatValue
                    if (from != to) launch {
                        animate(from, to, if (to > from) start else -start, spring(1f, 320f, 0.001f)) { v, _ -> page.floatValue = v }
                    }
                }
            }
        }
    }

    fun grab(from: Int) {
        job?.cancel()
        raise(from)
    }

    fun letGo(pagesPerSecond: Float) {
        speed = pagesPerSecond
    }

    /** 从 [from] 往旁边拖了 [moved] 页（向右为正）。没有下一页时只让一点点。 */
    fun drag(from: Int, moved: Float) {
        val next = from - moved.sign.toInt()
        val far = abs(moved).coerceAtMost(1f)
        val real = next in 0 until count && next != from
        val away = if (real) far else 0.12f * (1f - 1f / (far * 0.55f / 0.12f + 1f))
        if (real) raise(next)
        pages.forEachIndexed { i, page ->
            page.floatValue = when { i == from -> 1f - away; real && i == next -> away; else -> 0f }
        }
    }

    private fun raise(index: Int) {
        if (alive.lastOrNull() == index) return
        alive.remove(index)
        alive.add(index)
    }
}

/** 离到位还剩这么多时才开始显出：中途两页都很淡，不会叠着两层字。 */
internal fun depthAlpha(shown: Float): Float {
    val t = ((shown - 0.35f) / 0.65f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private const val MIN_SCALE = 0.94f
private const val FLING_PAGES_PER_SECOND = 1.2f

/** 两侧这么宽的一条里起手归换页。最外沿二三十 dp 是系统返回手势，轮不到应用。 */
private val EdgeBand = 72.dp
private val SlideEasing = CubicBezierEasing(0.22f, 0.72f, 0.20f, 1f)

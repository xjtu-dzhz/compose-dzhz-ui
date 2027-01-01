/*
 * 换页的缩放、淡出曲线和松手判定参考 Mochi（mochi-compose contributors，Apache-2.0）的 MochiTabPageTransition，手势仲裁重写。
 */
package io.github.dzhz.ui.page

import io.github.dzhz.ui.glass.base.LocalPreparationBudget

import io.github.dzhz.ui.motion.smooth
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 并排几页之间换页的进度：每页各记一份「显出多少」，点底栏、左右滑、滑一半放弃都改它。
 * 只管进度，页面怎么摆由宿主决定，绘制时用 [TabPageMotion.draw]。
 */
@Stable
class TabPageMotion(private val count: Int, first: Int) {
    private val pages = List(count) { mutableFloatStateOf(if (it == first) 1f else 0f) }
    private var job: Job? = null

    /** 松手时的速度（页 / 秒），接下来那一程从它走起。 */
    private var speed = 0f

    private var running by mutableStateOf(false)

    /** 正在换页：手指拖着，或者还没走到位。 */
    val moving: Boolean get() = running || pages.any { it.floatValue > 0f && it.floatValue < 1f }

    /** 画在上面的那页：正要显出来的，滑一半放弃时是正要退回去的。 */
    var top by mutableIntStateOf(first)
        private set

    /** [index] 这页显出了多少，0 = 看不见，1 = 到位。绘制时读。 */
    fun shown(index: Int): Float = pages.getOrNull(index)?.floatValue?.coerceIn(0f, 1f) ?: 0f

    /** 换到 [target]：从此刻的样子接着走。 */
    suspend fun settle(target: Int) = coroutineScope {
        job?.cancel()
        // 滑了一小段又放弃：退回去的那页还在上面淡掉，底下这页不动
        if (shown(target) == 0f || shown(top) == 0f) top = target
        val start = speed
        speed = 0f
        running = true
        val mine = launch {
            pages.forEachIndexed { i, page ->
                val to = if (i == target) 1f else 0f
                val from = page.floatValue
                if (from != to) launch {
                    animate(from, to, if (to > from) start else -start, spring(1f, 320f, 0.001f)) { v, _ -> page.floatValue = v }
                }
            }
        }
        // 首次选中本页时没有动画，任务可能已同步完成。先登记再订阅，避免一直拦截输入。
        job = mine
        mine.invokeOnCompletion { if (job === mine) running = false }
    }

    fun snapTo(target: Int) {
        job?.cancel()
        top = target
        pages.forEachIndexed { i, page -> page.floatValue = if (i == target) 1f else 0f }
    }

    /** 接管时记下已经露出的另一页。点底栏可以跨页，不能假设它紧挨着选中页。 */
    internal fun grab(from: Int): Int {
        job?.cancel()
        return pages.indices.filter { it != from && shown(it) > 0f }.maxByOrNull { shown(it) } ?: from
    }

    internal fun letGo(pagesPerSecond: Float) {
        speed = pagesPerSecond
    }

    /** 从 [from] 往旁边拖了 [moved] 页（向右为正）。没有下一页时只让一点点。 */
    internal fun drag(from: Int, next: Int, moved: Float) {
        val far = abs(moved).coerceAtMost(1f)
        val real = next in 0 until count && next != from
        val away = if (real) far else 0.12f * (1f - 1f / (far * 0.55f / 0.12f + 1f))
        // 壁纸上只有顶层淡入淡出。接管或松手时翻转层次也会让画面突变。
        if (real && shown(next) == 0f) top = next
        pages.forEachIndexed { i, page ->
            page.floatValue = when { i == from -> 1f - away; real && i == next -> away; else -> 0f }
        }
    }

    /**
     * 把 [index] 这页画成此刻的样子：缩一点、淡一点，两页在中途都很淡，不会叠着两层字。
     *
     * @param dissolve 页面后面铺着壁纸时用：两页都变淡会闪出底色，改成下面那页不动、上面那页淡入淡出
     */
    fun draw(scope: GraphicsLayerScope, index: Int, dissolve: Boolean = false) = with(scope) {
        val v = shown(index)
        if (v <= 0f) {
            // 看不见的页挪出屏幕：它还留在组合里，不挪开会接到点击
            alpha = 0f
            translationX = size.width
            return@with
        }
        alpha = if (!dissolve) depthAlpha(v) else if (index == top) smooth(v) else 1f
        val s = if (dissolve) 1f else MIN_SCALE + (1f - MIN_SCALE) * v
        scaleX = s
        scaleY = s
        // 整页一起变淡，里面叠着的卡片不会各淡各的
        compositingStrategy = if (alpha > 0f && alpha < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
}

/** 一页里各块地方归谁滑，见 [tabPageSwipe]。每页各记各的：藏着的页上也有切换条，不能挡住当前页。 */
@Stable
class TabSwipeRegions {
    internal class Region(val prefersTabs: Boolean) { var coordinates: LayoutCoordinates? = null }

    internal val all = mutableListOf<Region>()

    internal fun hit(at: Offset, prefersTabs: Boolean) = all.any {
        it.prefersTabs == prefersTabs && it.coordinates?.takeIf { c -> c.isAttached }?.boundsInWindow()?.contains(at) == true
    }
}

/** 页面内容包在里面，里头的 [tabSwipeZone]、[ownsHorizontalDrag] 才登记得上。 */
@Composable
fun ProvideTabSwipeRegions(regions: TabSwipeRegions, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalTabSwipeRegions provides regions, content = content)

/**
 * 左右滑换页，挂在各页外面那一层。滑动归谁：
 * - 从 [tabSwipeZone]（顶栏）或屏幕两侧 [EdgeBand] 内起手，归换页，哪怕页面里有能横滑的内容；
 * - 其他地方页面里的横滑优先，没人要才换页；
 * - [ownsHorizontalDrag]（切换条、滑杆、左滑出操作的行）上起手，永远归它自己；
 * - 按住超过长按的时间再动，是长按拖动（排序），不换页。
 *
 * @param regions 此刻这一页的 [TabSwipeRegions]
 * @param onSelect 换到这一页；不让换就返回 false，页面自己退回去
 */
fun Modifier.tabPageSwipe(
    motion: TabPageMotion,
    enabled: Boolean,
    pageCount: Int,
    current: () -> Int,
    regions: () -> TabSwipeRegions?,
    onSelect: (Int) -> Boolean,
): Modifier = composed {
    val page by rememberUpdatedState(current)
    val here by rememberUpdatedState(regions)
    val select by rememberUpdatedState(onSelect)
    val scope = rememberCoroutineScope()
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    if (!enabled) return@composed this
    onGloballyPositioned { place[0] = it }.pointerInput(motion, pageCount) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // 鼠标拖页面是选字、拖东西，不换页
            if (down.type == PointerType.Mouse) return@awaitEachGesture
            val from = page()
            if (from !in 0 until pageCount) return@awaitEachGesture
            val at = place[0]?.takeIf { it.isAttached }?.localToWindow(down.position) ?: return@awaitEachGesture
            val marks = here()
            val takingOver = motion.moving
            if (!takingOver && marks?.hit(at, prefersTabs = false) == true) return@awaitEachGesture
            val first = takingOver || marks?.hit(at, prefersTabs = true) == true ||
                down.position.x < EdgeBand.toPx() || down.position.x > size.width - EdgeBand.toPx()
            val slop = viewConfiguration.touchSlop
            val claim = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                if (first) awaitClaim(down.id, slop)
                else awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            } ?: return@awaitEachGesture
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            val width = size.width.toFloat().coerceAtLeast(1f)
            val other = motion.grab(from)
            val start = motion.shown(other) * (from - other).toFloat().sign
            var moved = start
            var next = other
            var change = claim
            while (true) {
                tracker.addPosition(change.uptimeMillis, change.position)
                change.consume()
                if (!change.pressed) break
                // 回拉到按下位置附近就归零。只扣触摸阈值，不能把跨过阈值的整帧都丢掉。
                val dx = change.position.x - down.position.x
                moved = start + dx.sign * (abs(dx) - slop).coerceAtLeast(0f) / width
                next = if (start != 0f && moved.sign == start.sign) other else from - moved.sign.toInt()
                motion.drag(from, next, moved)
                change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            }
            val speed = tracker.calculateVelocity().x / width
            val go = next in 0 until pageCount && moved != 0f &&
                (abs(moved) > 0.5f || abs(speed) > FLING_PAGES_PER_SECOND && speed.sign == moved.sign)
            motion.letGo(if (go) abs(speed) else 0f)
            // 没换成（滑得不够，或宿主没答应）就回原页；答应了由宿主按新的选中项走完
            if (!go || !select(next)) scope.launch { motion.settle(from) }
        }
    }
}

/**
 * 底栏各页的宿主：点底栏或左右滑换页，新旧两页各自缩一点、淡一点交接。手势规则见 [tabPageSwipe]。
 *
 * 去过的页留在组合里；没去过的页在界面静止时分段预先组合好（只组合，里面的副作用等真切过去才跑）。
 * 藏着的页不接触摸、算看不见（见 [LocalPageVisible]）：常驻动画停下，开着的面板和菜单跟着消失；换页时收起键盘。
 *
 * @param animated 换页时交接；false 时直接换，宽屏侧栏用
 * @param overWallpaper 页面后面铺着壁纸：两页都变淡会闪出底色，改成只有上面那页淡入淡出
 * @param canSelect 能不能滑到这一页
 * @param motion 换页的进度，外面要知道是不是正在换页时自己建一个传进来
 * @param prewarm 这一页可以提前落地：连副作用（读缓存、解图）也在后台先跑完，切过去第一帧就是现成的
 */
@Composable
fun TabPageHost(
    pageCount: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    swipeEnabled: Boolean = animated,
    overWallpaper: Boolean = false,
    canSelect: (Int) -> Boolean = { true },
    prewarm: (Int) -> Boolean = { false },
    motion: TabPageMotion = remember(pageCount) { TabPageMotion(pageCount, selected) },
    page: @Composable (Int) -> Unit,
) {
    val regions = remember(pageCount) { List(pageCount) { TabSwipeRegions() } }
    val saved = rememberSaveableStateHolder()
    val current by rememberUpdatedState(selected)
    val latestPage by rememberUpdatedState(page)
    val outerVisible by rememberUpdatedState(LocalPageVisible.current)
    LaunchedEffect(motion, selected, animated) { if (animated) motion.settle(selected) else motion.snapTo(selected) }
    ClearFocusOnSwitch(selected)
    val contents = remember(pageCount) { mutableStateMapOf<Int, TabContent>() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateFlow
    val preparation = remember { TabPreparation() }
    val transition by rememberUpdatedState(LocalPageTransitionRunning.current)
    val budget = LocalPreparationBudget.current
    LaunchedEffect(contents, lifecycle, motion, budget) {
        precomposeTabs(pageCount, contents, { current }, {
            outerVisible.value && !transition.value && !motion.moving && preparation.idle()
        }, lifecycle, budget)
    }
    Box(
        modifier.fillMaxSize().tabPageSwipe(
            motion, animated && swipeEnabled, pageCount, { current }, { regions.getOrNull(current) },
            { to -> canSelect(to).also { if (it) onSelect(to) } },
        ),
    ) {
        for (index in 0 until pageCount) key(index) {
            val active = index == selected
            val activeNow by rememberUpdatedState(active)
            val showing by remember(motion) { derivedStateOf { animated && motion.shown(index) > 0f } }
            // 换进来的页等到位才算看得见：它一变可见，页内的常驻动画、取数都跟着重组，挤在换页那一帧里会把开头卡住
            val visible by remember(motion, animated) { derivedStateOf { activeNow && (!animated || motion.shown(index) == 1f) } }
            val content = remember {
                // 换过来的页不演内部入场：整页淡入已经够了，控件再各自动一遍太吵
                val opened = active
                val seen = PageSignal { visible && outerVisible.value }
                TabContent(ready = opened, prewarm = prewarm(index)) {
                    CompositionLocalProvider(
                        LocalPageVisible provides seen,
                        LocalTabPreparation provides preparation,
                        LocalEnterAnimations provides if (opened) PageSignal.True else PageSignal.False,
                    ) { ProvideTabSwipeRegions(regions[index]) { saved.SaveableStateProvider(index) { latestPage(index) } } }
                }
            }
            DisposableEffect(content) {
                contents[index] = content
                onDispose {
                    contents.remove(index)
                    content.cancel()
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    // 藏着的页沿用上一次的尺寸，外面做尺寸动画时不跟着逐帧重排
                    .freezeLayoutWhile { !activeNow && !showing }
                    .excludeFromPageText(!active)
                    .zIndex(if (if (animated) index == motion.top else active) 1f else 0f)
                    .graphicsLayer { if (animated) motion.draw(this, index, overWallpaper) else alpha = if (activeNow) 1f else 0f }
                    .pointerInput(motion, animated) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                // 横滑由外层先接。换页期间两页都不接内容点击，避免点到透明按钮。
                                if (!activeNow || animated && motion.moving) event.changes.forEach { it.consume() }
                            }
                        }
                    },
            ) { TabContentSlot(content) { activeNow || showing } }
        }
    }
}

/** 藏起来的页还在组合里，输入框的焦点不会自己走：不清掉的话键盘跟着换到别的页，从别的应用回来时系统还会把它弹出来。 */
@Composable
private fun ClearFocusOnSwitch(selected: Int) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val first = remember { selected }
    var moved by remember { mutableStateOf(false) }
    LaunchedEffect(selected) {
        if (!moved && selected == first) return@LaunchedEffect
        moved = true
        focus.clearFocus(force = true)
        keyboard?.hide()
    }
}

/** 顶栏之类：在这上面左右滑一律是换页。 */
fun Modifier.tabSwipeZone(): Modifier = swipeRegion(prefersTabs = true)

/** 自己要横着拖的东西（切换条、滑杆、左滑出操作的行、能平移的图）：在它上面起手，换页不抢。 */
fun Modifier.ownsHorizontalDrag(): Modifier = swipeRegion(prefersTabs = false)

private fun Modifier.swipeRegion(prefersTabs: Boolean): Modifier = composed {
    val regions = LocalTabSwipeRegions.current ?: return@composed this
    val place = remember { TabSwipeRegions.Region(prefersTabs) }
    DisposableEffect(regions) {
        regions.all += place
        onDispose { regions.all -= place }
    }
    onGloballyPositioned { place.coordinates = it }
}

/** 抢在页面内容前面等一次横向拖动：横着走过起步距离就占住，返回越过阈值的那次采样；竖着走、抬手、多指都放弃。 */
private suspend fun AwaitPointerEventScope.awaitClaim(id: PointerId, slop: Float): PointerInputChange? {
    var travelled = Offset.Zero
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val change = event.changes.firstOrNull { it.id == id } ?: return null
        if (!change.pressed || event.changes.size > 1) return null
        travelled += change.position - change.previousPosition
        if (abs(travelled.y) > slop && abs(travelled.y) >= abs(travelled.x)) return null
        if (abs(travelled.x) > slop) {
            change.consume()
            return change
        }
    }
}

private val LocalTabSwipeRegions = staticCompositionLocalOf<TabSwipeRegions?> { null }

/** 离到位还剩这么多时才开始显出：中途两页都很淡，不会叠着两层字。 */
internal fun depthAlpha(shown: Float): Float {
    return smooth((shown - 0.35f) / 0.65f)
}

private const val MIN_SCALE = 0.94f
private const val FLING_PAGES_PER_SECOND = 1.2f

/** 两侧这么宽的一条里起手归换页。最外沿二三十 dp 是系统返回手势，轮不到应用。 */
private val EdgeBand = 72.dp

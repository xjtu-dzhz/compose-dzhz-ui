package io.github.dzhz.ui.page

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.SubcomposeLayoutState
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.lifecycle.Lifecycle
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import io.github.dzhz.ui.glass.base.PreparationBudget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 一页的内容：组合在自己的子组合里，可以先分帧预组合、组合好再接进布局。
 * [ready] 之前这一页只有外壳和底色。
 */
@Stable
internal class TabContent(ready: Boolean, val prewarm: Boolean, val content: @Composable () -> Unit) {
    val layout = SubcomposeLayoutState()

    /** 已落到界面树上（节点建好、副作用开始跑）。 */
    var ready by mutableStateOf(ready)
        private set

    /** 已在后台组合完、还没落地。 */
    var composed by mutableStateOf(false)
        private set
    private var pending: SubcomposeLayoutState.PausedPrecomposition? = null

    /** 推进一段预组合，最多 [slice]；返回是否已组合完。已落地的页什么都不做。 */
    fun advance(slice: Duration): Boolean {
        if (ready) return true
        val work = pending ?: layout.createPausedPrecomposition(TAB_SLOT, content).also { pending = it }
        if (!work.isComplete) {
            val start = TimeSource.Monotonic.markNow()
            work.resume { start.elapsedNow() > slice }
        }
        composed = work.isComplete
        return composed
    }

    /**
     * 要显示了：把没做完的组合一口气做完、落到界面树上，随后的 subcompose 直接接管这份组合。
     * 在测量里调——切过来的第一帧内容就在，不先出一帧空白（懒列表的预取也是这样在测量时补完）。
     */
    fun finish() {
        pending?.let { work ->
            while (!work.isComplete) work.resume { false }
            work.apply()
        }
        pending = null
        ready = true
    }

    fun cancel() {
        pending?.cancel()
        pending = null
        composed = false
    }

    /** 后台还有活：没组合完，或组合完了、这一页允许提前落地而还没落地。 */
    val backgroundWork: Boolean get() = !ready && (!composed || prewarm)
}

/** [active]：这一页正被选中，或正被手指带出来（在测量里读，切过来时这一层随之重新测量）。 */
@Composable
internal fun TabContentSlot(tab: TabContent, active: () -> Boolean) {
    SubcomposeLayout(tab.layout, Modifier.fillMaxSize()) { constraints ->
        if (!tab.ready && active()) tab.finish()
        // 与 Box 一致：子项不受最小尺寸约束，都从左上角摆
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = if (tab.ready) subcompose(TAB_SLOT, tab.content).map { it.measure(loose) } else emptyList()
        layout(constraints.maxWidth, constraints.maxHeight) { placeables.forEach { it.place(0, 0) } }
    }
}

private const val TAB_SLOT = "content"

/** 每段预组合最多花的时间：段与段之间让出主线程，留够帧自己的组合、布局和绘制。 */
private val PRECOMPOSE_SLICE = 4.milliseconds
private val PRECOMPOSE_GAP = 8.milliseconds

/** 开始后台预组合前观察界面的时长：刚松手、动画之间的空档都不算安静。 */
private val PRECOMPOSE_SETTLE = 400.milliseconds

/** 确认安静后连续做这么久再复查，复查只看 [PRECOMPOSE_RECHECK]。 */
private val PRECOMPOSE_BURST = 150.milliseconds
private val PRECOMPOSE_RECHECK = 120.milliseconds

/**
 * 观察窗里界面忙的时间占比低于它算安静。逐帧动画（加载圈、惯性滚动、转场）几乎一直忙；
 * 常驻的小循环（底栏上的小动画，每次只重组一下）只占一小部分，不该挡住预组合。
 */
private const val PRECOMPOSE_BUSY_RATIO = 0.5

/**
 * 界面忙不忙：任一 Recomposer 有待做的重组、或有动画在等下一帧（加载圈、惯性滚动、转场）都算忙。
 * 只看触摸不够——没人碰屏幕时加载圈照样在转，这时插一大块活就是掉帧。
 */
@OptIn(ExperimentalCoroutinesApi::class)
private val uiBusy: Flow<Boolean> = Recomposer.runningRecomposers.flatMapLatest { recomposers ->
    if (recomposers.isEmpty()) {
        flowOf(false)
    } else {
        combine(recomposers.map { it.state }) { states -> states.any { it != Recomposer.State.Idle } }
    }
}

/** 观察 [window] 这么久，忙的占比低于 [PRECOMPOSE_BUSY_RATIO] 才算安静。 */
private suspend fun uiQuietFor(window: Duration): Boolean {
    var busySince: TimeMark? = null
    var busyTotal = Duration.ZERO
    withTimeoutOrNull(window) {
        uiBusy.collect { busy ->
            val since = busySince
            if (busy && since == null) busySince = TimeSource.Monotonic.markNow()
            if (!busy && since != null) {
                busyTotal += since.elapsedNow()
                busySince = null
            }
        }
    }
    busySince?.let { busyTotal += it.elapsedNow() }
    return busyTotal < window * PRECOMPOSE_BUSY_RATIO
}

/** 每个换页宿主只观察自己下面的看板。触摸状态在准备协程里读取，不触发页面重组。 */
internal class TabPreparation {
    private val blockers = mutableStateListOf<() -> Boolean>()

    fun observe(busy: () -> Boolean): () -> Unit {
        blockers.add(busy)
        return { blockers.remove(busy) }
    }

    fun idle(): Boolean = blockers.none { it() }
}

internal val LocalTabPreparation = staticCompositionLocalOf<TabPreparation?> { null }

/** 允许短暂的常驻动画。忙时跳过这一批，连续两次忙再回到长观察窗。 */
internal suspend fun awaitTabSlice(busy: Flow<Boolean> = uiBusy, available: () -> Boolean): Boolean {
    repeat(2) {
        delay(PRECOMPOSE_GAP)
        if (!available()) return false
        // 读取 Recomposer 状态也可能挂起。最后一次检查和推进预组合之间不能再让出 UI 线程。
        if (!busy.first()) return available()
    }
    return false
}

/** 下一个要后台组合的页：从左到右，跳过当前页（当前页另行处理）。 */
internal fun precomposeTarget(pageCount: Int, pending: Set<Int>, selected: Int): Int? =
    (0 until pageCount).firstOrNull { it in pending && it != selected }

/**
 * 没选中的页：主界面露着、应用在前台、界面静止时在后台分段组合。
 *
 * 默认**只组合不落地**——节点、`LaunchedEffect` 里的取数都等用户真切过来才发生，页面行为
 * 与第一次点开时完全一样，只是组合这一大块提前做完了；切过来时由 [TabContentSlot] 在测量里补完并落地。
 * [TabPageHost] 的 `prewarm` 的页组合完还会在静止时落地：副作用（读缓存、解图）先跑完，下一帧在后台完成首次测量，
 * 切过来时第一帧就是现成的。
 */
internal suspend fun precomposeTabs(
    pageCount: Int,
    contents: Map<Int, TabContent>,
    selected: () -> Int,
    visible: () -> Boolean,
    lifecycleState: StateFlow<Lifecycle.State>,
    budget: PreparationBudget? = null,
) {
    var settle = PRECOMPOSE_SETTLE
    while (true) {
        snapshotFlow {
            val current = selected()
            contents.any { (index, c) -> index != current && c.backgroundWork }
        }.first { it }
        // 应用不在前台（锁屏、切走）时不做：后台没人看，也不该在窗口不可见时占主线程
        if (!lifecycleState.value.isAtLeast(Lifecycle.State.STARTED)) {
            settle = PRECOMPOSE_SETTLE
            lifecycleState.first { it.isAtLeast(Lifecycle.State.STARTED) }
            continue
        }
        if (!visible()) {
            settle = PRECOMPOSE_SETTLE
            snapshotFlow { visible() }.first { it }
            continue
        }
        val active = selected()
        if (!uiQuietFor(settle)) {
            settle = PRECOMPOSE_SETTLE
            continue
        }
        settle = PRECOMPOSE_RECHECK
        val burst = TimeSource.Monotonic.markNow()
        while (burst.elapsedNow() < PRECOMPOSE_BURST) {
            val allowed = awaitTabSlice {
                lifecycleState.value.isAtLeast(Lifecycle.State.STARTED) && active == selected() && visible()
            }
            if (!allowed) {
                settle = PRECOMPOSE_SETTLE
                break
            }
            // 等待期间这一页可能已被切过去、在测量里落地：目标在等完之后再挑
            val pending = contents.filterValues { it.backgroundWork }.keys
            val index = precomposeTarget(pageCount, pending, selected()) ?: break
            val target = contents[index] ?: break
            val permit = budget?.request(PreparationBudget.Part.Tab)
            if (budget != null && permit == null) {
                settle = PRECOMPOSE_SETTLE
                break
            }
            try {
                if (!target.composed) {
                    target.advance(PRECOMPOSE_SLICE)
                } else {
                    // 允许提前落地的页：落地后下一帧在后台量好，那一帧较重，之后重新观察整段
                    target.finish()
                    settle = PRECOMPOSE_SETTLE
                    break
                }
            } finally {
                permit?.release()
            }
        }
    }
}

/** [frozen] 为真时沿用上一次的测量约束，子树不跟着父布局尺寸动画重排。 */
@Composable
internal fun Modifier.freezeLayoutWhile(frozen: () -> Boolean): Modifier {
    val last = remember { arrayOfNulls<Constraints>(1) }
    return this.layout { measurable, constraints ->
        val use = if (frozen()) last[0] ?: constraints else constraints.also { last[0] = it }
        val placeable = measurable.measure(use)
        layout(constraints.constrainWidth(placeable.width), constraints.constrainHeight(placeable.height)) {
            placeable.place(0, 0)
        }
    }
}

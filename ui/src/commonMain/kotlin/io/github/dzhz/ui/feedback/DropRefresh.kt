package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.glass.GlassTopBarScrollBehavior
import io.github.dzhz.ui.glass.LocalGlassScrollReporter
import io.github.dzhz.ui.glass.LocalTopBarScrollGate
import io.github.dzhz.ui.glass.TopBarScrollGate
import io.github.dzhz.ui.input.AppShortcut
import io.github.dzhz.ui.input.isRefreshKey
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.smooth
import io.github.dzhz.ui.surface.floatingSurface
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 一页的刷新：在不在拉、怎么拉。平时不用管它；顶栏要接着显示「正在刷新」时，
 * 建一份，[DropRefresh] 和 `BoardTopBar` 都给它。
 */
@Stable
class RefreshState internal constructor(refreshing: Boolean) {
    /** 数据还在拉。 */
    var refreshing by mutableStateOf(refreshing)
        internal set
    internal var onRefresh: () -> Unit = {}

    /** 有顶栏接着显示「正在刷新」：下拉的圆钮不必一直占着，停一下就收起。 */
    internal var shownInBar by mutableStateOf(false)

    /** 去刷新；已经在拉就并进这一轮，不重复发请求。 */
    fun refresh() {
        if (!refreshing) onRefresh()
    }
}

@Composable
fun rememberRefreshState(refreshing: Boolean, onRefresh: () -> Unit): RefreshState {
    val state = remember { RefreshState(refreshing) }
    val latest by rememberUpdatedState(onRefresh)
    SideEffect {
        state.refreshing = refreshing
        state.onRefresh = { latest() }
    }
    return state
}

/**
 * 下拉刷新：顶上拉出一颗实底圆钮。拉得快它会被拽长一点，停下来弹回去；弧随距离画满就是拉够了，轻震一下。
 * 松手才刷新，没松手之前往回推，弧又退回去。刷新时弧转着，内容照常能滚，往上推就把圆钮收起来、数据接着拉；
 * 好了以后弧合拢、写成对勾，再收回顶上。
 *
 * 键鼠下另有 F5 / Ctrl+R 和顶栏的刷新按钮（见 [LocalPageRefresh]），走的是同一次 [onRefresh]；已经在拉时不重复发请求。
 *
 * @param topPadding 从多低的地方开始算空出来的部分，通常是顶栏的下沿
 * @param scrollBehavior 本页会折叠的顶栏：下拉先把它展开到底，展开完才算下拉
 * @param showLoading 不是下拉引起的加载（打开页面、切回前台）要不要也露出圆钮
 */
@Composable
fun DropRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    color: Color = Color.Unspecified,
    scrollBehavior: GlassTopBarScrollBehavior? = null,
    showLoading: Boolean = true,
    content: @Composable () -> Unit,
) = DropRefresh(rememberRefreshState(refreshing, onRefresh), modifier, topPadding, color, scrollBehavior, showLoading, content)

/** 同上，和顶栏共用一份 [refresh]：顶栏接着显示时，圆钮停 0.6 秒，没拉完也先收起，不写对勾。 */
@Composable
fun DropRefresh(
    refresh: RefreshState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    color: Color = Color.Unspecified,
    scrollBehavior: GlassTopBarScrollBehavior? = null,
    showLoading: Boolean = true,
    content: @Composable () -> Unit,
) {
    val refreshing = refresh.refreshing
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val gate = LocalTopBarScrollGate.current
    val state = remember { DropRefreshState() }
    state.scope = scope
    state.trigger = with(density) { 84.dp.toPx() }
    state.haptics = haptics
    state.refresh = refresh::refresh
    state.bar = remember(scrollBehavior, gate) { scrollBehavior?.let { BarFirst(it.nestedScrollConnection, gate) } }
    LaunchedEffect(refreshing) { state.follow(refreshing, showLoading) }
    // 松手请求过了，应用却一直没开始（没网、正忙）：不等了，收回去
    LaunchedEffect(state.asked, refreshing) {
        if (state.asked == 0 || refreshing) return@LaunchedEffect
        delay(START_LIMIT_MS)
        state.giveUp()
    }
    LaunchedEffect(state.busy, state.asked, refresh.shownInBar) {
        if (!state.busy || !refresh.shownInBar) return@LaunchedEffect
        delay(HAND_OVER_MS)
        state.tuckAway()
    }
    LaunchedEffect(state.busy) {
        if (!state.busy) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            state.turn = (state.turn + (now - last) / 1e9f * 330f) % 360f
            last = now
        }
    }
    AppShortcut { event -> event.isRefreshKey.also { if (it) state.start() } }
    ProvidePageRefresh(state::start)
    if (scrollBehavior != null) DisposableEffect(scrollBehavior, state) {
        scrollBehavior.holdCollapse(state) { state.pull.value > 0.5f }
        onDispose { scrollBehavior.holdCollapse(state, null) }
    }
    val visible by remember { derivedStateOf { state.pull.value > 0.5f } }
    // 里面的列表据此把实际滚动位置报给顶栏；没给 scrollBehavior 就沿用外层骨架的
    val reporter = scrollBehavior ?: LocalGlassScrollReporter.current
    Box(
        modifier.clipToBounds().nestedScroll(state).pointerInput(state) {
            awaitPointerEventScope { while (true) state.held = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed } }
        },
    ) {
        Box(Modifier.offset { IntOffset(0, state.pull.value.roundToInt()) }) {
            CompositionLocalProvider(LocalPull provides state, LocalGlassScrollReporter provides reporter, content = content)
        }
        // 只在顶栏以下露面，往上收时像藏进顶栏后面
        if (visible) Box(Modifier.matchParentSize().padding(top = topPadding).clipToBounds(), Alignment.TopCenter) { RefreshKnob(state, color) }
    }
}

/** 下拉和顶栏的先后：顶栏先展开，剩下的才算下拉。在骨架里转过的事件记到 [gate] 上，骨架外层那份不再转第二次。 */
private class BarFirst(private val bar: NestedScrollConnection, private val gate: TopBarScrollGate?) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource) = bar.onPreScroll(available, source)

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        gate?.scrollForwarded = true
        return bar.onPostScroll(consumed, available, source)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        gate?.flingForwarded = true
        return bar.onPostFling(consumed, available)
    }
}

@Composable
private fun RefreshKnob(state: DropRefreshState, color: Color) {
    val scheme = DzhzTheme.colors
    val ink = color.takeOrElse { scheme.ink }
    val done = color.takeOrElse { scheme.accent }
    val words = LocalUiWords.current
    val said = if (state.closing) words.upToDate else words.refreshing
    // 松手后弧从画满的长度收成转着的那一段，不是一下子变短
    val spin by animateFloatAsState(if (state.busy) 1f else 0f, tween(280))
    // 拉够的那一下轻轻鼓起来
    val pop by animateFloatAsState(if (state.broken && !state.busy) 1f else 0f, spring(0.5f, 520f, 0.001f))
    Canvas(
        Modifier
            .graphicsLayer {
                val pull = state.pull.value
                val part = (pull / state.trigger).coerceIn(0f, 1f)
                val grown = 0.5f + 0.5f * smooth(part / 0.75f)
                // 位置始终跟手，只有形状记着刚才的快慢：被拽长、压扁，再弹回来
                val stretch = ((pull - state.trail.value) / 90.dp.toPx()).coerceIn(-0.12f, 0.2f)
                translationY = pull / 2f - size.height / 2f
                scaleX = grown * (1f - stretch * 0.55f + 0.06f * pop)
                scaleY = grown * (1f + stretch + 0.06f * pop)
                alpha = smooth(pull / 22.dp.toPx())
            }
            .size(40.dp)
            .floatingSurface(CircleShape)
            .then(if (state.busy) Modifier.semantics { contentDescription = said; liveRegion = LiveRegionMode.Polite } else Modifier),
    ) {
        val part = (state.pull.value / state.trigger).coerceIn(0f, 1f)
        val r = 8.4.dp.toPx()
        val line = arcLine(2.4.dp.toPx())
        val end = state.finish.value
        drawArcTrack(ink, r, line, 1f - end)
        val turning = arcBreath(state.turn)
        val sweep = if (state.closing) turning + (360f - turning) * smooth(end / 0.42f)
        else 338f * smooth((part - 0.22f) / 0.78f) * (1f - spin) + turning * spin
        drawArcPart(ink, r, state.turn, sweep, line, if (state.closing) 1f - smooth((end - 0.3f) / 0.3f) else 1f)
        drawTick(done, smooth((end - 0.36f) / 0.44f), 1.dp.toPx(), line)
    }
}

/** 松手以后最多等应用这么久开始刷新。 */
private const val START_LIMIT_MS = 600L

/** 顶栏接着显示时，圆钮最多停这么久。 */
internal const val HAND_OVER_MS = 600L

/** 外面那层下拉刷新：里面的回弹据此让路，见 [overScrollVertical]。 */
internal val LocalPull = staticCompositionLocalOf<DropRefreshState?> { null }

@Stable
internal class DropRefreshState : NestedScrollConnection {
    lateinit var scope: CoroutineScope
    lateinit var haptics: HapticFeedback
    var refresh: () -> Unit = {}
    var trigger = 1f
    var bar: NestedScrollConnection? = null

    /** 手指正按着。滚轮也会报成用户滚动，但没有松手，不能算下拉。 */
    var held = false
    val pull = Animatable(0f)

    /** 慢半拍跟着 [pull]：两者的差就是此刻被拽了多少。 */
    val trail = Animatable(0f)

    /** 收尾走到哪：弧合拢、对勾写完。 */
    val finish = Animatable(0f)
    var turn by mutableFloatStateOf(0f)
    var broken by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var closing by mutableStateOf(false)
        private set

    /** 松手请求过几次刷新。 */
    var asked by mutableIntStateOf(0)
        private set
    private var raw = 0f
    private var job: Job? = null

    /** 刷新途中把圆钮往上推：推到哪了；null 是没在推。 */
    private var tucking: Float? = null

    /** 这一轮已经先收起了。 */
    private var tucked = false

    /** 再往下拉归不归这里管。 */
    val takesPull: Boolean get() = held && !busy && !closing

    /** 手指走多少只跟一截，越拉越难。 */
    private fun resist(x: Float) = trigger * 2.1f * (1f - 1f / (x / (trigger * 2.1f) * 0.72f + 1f))

    private fun move(delta: Float): Float {
        // 弹回途中又拉：从此刻看得见的位置接着，反推手指走了多少
        if (raw == 0f && pull.value > 0f) {
            val full = trigger * 2.1f
            raw = full * (1f / (1f - (pull.value / full).coerceAtMost(0.95f)) - 1f) / 0.72f
        }
        val before = raw
        raw = (raw + delta).coerceAtLeast(0f)
        val at = resist(raw)
        job?.cancel()
        job = scope.launch { pull.snapTo(at) }
        scope.launch { trail.animateTo(at, spring(0.5f, 460f)) }
        // 够了和退回错开一点，停在边上不会来回跳
        if (!broken && at >= trigger) {
            broken = true
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        } else if (broken && at < trigger * 0.82f) broken = false
        return raw - before
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val ours = when {
            source != NestedScrollSource.UserInput || available.y >= 0f || closing -> 0f
            busy -> if (held) tuck(available.y) else 0f
            raw > 0f -> move(available.y)
            else -> 0f
        }
        return Offset(0f, ours) + (bar?.onPreScroll(available - Offset(0f, ours), source) ?: Offset.Zero)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val byBar = bar?.onPostScroll(consumed, available, source) ?: Offset.Zero
        val rest = available.y - byBar.y
        if (!takesPull || source != NestedScrollSource.UserInput || rest <= 0f) return byBar
        return byBar + Offset(0f, move(rest))
    }

    private fun tuck(delta: Float): Float {
        val from = tucking ?: pull.value
        if (from <= 0f) return 0f
        val to = (from + delta).coerceAtLeast(0f)
        tucking = to
        job?.cancel()
        job = scope.launch { pull.snapTo(to); trail.snapTo(to) }
        return to - from
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        tucking?.let { at ->
            tucking = null
            // 推过一半就收起，没过一半弹回去接着停着
            if (busy && !closing) {
                if (at < rest / 2f) tuckAway() else {
                    job?.cancel()
                    job = glide(rest, spring(1f, 380f))
                }
            }
            return Velocity.Zero
        }
        if (raw <= 0f || busy) return Velocity.Zero
        raw = 0f
        if (broken) start() else {
            job?.cancel()
            job = glide(0f, spring(1f, 380f))
        }
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = bar?.onPostFling(consumed, available) ?: Velocity.Zero

    /** 刷新时圆钮停在哪。 */
    private val rest get() = trigger * 0.82f

    /** 拉够松手、按了 F5 或顶栏的刷新按钮。 */
    fun start() {
        if (closing) return
        raw = 0f
        tucking = null
        busy = true
        tucked = false
        broken = true
        asked++
        refresh()
        job?.cancel()
        job = glide(rest, spring(0.72f, 340f))
    }

    /** 没拉完也先收起，数据在后台接着拉。 */
    fun tuckAway() {
        if (!busy || closing) return
        tucked = true
        tucking = null
        job?.cancel()
        job = glide(0f, spring(1f, 380f))
    }

    private fun glide(to: Float, spec: AnimationSpec<Float>) = scope.launch {
        launch { trail.animateTo(to, spring(0.5f, 300f)) }
        pull.animateTo(to, spec)
    }

    /** 没刷成：不写对勾，直接收回顶上。 */
    suspend fun giveUp() {
        if (!busy || closing) return
        busy = false
        broken = false
        job?.cancel()
        glide(0f, spring(1f, 380f)).join()
        turn = 0f
    }

    /**
     * 跟着数据走：好了就写完对勾，圆钮收回顶上，内容跟着上来；已经收起的不再出来报一次。
     * [show] 为假时，不是在这里发起的加载不露面。
     */
    suspend fun follow(refreshing: Boolean, show: Boolean) {
        if (refreshing) {
            if (busy && !closing || !busy && !show) return
            // 上一轮的对勾还没写完又开始了：接着转
            closing = false
            raw = 0f
            tucking = null
            finish.snapTo(0f)
            busy = true
            tucked = false
            broken = true
            job?.cancel()
            job = glide(rest, spring(1f, 340f))
        } else if (busy) {
            tucking = null
            // 已经收起（或正在收）就不再出来报一次
            val seen = pull.value > 0.5f && !tucked
            if (seen) {
                closing = true
                finish.animateTo(1f, tween(760, easing = LinearEasing))
            }
            job?.cancel()
            glide(0f, if (seen) tween(360, easing = FastOutSlowInEasing) else spring(1f, 380f)).join()
            busy = false
            broken = false
            closing = false
            turn = 0f
            finish.snapTo(0f)
        }
    }
}

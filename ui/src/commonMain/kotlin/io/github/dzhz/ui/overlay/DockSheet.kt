package io.github.dzhz.ui.overlay

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshots.Snapshot
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.lerp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.FloatShade
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import androidx.compose.ui.graphics.Path
import io.github.dzhz.ui.surface.drawSolid
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.glass.LocalContainerTopInset
import io.github.dzhz.ui.platform.BackHandler
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** 三档：悬浮的一条、铺满宽贴着屏幕底的大半屏、铺满。 */
enum class DockDetent { Bar, Half, Full }

/** 三档各多高（像素），从矮到高。键盘弹出、那一条长高时整组重算，档位不变。 */
internal class DockHeights(bar: Float, window: Float, room: Float) {
    private val stops: FloatArray

    init {
        // 键盘弹出后可能连那一条都放不下：不超出屏幕，被裁掉的是上面一截
        val full = room.coerceAtLeast(1f)
        val low = bar.coerceAtMost(full)
        // 上面留出的一截够放下页面的大标题，看得出是从哪一页叫出来的
        stops = floatArrayOf(low, (window * 0.8f).coerceIn(low, full), full)
    }

    /** 第 [level] 档的高度，两档之间按比例。 */
    fun at(level: Float): Float {
        val l = level.coerceIn(0f, 2f)
        val i = l.toInt().coerceAtMost(1)
        return lerp(stops[i], stops[i + 1], l - i)
    }

    fun levelAt(height: Float): Float {
        for (i in 0..1) {
            if (height > stops[i + 1]) continue
            val span = stops[i + 1] - stops[i]
            return if (span < 1f) i.toFloat() else i + ((height - stops[i]) / span).coerceIn(0f, 1f)
        }
        return 2f
    }

    /** 松手后停在哪一档：按速度再走一小段，取最近的，不低于 [floor]。[velocity] 向下为正。 */
    fun settle(level: Float, velocity: Float, floor: DockDetent): DockDetent {
        val aim = at(level) - velocity * 0.2f
        return DockDetent.entries.filter { it >= floor }.minBy { abs(at(it.ordinal.toFloat()) - aim) }
    }
}

/** draggable 取消和慢速松手都可能回调零速度。同步记录终止事件，避免异步收集赶不上 onDragStopped。 */
private class DockDragSource(
    private val source: MutableInteractionSource = MutableInteractionSource(),
) : MutableInteractionSource by source {
    var cancelled = false
        private set

    override suspend fun emit(interaction: Interaction) {
        if (interaction is DragInteraction) cancelled = interaction is DragInteraction.Cancel
        source.emit(interaction)
    }

    override fun tryEmit(interaction: Interaction): Boolean {
        if (interaction is DragInteraction) cancelled = interaction is DragInteraction.Cancel
        return source.tryEmit(interaction)
    }
}

/** 只接列表滑到边界后的余量。反向先还掉面板借走的距离，剩下的仍交给列表。 */
private class DockScroll(
    val state: DockSheetState,
    val move: (Float) -> Unit,
    val settle: (Float) -> Unit,
    val restore: () -> Unit,
) : NestedScrollConnection {
    var held = false
    // 起点按档位和下拉距离保存。键盘或窗口改变可用高度后，旧的像素高度可能已不可达。
    private var startLevel: Float? = null
    private var startPull = 0f
    // 反向还清位移后仍可能需要接回被 snapTo 中断的弹簧。
    var active = false
        private set
    private val height get() = state.heights.at(state.level.value) - state.pull.value

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val initial = startLevel ?: return Offset.Zero
        if (!held || source != NestedScrollSource.UserInput) return Offset.Zero
        val back = height - (state.heights.at(initial) - startPull)
        if (back == 0f) {
            startLevel = null
            return Offset.Zero
        }
        if (back * available.y <= 0f) return Offset.Zero
        val delta = available.y.coerceIn(minOf(0f, back), maxOf(0f, back))
        move(delta)
        if (delta == back) startLevel = null
        return Offset(0f, delta)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (!held || !state.landed || source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        val before = height
        val delta = available.y.coerceAtLeast(before - state.heights.at(2f))
        if (delta == 0f) return Offset.Zero
        if (startLevel == null) {
            startLevel = state.level.value
            startPull = state.pull.value
        }
        active = true
        move(delta)
        return Offset(0f, delta)
    }

    fun release(velocity: Float?) {
        if (!active) return
        active = false
        val returned = startLevel == null
        startLevel = null
        if (velocity == null || returned) restore() else settle(velocity)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (startLevel == null) {
            release(null)
            return Velocity.Zero
        }
        // 已铺满，向上的惯性留给内容。横向速度始终不归面板。
        val velocity = if (height >= state.heights.at(2f) && available.y < 0f) 0f else available.y
        release(velocity)
        return Velocity(0f, velocity)
    }
}

/** 面板开着多少、在哪一档。 */
@Stable
class DockSheetState {
    /** 从底栏长成面板走了几成：0 还是底栏，1 完全是面板。绘制和布局时读。 */
    val open = Animatable(0f)

    /** 飞进面板的那个图标：在底栏里的位置、在面板里的位置，窗口像素。 */
    internal var markFrom by mutableStateOf<Rect?>(null)
    internal var markTo by mutableStateOf<Rect?>(null)

    /** 底栏现在归面板画，真的藏着。面板完全回到底栏的位置才还回去，任何时候都只有一份在画。 */
    val holdsDock: Boolean get() = open.value != 0f || open.isRunning

    /** 等到完全收回底栏。 */
    suspend fun awaitClosed() { snapshotFlow { holdsDock }.first { !it } }

    /** 完全长好了，图标交给面板里真的那一个。 */
    internal val landed: Boolean get() = open.value > 0.99f && !open.isRunning

    /** 在哪一档，两档之间是小数，见 [DockDetent]。 */
    val level = Animatable(0f)

    /** 正往哪一档去。 */
    var target by mutableStateOf(DockDetent.Bar)
        internal set

    /** 往下沉了多少（像素），见 [sink]。 */
    val dip = Animatable(0f)

    /** 往下拽过头的那一截（像素），松手时够远就收起。 */
    internal val pull = Animatable(0f)

    /** 面板上沿，窗口像素。站在上面的东西跟着它走。 */
    var top by mutableFloatStateOf(0f)
        internal set

    /** 面板此刻的外框。布局时写、绘制时读。 */
    internal var now by mutableStateOf(Rect.Zero)

    /** 长成以后在哪儿、长出来之前在哪儿，窗口像素。布局时算。 */
    var settled = Rect.Zero
        internal set
    var origin = Rect.Zero
        internal set
    internal var heights = DockHeights(0f, 0f, 0f)

    /** 是不是还只是一条。 */
    val isBar: Boolean get() = level.value < 0.04f

    /** 往下沉一下再回来，不来回弹。[force] 是 1 时约沉 5dp，[unit] 是 1dp 多少像素。 */
    suspend fun sink(unit: Float, force: Float = 1f) {
        dip.animateTo(0f, spring(dampingRatio = 1f, stiffness = 480f), initialVelocity = 330f * unit * force)
    }

    suspend fun moveTo(detent: DockDetent, velocity: Float = 0f) {
        target = detent
        level.animateTo(detent.ordinal.toFloat(), spring(dampingRatio = 1f, stiffness = 380f), velocity)
    }

    /** 收完以后复位，下次打开又是一条。 */
    internal suspend fun reset() {
        dip.snapTo(0f)
        pull.snapTo(0f)
        target = DockDetent.Bar
        level.snapTo(0f)
    }
}

/**
 * 从底栏长出来的面板：底栏自己长大成悬浮的一条，再长成贴着屏幕底的大半屏，往上拉铺满。打开时页面压暗；点外面、按返回、往下拽都收回底栏里。键盘弹出时整张让开。
 *
 * 从头到尾是同一块：打开那一帧真底栏藏起来，面板照它交出的外观画着长大，途中渐渐换成实底；收回时原路走回去。四条边走同一条不过冲的曲线。
 *
 * @param dock 底栏的锚点：`GlassBottomTabs`、`GlassSideBar` 传进 `anchor` 就行，自己画的条挂 [elementAnchor]、[elementAnchorSurface] 再 [PublishSolid]。没有底栏时给 null，从屏幕底的 [spot] 长出来
 * @param spot 没有底栏时从多大一块长出来，算在面板的哪一头
 * @param barHeight 那一条有多高（像素），里面的输入框长高时跟着变
 * @param floor 这次最矮能收到哪一档；[pinned] 时至少是大半屏
 * @param beforeOpen 长出来之前先演的一段，演完才长；例如一个角色先跳到底栏上。中途收起会被打断
 * @param onOpen 开始长的那一刻，要弹键盘就在这里：早了键盘会把落脚的地方盖住
 * @param onClosed 收完了，已经复位
 * @param mark 底栏里的一个图标，飞到面板里（交出的外观里别再画它）；两头分别挂 [dockMarkFrom]、[dockMarkTo]
 * @param above 画在面板外面、跟着它上沿走的东西，位置读 [DockSheetState.top]、[DockSheetState.settled]
 * @param content 参数是现在是不是还只是一条
 */
@Composable
fun DockSheet(
    state: DockSheetState,
    visible: Boolean,
    onDismiss: () -> Unit,
    dock: ElementAnchor?,
    barHeight: () -> Float,
    modifier: Modifier = Modifier,
    floor: DockDetent = DockDetent.Bar,
    pinned: Boolean = false,
    spot: DpSize = DpSize(72.dp, 52.dp),
    spotAtStart: Boolean = false,
    beforeOpen: (suspend () -> Unit)? = null,
    onOpen: () -> Unit = {},
    beforeClose: (suspend () -> Unit)? = null,
    onClosed: () -> Unit = {},
    mark: (@Composable () -> Unit)? = null,
    above: @Composable BoxScope.() -> Unit = {},
    content: @Composable (bar: Boolean) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val words = LocalUiWords.current
    val dismiss by rememberUpdatedState(onDismiss)
    val lead by rememberUpdatedState(beforeOpen)
    val opened by rememberUpdatedState(onOpen)
    val leave by rememberUpdatedState(beforeClose)
    val closed by rememberUpdatedState(onClosed)
    var present by remember { mutableStateOf(false) }
    SideEffect { if (visible) present = true }
    if (visible) BackHandler(onBack = { dismiss() })
    val density = LocalDensity.current
    val dp = with(density) { 1.dp.toPx() }
    LaunchedEffect(visible) {
        if (visible) {
            state.pull.snapTo(0f)
            if (state.open.value > 0f) {
                // 收到一半又点开：接着长回去，前面那段不重演
                opened()
                state.open.animateTo(1f, Growing)
                return@LaunchedEffect
            }
            lead?.invoke()
            opened()
            if (lead != null) launch { state.sink(dp) }
            state.open.animateTo(1f, Growing)
        } else {
            keyboard?.hide()
            launch { leave?.invoke() }
            state.open.animateTo(0f, Growing)
            state.reset()
            present = false
            closed()
        }
    }
    if (!visible && !present) return
    LaunchedEffect(floor) { if (state.target < floor) state.moveTo(floor) }
    val bar by remember(state) { derivedStateOf { state.isBar } }
    val surface = dock?.appearance as? ElementSurface
    dock?.CoverWhile { state.holdsDock }
    val origin = rememberOverlayHost()?.originInWindow ?: Offset.Zero
    val leaving by remember(state) { derivedStateOf { state.open.value < 0.5f } }
    var root by remember { mutableStateOf(Offset.Zero) }

    val ime = WindowInsets.ime
    val nav = WindowInsets.navigationBars
    val status = WindowInsets.statusBars
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val gap = 8f * dp
    val side = 12f * dp
    val maxWide = 640f * dp
    val minBar = 52f * dp

    /** 面板此刻的位置，[width]、[height] 是窗口大小。 */
    fun card(width: Float, height: Float): Rect {
        // 0 是悬浮的一条，1 是贴底的大半屏：四周的空隙随它收掉，底色一直铺到导航条底下
        val k = state.level.value.coerceIn(0f, 1f)
        val keys = ime.getBottom(density).toFloat()
        val pill = nav.getBottom(density).toFloat()
        val floating = height - maxOf(keys, pill) - gap
        val bottom = lerp(floating, height - keys, k)
        val top = status.getTop(density) + gap
        state.heights = DockHeights(maxOf(barHeight(), minBar).coerceAtMost((floating - top).coerceAtLeast(1f)), height, height - keys - top)
        val h = state.heights.at(state.level.value)
        val w = lerp(minOf(width - 2 * side, maxWide), width, k)
        val end = Rect((width - w) / 2, bottom - h, (width + w) / 2, bottom)
        state.settled = end
        val p = state.open.value
        val wide = spot.width.value * dp
        val from = (dock?.surfaceBoundsInWindow ?: dock?.boundsInWindow)?.translate(-origin) ?: Rect(if (spotAtStart) end.left else end.right - wide, end.bottom - spot.height.value * dp, if (spotAtStart) end.left + wide else end.right, end.bottom)
        state.origin = from
        // 拽下来的那一截跟着收起一起消掉，不然收完那一帧会差出一截
        val pull = state.pull.value * p.coerceIn(0f, 1f) + state.dip.value
        // 键盘比面板长得快时把面板顶上去，不钻到键盘后面。只认键盘：底栏本来就可能比悬浮的那一条低
        val base = minOf(lerp(from.bottom, end.bottom, p), height - keys - gap * (1f - k))
        val head = minOf(lerp(from.top, end.top, p), base - minOf(from.height, end.height) * 0.75f)
        return Rect(lerp(from.left, end.left, p), head, lerp(from.right, end.right, p), base).translate(0f, pull)
    }

    Box(modifier.fillMaxSize()) {
        val dim = DzhzTheme.colors.scrim
        Box(
            Modifier.fillMaxSize().drawBehind { drawRect(dim, alpha = state.open.value.coerceIn(0f, 1f)) }
                // 碰外面任何地方都收起，手指滑了一点也算
                .pointerInput(visible) {
                    if (!visible) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        dismiss()
                    }
                }.semantics { contentDescription = words.close; onClick { dismiss(); true } },
        )
        val dark = LocalIsDarkTheme.current
        val paper = animateColorAsState(if (bar) LayerColors.card else LayerColors.sheet)
        // 成了大半屏就不再退回那一条：往下拽就是收起
        val lowest by rememberUpdatedState(if (pinned || state.target > DockDetent.Bar) maxOf(floor, DockDetent.Half) else floor)
        val drag = rememberDraggableState { delta ->
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                val heights = state.heights
                val least = heights.at(lowest.ordinal.toFloat())
                // 到底了还往下拽：整张跟着手往下走；往回推先把这一截还掉
                val want = heights.at(state.level.value) - state.pull.value - delta
                if (want < least) {
                    state.level.snapTo(lowest.ordinal.toFloat())
                    state.pull.snapTo(least - want)
                } else {
                    state.pull.snapTo(0f)
                    state.level.snapTo(heights.levelAt(want))
                }
            }
        }
        val settle: suspend CoroutineScope.(DockDetent) -> Unit = { to ->
            launch { state.pull.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)) }
            state.moveTo(to)
        }
        val released: suspend CoroutineScope.(Float) -> Unit = { velocity ->
            val far = (if (lowest == DockDetent.Bar) 24f else 96f) * dp
            if (state.pull.value > far || state.pull.value > 0f && velocity > 900f) dismiss()
            else {
                val to = state.heights.settle(state.level.value, velocity, lowest)
                if (to > DockDetent.Bar) keyboard?.hide()
                settle(to)
            }
        }

        /** 有几成是面板的样子。0 时画的就是底栏自己，换手那一帧看不出换过。没有底栏可变时早点淡掉，不在角落里留一小块。 */
        fun own(): Float = if (dock == null) (state.open.value / 0.4f).coerceIn(0f, 1f) else (state.open.value / 0.5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

        /** 上面两个角的圆角。 */
        fun round(): Float = lerp(state.origin.height / 2f, lerp(28.dp, Corners.Sheet, state.level.value.coerceIn(0f, 1f)).value * dp, own())

        /** 贴底以后下面两个角是直的。 */
        fun outline(size: Size): Path {
            val k = state.level.value.coerceIn(0f, 1f)
            val t = own()
            return Path().apply { addContinuousRoundRect(Rect(Offset.Zero, size), round(), lerp(state.origin.height / 2f, 28f * dp * (1f - k), t)) }
        }
        val dockSize = remember(visible, surface) { Snapshot.withoutReadObservation { dock?.surfaceBoundsInWindow?.size } }
        if (surface != null && dockSize != null) surface.Surface(dockSize) {
            // 底栏自己那块玻璃跟着外框长大，上面的实底盖满以后就不画了
            val p = state.open.value
            if (!state.holdsDock || own() >= 1f) null else SurfaceFrame(state.now.translate(surface.transform().translation * (1f - p).coerceIn(0f, 1f)), 1f, round())
        }
        val releaseNested by rememberUpdatedState(released)
        val scroll = remember(state, drag) {
            DockScroll(
                state, { drag.dispatchRawDelta(it) },
                settle = { speed -> scope.launch { releaseNested(speed) } },
                restore = { scope.launch { settle(state.target) } },
            )
        }
        val body = remember(state) { DockDragSource() }
        val edge = remember(state) { DockDragSource() }
        fun Modifier.sheetDrag(source: DockDragSource) =
            draggable(drag, Orientation.Vertical, interactionSource = source, onDragStopped = { velocity ->
                if (source.cancelled) settle(state.target) else released(velocity)
            })
        val gripped by edge.collectIsPressedAsState()
        val pulled by edge.collectIsDraggedAsState()
        val grip = animateFloatAsState(if (gripped || pulled) 1f else 0f, spring(0.6f, 460f))
        Box(
            Modifier.layout { measurable, constraints ->
                val r = card(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                val placed = measurable.measure(Constraints.fixed(r.width.roundToInt().coerceAtLeast(0), r.height.roundToInt().coerceAtLeast(0)))
                layout(constraints.maxWidth, constraints.maxHeight) { state.top = r.top; state.now = r; placed.place(r.left.roundToInt(), r.top.roundToInt()) }
            }
                // 不走离屏合成，那样投影会被切成方角
                .graphicsLayer { alpha = own(); compositingStrategy = CompositingStrategy.ModulateAlpha }
                .graphicsLayer {
                    val round = outline(size)
                    this.shape = GenericShape { _, _ -> addPath(round) }
                    clip = true
                    shadowElevation = if (dark) 0f else 14.dp.toPx() * own()
                    // 影子跟实底一起淡：外层的透明度管不到它，不淡会在玻璃里留一层灰
                    val shade = FloatShade.copy(alpha = FloatShade.alpha * own())
                    ambientShadowColor = shade
                    spotShadowColor = shade
                }.drawBehind {
                    // 贴着屏幕的三边往外多画一点，边上的光和暗只留在顶上
                    val out = 4f * dp * state.level.value.coerceIn(0f, 1f)
                    val wide = Rect(-out, 0f, size.width + out, size.height + out)
                    val body = if (out > 0f) outline(wide.size).apply { translate(Offset(-out, 0f)) } else outline(size)
                    drawSolid(body, wide, paper.value, false, dark)
                }
                // 往上拖才展开，读屏软件拖不了，给它一个动作
                .semantics { if (bar) customActions = listOf(CustomAccessibilityAction(words.expandSheet) { scope.launch { state.moveTo(DockDetent.Half) }; true }) }
                // 面板上没被里面吃掉的点按别漏到后面的遮罩上
                .pointerInput(Unit) { detectTapGestures { } }
                .sheetDrag(body),
        ) {
            Box(
                // 内容一直按长成后的大小排版，长的过程只是露出更多，不逐帧重排
                Modifier.layout { measurable, constraints ->
                    val r = state.settled
                    // 贴底后外框可能不变，内容自己观察导航栏和键盘。悬浮时外框已让开底边。
                    val bottom = (nav.getBottom(this) - ime.getBottom(this)).coerceAtLeast(0) * state.level.value.coerceIn(0f, 1f)
                    val placed = measurable.measure(Constraints.fixed(
                        r.width.roundToInt().coerceAtLeast(0),
                        (r.height - bottom).roundToInt().coerceAtLeast(0),
                    ))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placed.place((constraints.maxWidth - placed.width) / 2, constraints.maxHeight - bottom.roundToInt() - placed.height)
                    }
                }
                    // 以内容框在窗口中的实际位置重算，只让开侵入框内的部分，悬浮边距和宿主留白都不再扣一次。
                    .recalculateWindowInsets()
                    .windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal))
                    .graphicsLayer {
                        // 底栏的字走完了才来，两行字不叠在一起
                        val t = ((state.open.value - 0.42f) / 0.45f).coerceIn(0f, 1f)
                        alpha = t
                        scaleX = 0.94f + 0.06f * t
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    // 系统栏和键盘由面板整张让开了，里面不再让一次
                    .consumeWindowInsets(bars.union(ime))
                    .pointerInput(scroll) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            scroll.held = true
                            var lifted = false
                            try {
                                while (true) {
                                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                                    if (changes.any { it.isConsumed }) break
                                    if (changes.none { it.pressed }) {
                                        lifted = true
                                        break
                                    }
                                }
                            } finally {
                                scroll.held = false
                                // 取消不能按零速度松手结算，否则过了关闭线仍会收起。
                                if (!lifted) scroll.release(null)
                                else if (scroll.active) scope.launch {
                                    withFrameNanos { }
                                    if (!scroll.held) scroll.release(0f)
                                }
                            }
                        }
                    }
                    .nestedScroll(scroll),
            ) { CompositionLocalProvider(LocalContainerTopInset provides if (bar) 0.dp else CONTENT_TOP) { content(bar) } }
            if (!bar) Box(
                // 横条：整条顶边都能抓，往下拖收起、往上拖铺满，点一下在大半屏和铺满之间换
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(HANDLE)
                    .graphicsLayer { alpha = minOf((state.level.value / 0.4f).coerceIn(0f, 1f), ((state.open.value - 0.3f) / 0.6f).coerceIn(0f, 1f)) }
                    .sheetDrag(edge)
                    .clickable(edge, null, onClickLabel = words.expandSheet) { keyboard?.hide(); scope.launch { state.moveTo(if (state.target == DockDetent.Full) DockDetent.Half else DockDetent.Full) } },
                Alignment.Center,
            ) { val ink = DzhzTheme.colors.muted
                Spacer(Modifier.size(40.dp, 5.dp).graphicsLayer { scaleX = 1f + 0.3f * grip.value; scaleY = 1f + 0.2f * grip.value }.drawBehind { drawRoundRect(ink, cornerRadius = CornerRadius(size.height / 2f), alpha = 0.35f + 0.3f * grip.value) }) }
        }
        if (surface != null && leaving) Box(
            // 底栏里的图标和字：待在外框正中，边走边淡
            Modifier.layout { measurable, constraints ->
                val from = state.origin
                val placed = measurable.measure(Constraints.fixed(from.width.roundToInt().coerceAtLeast(0), from.height.roundToInt().coerceAtLeast(0)))
                layout(constraints.maxWidth, constraints.maxHeight) { placed.place((state.now.center.x - from.width / 2f).roundToInt(), (state.now.center.y - from.height / 2f).roundToInt()) }
            }.graphicsLayer { alpha = if (state.holdsDock) (1f - state.open.value / 0.32f).coerceIn(0f, 1f) else 0f }.clearAndSetSemantics { },
            Alignment.Center,
        ) { surface.content() }
        if (mark != null) Box(
            Modifier.onPlaced { root = it.positionInWindow() }.graphicsLayer {
                val a = state.markFrom
                val b = state.markTo
                if (a == null || b == null || state.landed || size.width <= 0f) { alpha = 0f; return@graphicsLayer }
                // 横着和竖着各跟一条边，走出来是一道弧
                val t = state.open.value
                val s = lerp(a.width, b.width, t) / size.width
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = lerp(a.left, b.left, t) - root.x
                translationY = lerp(a.top, b.top, 1f - (1f - t) * (1f - t)) - root.y
                alpha = if (state.holdsDock) 1f else 0f
            }.clearAndSetSemantics { },
        ) { mark() }
        above()
    }
}

/** 挂在底栏的图标上：打开时它从这里飞进面板。 */
fun Modifier.dockMarkFrom(state: DockSheetState): Modifier = onGloballyPositioned { state.markFrom = Rect(it.positionInWindow(), it.size.toSize()) }

/** 挂在面板里同一个图标上：飞的时候藏着，到了才显出来。 */
fun Modifier.dockMarkTo(state: DockSheetState): Modifier = onGloballyPositioned { state.markTo = Rect(it.positionInWindow(), it.size.toSize()) }.graphicsLayer { alpha = if (state.landed) 1f else 0f }

private const val NEAR = 0.0004f

/** 长大、收回同一条曲线：稳稳到位，不过冲。 */
private val Growing = spring(dampingRatio = 1f, stiffness = 260f, visibilityThreshold = NEAR)

private val HANDLE = 24.dp

/** 内容从这里开始：比横条那一截再低一点，顶栏的按钮不贴着横条，往下拖时也不会碰到。 */
private val CONTENT_TOP = 32.dp

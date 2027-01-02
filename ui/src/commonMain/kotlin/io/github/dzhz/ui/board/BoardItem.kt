package io.github.dzhz.ui.board

import io.github.dzhz.ui.glass.base.LocalPreparationBudget
import io.github.dzhz.ui.glass.base.PreparationBudget
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.surface.LayerColors
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.input.onSecondaryClick
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.SystemMotion
import io.github.dzhz.ui.motion.windowMotionScale
import io.github.dzhz.ui.motion.rememberRevealProgress
import io.github.dzhz.ui.motion.smooth
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.LocalWarmupCardRegistry
import io.github.dzhz.ui.nav.ZoomOrigin
import io.github.dzhz.ui.nav.ZoomPress
import io.github.dzhz.ui.nav.rememberZoomOrigin
import io.github.dzhz.ui.nav.zoomOrigin
import io.github.dzhz.ui.page.LocalEnterAnimations
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.platform.BitmapLruCache
import io.github.dzhz.ui.surface.fingertipGlow
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import io.github.dzhz.ui.motion.springOver

/**
 * 卡片按下下沉的深度（只在绘制阶段读）。页面盖上时直接复原、只重画一帧：起点按原尺寸记，
 * 缩回来落在原尺寸上，不会落定后再弹一下。按压与可见性只在这里读，变化时不重组整张卡。
 */
@Composable
internal fun TilePressDepth(
    press: MutableInteractionSource,
    editing: Boolean,
    depth: Animatable<Float, AnimationVector1D>,
) {
    val pressed by press.collectIsPressedAsState()
    val pageVisible = LocalPageVisible.current
    LaunchedEffect(pressed, editing, pageVisible) {
        // 还没按过的卡片没有按压要复原。按下、松开、编辑态变化都会重新进这里。
        val down = pressed && !editing
        if (!down && depth.settledAt(0f)) return@LaunchedEffect
        // 只有动画需要被下一次可见性变化打断。直接收集，松开时不用另拆一条通道。
        var motion: Job? = null
        snapshotFlow { pageVisible.value }.collect { visible ->
            motion?.cancelAndJoin()
            if (visible) {
                // 进编辑态（长按拿起）不晃，免得和拿起动效叠在一起
                val spec = when {
                    down -> TilePressIn
                    editing -> BoardTileMotion
                    else -> TileJellyOut
                }
                motion = launch(start = CoroutineStart.UNDISPATCHED) {
                    depth.animateIfNeeded(if (down) 1f else 0f, spec)
                }
            } else {
                motion = null
                depth.snapTo(0f)
            }
        }
    }
}

/**
 * 卡片的点击层：整块点开，并登记「从这一块出发」给转场；鼠标右键进编辑态。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalBoardPressPreview::class)
@Composable
private fun Modifier.tileOpen(
    face: CardFace,
    origin: ZoomOrigin,
    press: MutableInteractionSource,
    /** 此刻按下去的进度（0–1）：打开的转场从这个样子接手。 */
    pressDepth: () -> Float,
    /** 编辑态为 false：不接点击与长按（手势归手势层），但修饰链常驻，进出编辑态不拆建。 */
    enabled: Boolean,
    onOpen: () -> Unit,
    onStartEdit: () -> Unit,
): Modifier {
    val openWhilePressed = rememberOpenWhilePressed(press)
    // 编辑态不挂点击：哪怕 enabled = false，点击节点仍在命中链上，编辑态拖拽层的长按拾起会被它搅掉
    if (!enabled) return this.zoomOrigin(origin)
    val preview = LocalBoardPressPreview.current?.takeIf { it.accepts(face.key) }
    val budget = if (preview != null) LocalPreparationBudget.current else null
    return this
        .zoomOrigin(origin)
        .instantPress(press, preview, if (preview != null) face.key else null, budget)
        .combinedClickable(
            interactionSource = press,
            indication = null,
            onClick = {
                // 上一张卡还在飞：不接第二次点击。返回的页面看不见以后可以接，见 ExpandOrigins.busy
                if (!ExpandOrigins.busy) openWhilePressed {
                    // 回弹途中再点，深度可能还在 0 以下
                    val depth = pressDepth().coerceAtLeast(0f)
                    val pressed = ZoomPress(
                        shrinkX = TILE_PRESS_SHRINK * depth * (1f - TILE_JELLY_SQUASH),
                        shrinkY = TILE_PRESS_SHRINK * depth * (1f + TILE_JELLY_SQUASH),
                    )
                    origin.open(face.key, pressed) { face.onOpenFrom?.invoke(origin) ?: onOpen() }
                }
            },
            // 长按归手势层（拿起来挪）；这里占着，松手才不会又算一次点击
            onLongClick = {},
        )
        .onSecondaryClick { onStartEdit() }
}

/**
 * 手指一碰就算按下：滚动容器里系统要等约 100ms 才发按压，快速点一下根本看不到反馈。
 * 只旁听不消费，滚动开始（事件被消费）就松开。
 */
@OptIn(ExperimentalBoardPressPreview::class)
internal fun Modifier.instantPress(source: MutableInteractionSource): Modifier = instantPress(source, null, null, null)

@OptIn(ExperimentalBoardPressPreview::class)
internal fun Modifier.instantPress(
    source: MutableInteractionSource,
    preview: BoardPressPreview?,
    key: String?,
    budget: PreparationBudget? = null,
): Modifier = this then InstantPressElement(source, preview, key, budget)

@OptIn(ExperimentalBoardPressPreview::class)
private data class InstantPressElement(
    val source: MutableInteractionSource,
    val preview: BoardPressPreview?,
    val key: String?,
    val budget: PreparationBudget?,
) : ModifierNodeElement<InstantPressNode>() {
    override fun create() = InstantPressNode(source, preview, key, budget)

    override fun update(node: InstantPressNode) {
        if (node.source !== source || node.preview !== preview || node.key != key || node.budget !== budget) {
            node.end(released = false)
            node.source = source
            node.preview = preview
            node.key = key
            node.budget = budget
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "instantPress"
        properties["key"] = key
    }
}

@OptIn(ExperimentalBoardPressPreview::class)
private class InstantPressNode(
    var source: MutableInteractionSource,
    var preview: BoardPressPreview?,
    var key: String?,
    var budget: PreparationBudget?,
) : Modifier.Node(), PointerInputModifierNode {
    private var activeId: PointerId? = null
    private var press: PressInteraction.Press? = null
    private var permit: PreparationBudget.Ticket? = null
    private var finish: ((Boolean) -> Unit)? = null
    private var frameClockJob: Job? = null

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Final) return
        val changes = pointerEvent.changes
        val currentId = activeId
        if (currentId == null) {
            // 仅在没有其他已按下的手指时接管单指按压。
            if (changes.any { it.pressed && it.previousPressed }) return
            val down = changes.firstOrNull { it.pressed && !it.previousPressed } ?: return
            activeId = down.id
            val interaction = PressInteraction.Press(down.position)
            press = interaction
            source.tryEmit(interaction)
            val targetKey = key
            val targetPreview = preview
            if (targetKey != null && targetPreview != null) {
                val ticket = budget?.request(PreparationBudget.Part.Press)
                permit = ticket
                if (budget == null || ticket != null) {
                    finish = targetPreview.start(targetKey)
                }
            }
            if (ExpandOrigins.seedFirstFrameEnabled && isAttached) {
                frameClockJob?.cancel()
                frameClockJob = coroutineScope.launch {
                    while (activeId != null) {
                        ExpandOrigins.noteFrameNanos(withFrameNanos { it })
                    }
                }
            }
            return
        }
        if (finish != null && changes.any { it.id != currentId && it.pressed }) {
            val cancel = finish
            finish = null
            val ticket = permit
            permit = null
            ticket?.release()
            cancel?.invoke(false)
        }
        val change = changes.firstOrNull { it.id == currentId } ?: run {
            end(released = false)
            return
        }
        // 点击层自己也会消费按下。只有实际位移被接走，才撤销按压。
        if ((change.isConsumed && change.positionChangedIgnoreConsumed()) ||
            change.isOutOfBounds(bounds, Size.Zero)
        ) {
            end(released = false)
            return
        }
        if (!change.pressed) {
            // 节点卸载走 onDetach/onCancelPointerInput，不会误判为正常抬手。
            end(released = true)
        }
    }

    override fun onCancelPointerInput() = end(released = false)

    override fun onDetach() {
        frameClockJob?.cancel()
        frameClockJob = null
        end(released = false)
    }

    fun end(released: Boolean) {
        frameClockJob?.cancel()
        frameClockJob = null
        if (activeId == null) return
        activeId = null
        val interaction = press
        press = null
        val callback = finish
        finish = null
        val ticket = permit
        permit = null
        if (interaction != null) {
            source.tryEmit(if (released) PressInteraction.Release(interaction) else PressInteraction.Cancel(interaction))
        }
        try {
            callback?.invoke(released && ticket?.valid() != false)
        } finally {
            ticket?.release()
        }
    }
}

/**
 * 立刻打开，按下的样子与转场同时演；页面盖上之后才松开，返回时卡片还在按下的状态。
 * 连点只开一次。
 */
@Composable
internal fun rememberOpenWhilePressed(source: MutableInteractionSource): (() -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    var opening by remember { mutableStateOf(false) }
    return { open ->
        if (!opening) {
            opening = true
            val hold = PressInteraction.Press(Offset.Zero)
            source.tryEmit(hold)
            open()
            scope.launch {
                delay(300)
                source.emit(PressInteraction.Release(hold))
                opening = false
            }
        }
    }
}

/**
 * 落点占位框：被拖块在**实时布局**里的位置与尺寸，弹簧跟位。
 * 「松手会落在哪」在拖动全程都看得见；松手时幽灵块飞过来与它重合，预览固化成数据。
 *
 * [settling] 为真（松手结算中）时它**渐隐**：幽灵块正飞过来长成原大，落点会在这段时间里被
 * 盖住，所以淡出不会被看见；而等 `finish()` 那一刻才硬消失的话，边框会「啪」一下没掉。
 */
@Composable
internal fun DropSlot(
    tile: BoardTile,
    colUnit: Float,
    rowUnit: Float,
    gapPx: Float,
    settling: Boolean,
    /** 占位框跟着卡片圆角走，松手前看到的「空位」才和真身一个形状。 */
    cardCorner: Dp = 22.dp,
) {
    // 四个弹簧只在布局、绘制阶段读：弹的每一帧只重排这一块，不让占位框所在的整块重组
    val x = animateFloatAsState(targetValue = tile.x, animationSpec = ReorderMotion, label = "dropX")
    val y = animateFloatAsState(targetValue = tile.y, animationSpec = ReorderMotion, label = "dropY")
    val w = animateFloatAsState(targetValue = tile.w, animationSpec = ReorderMotion, label = "dropW")
    val h = animateFloatAsState(targetValue = tile.h, animationSpec = ReorderMotion, label = "dropH")
    // 拿起时淡入、松手时淡出；五次减速前快后慢，幽灵飞到之前它已经淡得差不多了
    val fade = remember { Animatable(0f) }
    LaunchedEffect(settling) { fade.animateTo(if (settling) 0f else 1f, DropSlotFade) }
    val fill = DzhzTheme.colors.accent.copy(alpha = 0.13f)
    Box(
        Modifier
            // 占位框必须压在同组其它块**之上**：它是"松手会落到这"的唯一提示，
            // 被邻居盖住就等于没有。层级只有 2，仍然在顶层幽灵块（20）之下。
            .zIndex(2f)
            .layout { measurable, _ ->
                val frame = cellFrame(x.value, y.value, w.value, h.value, colUnit, rowUnit, gapPx)
                val width = frame.widthPx.roundToInt().coerceAtLeast(0)
                val height = frame.heightPx.roundToInt().coerceAtLeast(0)
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(frame.leftTop) }
            }
            .graphicsLayer { alpha = fade.value }
            // 只铺一层很淡的主题色、不描边：是「这里空着」的提示，不是又一张卡。
            // 圆角跟卡片同一条设置；上限是**短边的一半**，所以滑到顶时占位框也是圆饼
            .drawBehind {
                val r = minOf(cardCorner.toPx(), minOf(size.width, size.height) / 2)
                drawRoundRect(fill, cornerRadius = CornerRadius(r))
            },
    )
}

/**
 * 「格 → 像素」的唯一换算入口：块的左上角与尺寸都从这里出。
 *
 * 占位框和真身都用它，两者永远同一个矩形。
 *
 * 注意：块贴在格的左上角、宽高各少一个 gap，所以视觉上缝隙集中在右/下侧——有意如此。
 */
private class CellFrame(val leftTop: IntOffset, val widthPx: Float, val heightPx: Float)

private fun cellFrame(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    colUnit: Float,
    rowUnit: Float,
    gapPx: Float,
): CellFrame = CellFrame(
    leftTop = IntOffset((x * colUnit).roundToInt(), (y * rowUnit).roundToInt()),
    widthPx = (w * colUnit - gapPx).coerceAtLeast(1f),
    heightPx = (h * rowUnit - gapPx).coerceAtLeast(1f),
)

/**
 * 一块组件。位置由格矩形算出，**位置变化用弹簧动画**（挤开、重排都要 Q 弹）。
 *
 * 编辑态**不挂任何拖拽手势**——移动、缩放、组排序全部由顶层的 [boardDragLayer] 按快照
 * 几何命中并接管。这里只在两种情况挂手势：
 * - 非编辑态：整块点击打开、长按进编辑态（此时 [boardDragLayer] 根本没挂载，不冲突）；
 * - 编辑态的左上角移除按钮：一个独立的点击热区（手势层对这块放行，见 `BoardGeometry.hit`）。
 *
 * 尺寸与位置一律走弹簧（缩放也一样）：缩放时数据是一格一格跳的，snap 会把这些跳变原样
 * 画出来、看着一顿一顿；走弹簧边缘才连续地挪过去。
 */
@Composable
internal fun BoardItem(
    tile: BoardTile,
    face: CardFace,
    editing: Boolean,
    look: BoardLook,
    colUnit: Float,
    rowUnit: Float,
    gapPx: Float,
    /** 拖动中被拖那张的空位中心（格）；不在拖动为 null。让位的错峰按离它的距离算。 */
    avoidFrom: Offset? = null,
    /** 见 [BoardSection] 的同名参数。 */
    ghostCell: () -> Offset? = { null },
    /** 编辑态进度与装饰进度，见 [BoardSection] 的同名参数。 */
    editProgress: () -> Float,
    chromeProgress: () -> Float,
    /** 见 [BoardSection] 的同名参数。 */
    overlay: @Composable (CardFace, Dp, Boolean, () -> Float) -> Unit = { _, _, _, _ -> },
    /** 这一块正被缩放时手指对应的连续尺寸（格），其余时候 null。 */
    resizeSpan: () -> Offset? = { null },
    resizing: Boolean = false,
    onOpen: () -> Unit,
    onStartEdit: () -> Unit,
    onRemoveTile: (tileId: String) -> Unit,
    /** 摆放时把这张卡的活坐标交出去（常规态长按拿起时定位用）。 */
    onPlacedCoords: (LayoutCoordinates) -> Unit = {},
    /** 所在组的页面序号，见 [BoardSection] 的同名参数。 */
    enterIndex: Int = 0,
) {
    val density = LocalDensity.current
    val (pos, nudge) = rememberTileSlide(tile, avoidFrom, ghostCell)
    val liveSpan = rememberTileSpan(tile, resizeSpan)
    val large by remember { derivedStateOf { liveSpan().let { it.x >= 1.5f && it.y >= 1.5f } } }

    // 非编辑态：整块点击打开、长按进编辑态。编辑态这块不挂手势（交给手势层）。
    // 点击走「一镜到底」那套接线，和卡片圆角用同一个半径，转场时放大出来的形状才对得上。
    //
    // 圆角按目标短边截断，不随尺寸动画逐帧改材质参数。绘制时还会按实际大小限幅。
    val target = cellFrame(0f, 0f, tile.w, tile.h, colUnit, rowUnit, gapPx)
    val radius = look.corner.coerceAtMost(
        with(density) { minOf(target.widthPx, target.heightPx).toDp() } / 2,
    )
    val press = remember { MutableInteractionSource() }
    val pressDepth = remember { Animatable(0f) }
    val editingNow = rememberUpdatedState(editing)
    val interactiveNow = remember { { !editingNow.value } }
    // 叠加层在别处组合，拿不到卡片区的玻璃快照，这里带过去
    val glass = LocalWallpaperGlass.current
    // 替身也要知道原卡是否压在头图上，才能使用相同的实色底板和玻璃前景。
    val overlap = LocalHeadOverlap.current
    val origin = rememberZoomOrigin(radius, face = { m ->
        // 和原卡完全同一种材质，连背景采样也带上：采样按这张卡在屏幕上的实际位置取，
        // 落回原位时取到的就是原卡那一块，换手那一帧两张逐像素一致（少了采样会透出没糊的壁纸、亮度一跳）
        CompositionLocalProvider(LocalWallpaperGlass provides glass, LocalHeadOverlap provides overlap) {
            BoardCard(
                face = face, w = tile.w, h = tile.h, look = look, cornerRadius = radius, modifier = m,
                contentSize = IntSize(target.widthPx.roundToInt(), target.heightPx.roundToInt()),
            )
        }
    })
    val warmupRegistry = LocalWarmupCardRegistry.current
    if (warmupRegistry != null) {
        val currentOrigin = rememberUpdatedState(origin)
        val currentOpen = rememberUpdatedState(onOpen)
        DisposableEffect(warmupRegistry, face.key) {
            val trigger: () -> Boolean = {
                val o = currentOrigin.value
                if (o.liveBounds() != null) {
                    o.open(face.key) { currentOpen.value() }
                    true
                } else {
                    false
                }
            }
            warmupRegistry.register(face.key, trigger)
            onDispose { warmupRegistry.unregister(face.key, trigger) }
        }
    }
    val tap = Modifier.tileOpen(
        face = face,
        origin = origin,
        press = press,
        pressDepth = { pressDepth.value },
        enabled = !editing,
        onOpen = onOpen,
        onStartEdit = onStartEdit,
    )

    // 动效全在绘制阶段读：按下下沉、编辑态整体收一圈
    TilePressDepth(press, editing, pressDepth)
    val pageVisible = LocalPageVisible.current
    // 从上到下、从左到右依次起跳；下方未露面的行不入场，编辑中新建 / 拖回的卡片直接就位。
    val entrance = rememberRevealProgress(
        key = tile.id,
        delayMillis = groupEnterDelay(enterIndex) + (tile.y.toInt().coerceIn(0, 2) * 24 + tile.x.toInt().coerceIn(0, 3) * 12).toLong(),
        spec = BoardTileMotion,
        skip = editing || tile.y >= 3f || enterIndex >= GROUP_ENTER_MAX || !LocalEnterAnimations.current.peek(),
    )

    Box(
        Modifier
            // 正在缩放的这一块压在邻居上面：它按手指走，邻居按网格让位，中途会有交叠
            .zIndex(if (resizing) 1f else 0f)
            .offset { IntOffset((pos.value.x * colUnit).roundToInt(), (pos.value.y * rowUnit).roundToInt()) }
            .layout { measurable, constraints ->
                val span = liveSpan()
                val frame = cellFrame(0f, 0f, span.x, span.y, colUnit, rowUnit, gapPx)
                val width = frame.widthPx.roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
                val height = frame.heightPx.roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
                val placeable = measurable.measure(
                    constraints.copy(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height),
                )
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .onPlaced(onPlacedCoords)
            // 点击层在缩放层外面：起点矩形不含按压缩放
            .then(tap)
            .graphicsLayer {
                val entry = entrance.value
                val held = if (!pageVisible.value) ExpandOrigins.pendingPress(origin) else null
                val depth = pressDepth.value
                // 每张卡自己那一点收缩按位置错开：左上的先动、右下的后动，整板像被一道波扫过
                val wave = stage(editProgress(), ((tile.x + tile.y) * 0.05f).coerceAtMost(0.3f), 1f)
                val settle = 1f - (1f - wave) * (1f - wave) * (1f - wave)
                // 让位途中按速度轻轻收一点、停下时回弹到原大：有「被挤了一下」的劲
                pos.value
                val push = nudge.value
                val speed = pos.velocity + nudge.velocity
                val squeeze = (speed.getDistance() * AVOID_SQUEEZE_PER_SPEED).coerceAtMost(0.04f)
                // 往哪边走，身子就往后仰一点，停下时摆回正
                rotationZ = (-speed.x * AVOID_LEAN_PER_SPEED).coerceIn(-AVOID_LEAN_MAX, AVOID_LEAN_MAX)
                translationX = push.x * colUnit
                val pushed = (push.getDistance() / AVOID_PUSH_CELLS).coerceAtMost(1f)
                val s = (0.86f + 0.14f * entry) * (1f - (1f - EDIT_TILE_SCALE) * settle) * (1f - squeeze) *
                    (1f - AVOID_PUSH_SHRINK * pushed)
                val shrinkX = held?.pressShrink ?: (TILE_PRESS_SHRINK * depth * (1f - TILE_JELLY_SQUASH))
                val shrinkY = held?.pressShrinkY ?: (TILE_PRESS_SHRINK * depth * (1f + TILE_JELLY_SQUASH))
                scaleX = s * (1f - shrinkX)
                scaleY = s * (1f - shrinkY)
                translationY = 16.dp.toPx() * (1f - entry) + push.y * rowUnit
                alpha = entry.coerceIn(0f, 1f)
            }
            // 短按整张变暗，长按时这张亮起来，挨着的卡片边上接到一线光（见 GlowField）
            .fingertipGlow(RoundedCornerShape(radius), radius),
    ) {
        // 柔光玻璃已没有每卡的采样层，圆角和材质可以原地更新，保住卡面组合身份。
        BoardCard(
            face = face,
            w = tile.w,
            h = tile.h,
            look = look,
            cornerRadius = radius,
            interactive = interactiveNow,
            modifier = Modifier.fillMaxSize(),
            liveSpan = liveSpan,
        )

        // 应用盖在大卡上的那一层（二维码这类）。进编辑态不拆掉：一拆就是当场切成普通卡面，留着、跟着编辑态的进度淡掉
        if (large) overlay(face, radius, !editing) { stage(editProgress(), 0f, 0.6f) }

        // 编辑态的两枚记号常驻组合，显隐只在绘制阶段读：进出编辑态时不给每张卡插拔子树和过渡，
        // 几十张卡同一帧切换也只是改一个动画目标
        TileRemoveBadge(tile.id, face.title, editing, chromeProgress, onRemoveTile)
        TileResizeGrip(face, radius, chromeProgress)
    }
}

/** 编辑态左上角的移除记号：热区 [REMOVE_TOUCH]，显隐按装饰进度在绘制阶段算。 */
@Composable
private fun BoxScope.TileRemoveBadge(
    tileId: String,
    title: String,
    editing: Boolean,
    chromeProgress: () -> Float,
    onRemove: (tileId: String) -> Unit,
) {
    // 移除热区的手势按 tileId 只起一次，回调闭包里的网格开关等会变：经 rememberUpdatedState 读最新值
    // 左上角：移除这一块。热区 32dp，视觉只有 18dp；手势层对这个热区放行（BoardHit.Pass）
    val label = LocalUiWords.current.board.remove(title)
    val latestRemove by rememberUpdatedState(onRemove)
    // 一个叉，画成小图再贴（见 rememberMark）
    // 样子同 CornerClose：白底、灰叉、一圈软影；影子要占地方，四周多留 [REMOVE_HALO]
    val badgeFill = LayerColors.card
    val cross = DzhzTheme.colors.muted
    val badge = rememberMark(REMOVE_SIZE, REMOVE_SIZE, REMOVE_HALO, removeMarkKey(badgeFill, cross)) {
        val far = size.width / 2f + REMOVE_HALO.toPx()
        drawCircle(Brush.radialGradient(0.55f to Color.Black.copy(alpha = 0.2f), 1f to Color.Transparent, center = center, radius = far), far)
        drawCircle(badgeFill)
        val arm = REMOVE_CROSS_ARM.toPx()
        val stroke = REMOVE_CROSS_STROKE.toPx()
        drawLine(cross, center + Offset(-arm, -arm), center + Offset(arm, arm), stroke, StrokeCap.Round)
        drawLine(cross, center + Offset(-arm, arm), center + Offset(arm, -arm), stroke, StrokeCap.Round)
    }
    // 进场的位移、缩放、透明度直接在画的时候算，不给每张卡多开一个图层：
    // 整页内容每帧要被各处玻璃的取样引用好几遍，页面里每多一个图层，渲染线程同步时就多走一个节点
    Box(
        Modifier
            .align(Alignment.TopStart)
            .size(REMOVE_TOUCH)
            .semantics {
                if (!editing) return@semantics
                contentDescription = label
                role = Role.Button
                onClick { latestRemove(tileId); true }
            }
            .drawBehind {
                // 第二批：从左上角外斜着滑进来，边滑边长大
                val t = stage(chromeProgress(), 0.2f, 0.85f)
                if (t <= 0f) return@drawBehind
                val p = backOut(t)
                val shift = -7.dp.toPx() * (1f - p)
                // 圆心离左上角 11dp
                val side = (REMOVE_SIZE + REMOVE_HALO * 2).toPx()
                val inset = 11.dp.toPx() - side / 2f
                withTransform({
                    translate(shift, shift)
                    // 绕整个热区的中心缩
                    scale(0.5f + 0.5f * p, pivot = center)
                }) {
                    drawImage(
                        badge,
                        dstOffset = IntOffset(inset.roundToInt(), inset.roundToInt()),
                        dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                        alpha = (t * 2f).coerceAtMost(1f),
                    )
                }
            }
            .pointerInput(tileId, editing) {
                if (editing) detectTapGestures(onTap = { latestRemove(tileId) })
            },
    )
}

/** 编辑态右下角缩放把手的视觉：只画记号，手势在手势层。 */
@Composable
private fun BoxScope.TileResizeGrip(face: CardFace, radius: Dp, chromeProgress: () -> Float) {
    // 右下角：缩放把手的视觉，只画记号、手势在手势层。标的是这一格的右下角，
    // 括线画在卡片外面、探进卡片间的缝里（这一层不裁剪）
    val gripColor = face.colors.label(LocalIsDarkTheme.current)
    // 进场演完后的样子存成小图：弧线探到这块画布外面半条线宽，四周多留一圈
    val gripRest = rememberMark(RESIZE_HANDLE_TOUCH, RESIZE_HANDLE_TOUCH, RESIZE_GRIP_STROKE, gripMarkKey(gripColor, radius)) {
        val arc = radius.toPx().coerceAtLeast(RESIZE_GRIP_MIN_ARC.toPx())
        drawArc(
            color = gripColor,
            startAngle = 45f - RESIZE_GRIP_SWEEP / 2f,
            sweepAngle = RESIZE_GRIP_SWEEP,
            useCenter = false,
            topLeft = Offset(size.width - arc * 2, size.height - arc * 2),
            size = Size(arc * 2, arc * 2),
            style = Stroke(width = RESIZE_GRIP_STROKE.toPx(), cap = StrokeCap.Round),
        )
    }
    Canvas(Modifier.align(Alignment.BottomEnd).size(RESIZE_HANDLE_TOUCH)) {
        // 最后一批。不是整段弧一起冒出来：从圆角正中一个点向两头**画开**，同时由细变粗、
        // 从角外贴回轮廓线，到头弹一下
        val t = stage(chromeProgress(), 0.35f, 1f)
        if (t <= 0f) return@Canvas
        if (t >= 1f) {
            val pad = RESIZE_GRIP_STROKE.toPx()
            drawImage(gripRest, topLeft = Offset(-pad, -pad))
            return@Canvas
        }
        val p = backOut(t)
        val arc = radius.toPx().coerceAtLeast(RESIZE_GRIP_MIN_ARC.toPx())
        val fly = 5.dp.toPx() * (1f - p)
        val cx = size.width - arc + fly
        val cy = size.height - arc + fly
        val sweep = RESIZE_GRIP_SWEEP * p
        drawArc(
            color = gripColor,
            startAngle = 45f - sweep / 2f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(cx - arc, cy - arc),
            size = Size(arc * 2, arc * 2),
            alpha = (t * 2f).coerceAtMost(1f),
            style = Stroke(width = RESIZE_GRIP_STROKE.toPx() * (0.4f + 0.6f * p.coerceAtMost(1f)), cap = StrokeCap.Round),
        )
    }
}

/**
 * 一张卡被旁边拖过的卡片推开多少（格）。像浮在水里：每张卡拴在自己的位置上，被挤开、也被划过的水流带一下，
 * 有惯性也有阻力，手停了才慢慢回正；一松手就和落下的那张一起归位。大卡沉、小卡轻，同一下划过去先后不齐。
 *
 * 目标每帧都在变，所以自己按帧积分，不用 Animatable：每帧重启一次动画，速度接不顺，看着就是贴着公式走。
 */
@Stable
private class TileNudge {
    var value by mutableStateOf(Offset.Zero)
        private set
    var velocity = Offset.Zero
        private set

    /** [ghost]：被拖卡片的中心（格），没在拖时为 null。没在拖、也已经回正时不占帧。 */
    suspend fun follow(scale: () -> Float, ghost: () -> Offset?, me: () -> BoardTile) {
        while (true) {
            snapshotFlow { ghost() != null }.first { it }
            var last = withFrameNanos { it }
            var before: Offset? = null
            var flow = Offset.Zero
            val x = SteppedSpring(value.x, velocity.x)
            val y = SteppedSpring(value.y, velocity.y)
            do {
                val now = withFrameNanos { it }
                val left = SystemMotion.scaled(((now - last) / 1e9f).coerceIn(0f, 0.034f), scale())
                last = now
                val at = ghost()
                val from = before
                before = at
                if (left > 0f) {
                    val moving = if (at != null && from != null) (at - from) / left else Offset.Zero
                    flow += (moving - flow) * (1f - exp(-left / 0.05f))
                }
                val tile = me()
                val target = if (at == null) Offset.Zero else pushed(tile, at, flow)
                // 还在推：大卡沉、小卡轻。松手了：带着此刻的速度，按落位的弹簧回去
                val seconds = if (at == null) DROP_RESPONSE else (0.34f + 0.05f * sqrt(tile.w * tile.h)).coerceAtMost(0.5f)
                val damping = if (at == null) DROP_DAMPING else 0.68f
                x.step(left, target.x, seconds, damping)
                y.step(left, target.y, seconds, damping)
                val place = Offset(x.value, y.value)
                val v = Offset(x.speed, y.speed)
                val still = at == null && place.getDistance() < 0.001f && v.getDistance() < 0.01f
                velocity = if (still) Offset.Zero else v
                value = if (still) Offset.Zero else place
            } while (!still)
        }
    }

    private fun pushed(me: BoardTile, ghost: Offset, flow: Offset): Offset {
        val away = Offset(me.x + me.w / 2f, me.y + me.h / 2f) - ghost
        val distance = away.getDistance()
        val near = (1f - distance / ((me.w + me.h) / 4f + AVOID_PUSH_REACH)).coerceIn(0f, 1f)
        if (near == 0f || distance < 0.01f) return Offset.Zero
        val force = smooth(near)
        val give = (1f - 1f / (1f + force * AVOID_PUSH_RESIST)) * (1f + 1f / AVOID_PUSH_RESIST)
        val wake = (flow * AVOID_WAKE_SECONDS).let { it * (AVOID_WAKE_MAX / maxOf(AVOID_WAKE_MAX, it.getDistance())) }
        return away / distance * (AVOID_PUSH_CELLS * give) + wake * force
    }
}

/** 一块卡的位置与让位推开量（格）：只在布局、绘制阶段读。 */
private data class TileSlide(
    val pos: Animatable<Offset, AnimationVector2D>,
    val nudge: TileNudge,
)

@Composable
private fun rememberTileSlide(tile: BoardTile, avoidFrom: Offset?, ghostCell: () -> Offset?): TileSlide {
    // 位置：跟数据弹簧（拖动中被挤开的块平滑补位）。只在 offset 的布局阶段读，补位动画不逐帧重组卡面
    val pos = remember { Animatable(Offset(tile.x, tile.y), Offset.VectorConverter) }
    val avoid = rememberUpdatedState(avoidFrom)
    val ghostAt = rememberUpdatedState(ghostCell)
    val self = rememberUpdatedState(tile)
    val scale = windowMotionScale()
    val reduced = scale <= 0f || LocalReducedEffects.current
    val nudge = remember(reduced) { TileNudge() }
    // 回弹途中改倍率时继续用当前速度，不能重启后等下一次拖拽。
    val factor = rememberUpdatedState(scale)
    if (!reduced) LaunchedEffect(nudge) { nudge.follow({ factor.value }, { ghostAt.value() }, { self.value }) }
    // 目标格一变就改道。不用 LaunchedEffect(tile.x, tile.y)：它每变一次就整个重启，正在走的那段被取消、
    // 速度清零，再重新等一次错峰，手指快速掠过几格时周围的卡一顿一顿地跟
    LaunchedEffect(pos, reduced) {
        // 还在错峰等待、没起步的那一次：目标又变了就作废。已经起步的不取消，由下一次 animateTo 接手
        var waiting: Job? = null
        snapshotFlow { self.value.let { Offset(it.x, it.y) } }.collect { target ->
            waiting?.cancel()
            waiting = null
            if (reduced) {
                pos.snapTo(target)
                return@collect
            }
            if (pos.targetValue == target && (pos.isRunning || pos.value == target)) return@collect
            val from = avoid.value
            // 已经在让位途中：直接改道，带着此刻的速度接着走。只有从静止起步才按离空位的远近错峰
            if (from == null || pos.isRunning) {
                val velocity = pos.velocity
                launch { pos.animateTo(target, AvoidMotion, initialVelocity = velocity) }
            } else {
                val me = self.value
                val away = (target + Offset(me.w / 2f, me.h / 2f) - from).getDistance()
                val stagger = (away * AVOID_STAGGER_MS).toLong().coerceAtMost(AVOID_STAGGER_MAX_MS)
                waiting = launch {
                    delay(stagger)
                    waiting = null
                    pos.animateTo(target, AvoidMotion)
                }
            }
        }
    }
    return TileSlide(pos, nudge)
}

/** 这一块此刻的连续尺寸（格）：缩放中等于手指，其余时候跟数据走弹簧。 */
@Composable
private fun rememberTileSpan(tile: BoardTile, resizeSpan: () -> Offset?): () -> Offset {
    // 尺寸：缩放中直接等于手指（不经过网格），松手再缓缓落到网格；其它情况跟数据走同一条过渡。
    val resizeSpanState = rememberUpdatedState(resizeSpan)
    val targetSpan = rememberUpdatedState(Offset(tile.w, tile.h))
    val spanAnimation = remember { Animatable(Offset(tile.w, tile.h), Offset.VectorConverter) }
    LaunchedEffect(spanAnimation) {
        snapshotFlow { resizeSpanState.value() to targetSpan.value }.collectLatest { (finger, target) ->
            if (finger != null) spanAnimation.snapTo(finger)
            else if (!spanAnimation.settledAt(target)) {
                spanAnimation.animateTo(target, springOver(0.86f, 0.32f, Offset(0.002f, 0.002f)))
            }
        }
    }
    // 连续尺寸只在测量、绘制和形态阈值判断里读取，不让指针每动一像素就重组整张卡面。
    return remember { { resizeSpanState.value() ?: spanAnimation.value } }
}

// 同一块看板、同一密度下，移除叉和同色同圆角的把手都能共用。每张卡仍记住正在贴的图，
// 缓存只为后来加入的卡片留一小份，限制换主题、调圆角后旧图占的空间。
internal val LocalBoardMarks = compositionLocalOf<BitmapLruCache?> { null }

// 3 倍密度下一个把手约 95 KiB，3 MiB 能留住约 32 种。按需放入，空看板不创建位图。
private const val BOARD_MARK_BYTES = 3L * 1024 * 1024

@Composable
internal fun rememberBoardMarks() = remember(LocalDensity.current.density) { BitmapLruCache(budgetBytes = BOARD_MARK_BYTES) }

internal fun removeMarkKey(fill: Color, cross: Color) = "remove/${fill.value}/${cross.value}"
internal fun gripMarkKey(color: Color, radius: Dp) = "grip/${color.value}/${radius.value.toBits()}"

/**
 * 把一小块固定的记号（删除叉、缩放把手）画成小图，之后每帧只贴图。
 * 圆头线、圆头弧每画一次都要先在 CPU 上把描边展开成路径；编辑态每张卡各有一份，
 * 而整页内容每帧还要被各处玻璃的取样重放好几遍，逐帧现画是编辑态滚动时渲染线程上实测的一大块。
 * 图比 [width]×[height] 四周各大出 [pad]，画的时候坐标原点在留白以内。
 */
@Composable
private fun rememberMark(width: Dp, height: Dp, pad: Dp, key: String, draw: DrawScope.() -> Unit): ImageBitmap {
    val density = LocalDensity.current
    val marks = LocalBoardMarks.current
    return remember(marks, density, width, height, pad, key) {
        marks?.get(key)?.let { return@remember it }
        with(density) {
            val p = pad.toPx()
            val size = Size(width.toPx(), height.toPx())
            val image = ImageBitmap((size.width + p * 2).roundToInt().coerceAtLeast(1), (size.height + p * 2).roundToInt().coerceAtLeast(1))
            CanvasDrawScope().draw(this, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), size) {
                drawContext.transform.translate(p, p)
                draw()
            }
            marks?.set(key, image)
            image
        }
    }
}

package io.github.dzhz.ui.board

import io.github.dzhz.ui.UiWords
import io.github.dzhz.ui.controls.PillButton
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.feedback.overScrollVertical
import io.github.dzhz.ui.motion.windowMotionScale
import io.github.dzhz.ui.glass.GlassPageBackdrop
import io.github.dzhz.ui.glass.liveSource
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.glass.SampleForGlassBar
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.HeadPicture
import io.github.dzhz.ui.head.HeadState
import io.github.dzhz.ui.head.LocalHeadSides
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.lists.rememberKeptPlace
import io.github.dzhz.ui.nav.RecedingContent
import io.github.dzhz.ui.nav.recede
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.page.LocalPageTransitionRunning
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.LocalTabPreparation
import io.github.dzhz.ui.glass.base.BoardPreDrawSample
import io.github.dzhz.ui.glass.base.LocalBoardPreDrawObserver
import io.github.dzhz.ui.glass.base.LocalBoardPreparation
import io.github.dzhz.ui.platform.BackHandler
import io.github.dzhz.ui.surface.CardLight
import io.github.dzhz.ui.surface.GlowField
import io.github.dzhz.ui.surface.rememberCardLight
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

/** 编辑态的那点临时状态：草稿布局、正在加功能的组、等着确认删除的组。拖拽过程中的位置不在这里，在 [BoardDragSession]。 */
@Stable
class BoardEditState {
    var on by mutableStateOf(false)
        private set
    var draft by mutableStateOf<BoardLayout?>(null)

    /** 正在往哪一组加功能（菜单从那一组的「+」展开）。 */
    var addTo by mutableStateOf<BoardGroup?>(null)
    internal var confirmDelete by mutableStateOf<BoardGroup?>(null)

    fun begin(stored: BoardLayout) {
        if (on) return
        draft = stored
        on = true
    }

    fun cancel() {
        on = false
        draft = null
        addTo = null
        confirmDelete = null
    }
}

/**
 * 一块可以摆弄的卡片板：长按卡片拿起来挪，长按空白或双指捏合进编辑态，改大小、删卡片、改组名、排组序。
 *
 * @param layout 存着的布局；用户动过之后由 [onSave] 交回来，应用存好再传进来
 * @param shown 这一端能显示的卡（[BoardTile.faceKey]）。其余的不画也不占格，保存时原样带回去；null = 全部
 * @param grid 按整格吸附；关掉可以摆成小数尺寸
 * @param fit 显示时把空格补满，不改存着的布局。只该用在用户没动过的默认布局上
 * @param visible 哪些组要显示；空组只在编辑态出现，不用在这里管
 */
@Composable
fun rememberBoard(
    layout: BoardLayout,
    onSave: (BoardLayout) -> Unit,
    shown: Set<String>? = null,
    scroll: ScrollState = rememberScrollState(),
    grid: Boolean = true,
    fit: Boolean = false,
    visible: (BoardGroup) -> Boolean = { true },
): BoardState {
    val editing = remember { BoardEditState() }
    val scale = rememberUpdatedState(windowMotionScale())
    val motion = remember { EditMotion(editing.on) { scale.value } }
    val draft = editing.draft
    val shownKeys = shown ?: remember(layout, draft) { (draft ?: layout).groups.flatMapTo(HashSet()) { g -> g.tiles.map { it.faceKey } } }
    val display = remember(draft, layout, shownKeys) { (draft ?: layout).onlyFaces(shownKeys) }
    // 预备态（捏合刚两指落下）里编辑态的界面已经组合好，但对外还不算进了编辑态
    val editShown = editing.on && !motion.armed
    val show: (BoardGroup) -> Boolean = { visible(it) && (editShown || it.tiles.isNotEmpty()) }
    val fits = fit && draft == null
    val scope = rememberCoroutineScope()
    // 只认第一次传进来的那个滚动位置：看板、手势和顶栏都抓着它，中途换一个只会让它们各滚各的
    val place = rememberKeptPlace(remember { scroll })
    val metrics = LocalDensity.current.boardMetrics(1)
    val board = remember { BoardState(onSave, editing, motion, scroll, place, scope, display, fits, grid, metrics, layout, shownKeys, show) }
    board.onSave = onSave
    board.sync(display, fits, grid, layout, shownKeys, show)
    return board
}

private fun BoardLayout.onlyFaces(keys: Set<String>): BoardLayout =
    if (groups.all { g -> g.tiles.all { it.faceKey in keys } }) this
    else copy(groups = groups.map { g -> g.copy(tiles = g.tiles.filter { it.faceKey in keys }) })

/** 顺手把几样外面给的东西收在一起，各子块共用。 */
private class BoardEnv(
    val board: BoardState,
    val faces: Map<String, CardFace>,
    val look: BoardLook,
    val staging: GroupStaging,
    val light: CardLight,
    val headOverlap: HeadState?,
    val overlay: @Composable (CardFace, Dp, Boolean, () -> Float) -> Unit,
    val addMenu: @Composable (BoardGroup) -> Unit,
    val onLastTile: (CardFace) -> Unit,
)

/**
 * 卡片板所在的整页：背景、[head]、[headContent]、卡片组、[tail] 一起滚，拖着的卡片和 [bar] 画在最上面。
 *
 * 编辑态整页收拢、眼前那一组留在原地、打开别的页时内容往后退，都在这里；应用只给内容。宽屏自动分两列。
 *
 * @param sideInsets 两侧让出多少，给宽屏的侧栏（`sideDockInsets`）。背景和头图照样铺满，[bar] 自己让
 * @param topInset 顶栏盖到哪。滚上去的卡片还在顶栏底下，那一带的按下归顶栏
 * @param enabled 上面盖着搜索这类整页的层时传 false，底下看不见的卡片不会被长按拿起
 * @param page 整页的取样源（`rememberGlassPageBackdrop`），背景和滚动内容录进去，给顶栏、底栏的玻璃用；没有顶栏的端不给
 * @param scrollModifier 挂在滚动列上，接折叠顶栏的嵌套滚动
 * @param pull 包在滚动列外面，接下拉刷新
 * @param head 顶上的头图，画在背景和卡片之间：每列第一组压在它上面，标题用它的字色，玻璃卡片透出它
 * @param headAnimated 会动的头图动不动；上面又开了一张同样的（设置里的预览）时先停下
 * @param headContent 滚动内容最上面那一段，放 `HeadContent`
 * @param overlay 盖在两格见方以上的大卡上的一层（二维码这类），参数是卡、圆角、要不要刷新、淡掉了几成
 * @param addMenu 从这一组的「+」展开的菜单；开没开看 [BoardEditState.addTo]
 * @param onLastTile 这个功能只剩一张卡，不让删，由应用说一声
 */
@Composable
fun BoardScaffold(
    board: BoardState,
    faces: Map<String, CardFace>,
    look: BoardLook,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    sideInsets: PaddingValues = PaddingValues(0.dp),
    enabled: Boolean = true,
    page: GlassPageBackdrop? = null,
    scrollModifier: Modifier = Modifier,
    pull: @Composable (content: @Composable () -> Unit) -> Unit = { it() },
    background: @Composable BoxScope.() -> Unit = {},
    head: HeadState? = null,
    headAnimated: Boolean = true,
    headContent: @Composable (contentWidth: Dp) -> Unit = {},
    tail: @Composable () -> Unit = {},
    bar: @Composable BoxScope.() -> Unit = {},
    overlay: @Composable (CardFace, Dp, Boolean, () -> Float) -> Unit = { _, _, _, _ -> },
    addMenu: @Composable (BoardGroup) -> Unit = {},
    onLastTile: (CardFace) -> Unit = {},
) = BoxWithConstraints(modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val editing = board.editing
    val motion = board.motion
    val preparation = LocalBoardPreparation.current
    val preDrawObserver = LocalBoardPreDrawObserver.current
    val tabs = LocalTabPreparation.current
    val touching = if (preparation != null || preDrawObserver != null || tabs != null) remember { mutableStateOf(false) } else null
    if (touching != null) {
        val visible = LocalPageVisible.current
        val transition = LocalPageTransitionRunning.current
        val canInteract = rememberUpdatedState(enabled)
        val latestPage = rememberUpdatedState(page)
        val latestCorner = rememberUpdatedState(look.corner)
        val busy = remember(board, touching) {
            {
                touching.value || board.scroll.isScrollInProgress || board.session.draggingTile ||
                    board.ghostSettling || board.editing.on
            }
        }
        val idle = remember(visible, transition, canInteract, busy) {
            { visible.value && !transition.value && canInteract.value && !busy() }
        }
        if (tabs != null) DisposableEffect(tabs, visible, busy) {
            val remove = tabs.observe { visible.value && busy() }
            onDispose { remove() }
        }
        if (preparation != null) LaunchedEffect(visible, transition, preparation, idle) {
            preparation(idle)
        }
        if (preDrawObserver != null) DisposableEffect(preDrawObserver, board, density, idle) {
            val sample = BoardPreDrawSample(
                backdrop = { latestPage.value.liveSource() },
                cardBounds = {
                    val root = board.session.rootCoords?.takeIf { it.isAttached }
                    if (root == null) null
                    else {
                        val tiles = board.liveLayout.groups.firstOrNull()?.tiles
                        val tile = tiles?.firstOrNull { it.faceKey == "weather" } ?: tiles?.firstOrNull()
                        val coords = tile?.let { board.session.tileCoords[it.id] }?.takeIf { it.isAttached }
                        coords?.let { root.localBoundingBoxOf(it, clipBounds = false) }
                    }
                },
                cornerPx = { with(density) { latestCorner.value.toPx() } },
                idle = idle,
            )
            val remove = preDrawObserver.observe(sample)
            onDispose { remove() }
        }
    }
    val session = board.session
    val editShown = board.editShown
    val direction = LocalLayoutDirection.current
    val sides = PaddingValues.Absolute(left = sideInsets.calculateLeftPadding(direction), right = sideInsets.calculateRightPadding(direction))
    val room = maxWidth - sides.calculateLeftPadding(direction) - sides.calculateRightPadding(direction)
    val columns = if (room >= WIDE_TWO_COL_MIN_WIDTH) 2 else 1
    val contentWidth = if (columns >= 2) WIDE_CONTENT_MAX_WIDTH else SINGLE_COL_MAX_WIDTH
    val metrics = density.boardMetrics(columns)
    board.measure(metrics)

    EditGuards(editShown, board::saveAndQuitEdit)
    // 整页被移出组合：补一次落盘
    DisposableEffect(Unit) { onDispose { board.saveDraftOnDispose() } }

    val estimated = with(density) { (minOf(room, contentWidth) - 32.dp).coerceAtLeast(0.dp).toPx() }
    val staging = rememberGroupStaging(board, editShown, density, estimated, metrics)
    val overlap = head?.takeIf { it.image != HeadImage.None }
    val env = BoardEnv(board, faces, look, staging, rememberCardLight(), overlap, overlay, addMenu, onLastTile)

    LaunchedEffect(editShown) { motion.animateSwitch(editShown) }
    // 编辑态给每组补标题行、把空组显示出来，都在眼前这一组的上面：盯住它，上面怎么变它都不动
    val lastShown = remember { booleanArrayOf(editShown) }
    SideEffect {
        if (lastShown[0] != editShown) {
            lastShown[0] = editShown
            board.place.hold(board.groupInView())
        }
    }
    LaunchedEffect(Unit) { board.holdReorder(haptic) }

    val gestures = board.gestureModifier(
        searching = !enabled, collapsible = topInset > 0.dp, barBottomPx = with(density) { topInset.toPx() },
        haptic = haptic, touching = touching,
    )
    if (page != null) BoardBarSampling(page, board)
    Box(Modifier.pageRoot(board, gestures).then(head?.rootModifier ?: Modifier)) {
        Box(Modifier.matchParentSize().then(page?.recordInto(Modifier) ?: Modifier)) {
            // 自带一层图层：滚动内容每帧重录时不连带重录背景，糊好的那张纹理才能一直复用
            Box(Modifier.matchParentSize().graphicsLayer().then(look.capture), content = background)
            // 头图跟着滚，不录进背景那张快照。编辑态压暗，不随正文收拢：缩了四周会露出一圈底色
            if (head != null) HeadPicture(head, headAnimated) { 1f - 0.6f * motion.editProgress() }
            // 打开别的页时只有内容往后退，背景铺满不动
            RecedingContent(Modifier.matchParentSize()) {
                pull {
                    BoardScroll(env, contentWidth, sides, scrollModifier, head?.pulledModifier ?: Modifier, headContent, tail)
                }
            }
        }
        bar()
        // 拖着的那张也会经过头图
        CompositionLocalProvider(LocalWallpaperGlass provides look.glass, LocalHeadOverlap provides overlap) { BoardDragGhost(board, faces, look, env.light) }

        LaunchedEffect(session.active) {
            if (!session.active) return@LaunchedEffect
            // 拖到组底会给那一组加行，还盯着的话页面往上让，手指又探出去一行，没完没了
            board.place.release()
            board.maintainWhileActive(edgePx = with(density) { 104.dp.toPx() }, maxStepPx = with(density) { 14.dp.toPx() })
        }
        DeleteGroupDialog(board, faces)
    }
}

// 在底栏采样处读取可见性，避免进出卡片时连带重组看板外层。
@Composable
private fun BoardBarSampling(page: GlassPageBackdrop, board: BoardState) {
    // 拖着的卡片画在正文层外面，落位前让底栏采整层，才能透过底栏看到它。
    SampleForGlassBar(page, LocalPageVisible.current.value && !board.session.draggingTile && !board.ghostSettling)
}

/** 滚动内容：头部、卡片组、新建分组与页尾。编辑态整页收拢，捏合时跟手。 */
@Composable
private fun BoardScroll(env: BoardEnv, contentWidth: Dp, sides: PaddingValues, scrollModifier: Modifier, pulledModifier: Modifier, head: @Composable (Dp) -> Unit, tail: @Composable () -> Unit) {
    val board = env.board
    val motion = board.motion
    BoardScrollColumn(
        board,
        Modifier
            .fillMaxSize()
            // 外部顶栏仍是回弹连接的父级，保留先前的预滚动和余量分发顺序。
            .then(scrollModifier)
            // 在回弹层内、编辑缩放层外量位移：下拉刷新和越界回弹都要拉伸头图。
            .overScrollVertical()
            .then(pulledModifier)
            // 轴心偏下：收拢的同时整体往下沉一点，上面给顶栏让出地方
            .graphicsLayer { recede(1f - (1f - EDIT_BOARD_SCALE) * motion.boardProgress(), TransformOrigin(0.5f, 0.62f)) }
            .onGloballyPositioned { board.viewportCoords[0] = it },
    ) {
        // 编辑态把头部压暗，视线落到卡片组上
        Box(Modifier.graphicsLayer { alpha = 1f - 0.6f * motion.editProgress() }) { CompositionLocalProvider(LocalHeadSides provides sides) { head(contentWidth) } }
        Column(Modifier.padding(sides).widthIn(max = contentWidth).fillMaxWidth()) {
            CompositionLocalProvider(LocalBoardMarks provides rememberBoardMarks()) { BoardGroups(env) }
            // 「新建分组」和角标、标题区走同一根装饰进度，高度连续展开
            Box(
                Modifier
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val height = (placeable.height * motion.chromeProgress().coerceIn(0f, 1f)).roundToInt()
                        layout(placeable.width, height) { placeable.place(0, 0) }
                    }
                    .graphicsLayer { alpha = motion.chromeProgress().coerceIn(0f, 1f) },
            ) {
                // 新组不预填名字：空标题常规态整行不画，编辑态显示占位
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = GROUP_GAP)) {
                    AddGroupRow { if (board.editing.on) board.update { it.addGroup(BoardGroup(id = "custom-" + Random.nextInt(100000, 999999))) } }
                }
            }
            tail()
        }
    }
}

/**
 * 卡片组本体。容器是拖拽命中的唯一回读基准：padding 之后的网格区。
 * boardOrigin/boardWidth 是**页面根局部**量；几何表以它为原点算板内坐标（纯数据，不含测量量）。
 */
@Composable
private fun BoardGroups(env: BoardEnv) {
    val board = env.board
    val session = board.session
    // 拖拽期间用 heightIn(min = 快照总高) 把页面总高钉住：否则拖走一块源组变矮、页面变短，滚动被夹回上界，视觉上会跳
    val minHeight = board.boardMinHeight(LocalDensity.current)
    GlowField(light = env.light) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp)
                .onGloballyPositioned { coords ->
                    // 活坐标对象留好（拖拽期间靠它现读原点），顺带回填一份数值当兜底：滚动时这个回调不保证每帧都到。
                    // 位置一律用 positionInRoot()：boundsInRoot() 会被滚动容器的裁剪边界夹住，网格区顶滚出视口后原点就冻住了
                    session.boardCoords = coords
                    if (session.rootCoords?.isAttached == true) {
                        session.refreshBoardFromCoordinates()
                    } else {
                        session.boardOrigin = coords.positionInRoot() - session.pageOrigin
                        if (coords.size.width > 0) session.boardWidth = coords.size.width.toFloat()
                    }
                },
        ) {
            // 拖动中起手时的组一个都不藏：命中和几何按起手的组算，预览把某组搬空就藏掉它的话，下面的组会顶上来，画出来的和命中的不是同一组
            val held = session.baseGroups.mapTo(HashSet()) { it.id }
            val groups = board.liveLayout.groups.filter { board.shows(it) || it.id in held }
            val columns = board.metrics.columns
            SideEffect { board.place.arrange(List(columns) { col -> groups.filterIndexed { i, _ -> boardColumn(i, columns) == col }.map { it.id } }) }
            if (columns <= 1) {
                // key 定身份：组重排时子树连同动画状态一起平移，不销毁重建
                groups.forEachIndexed { index, group -> key(group.id) { GroupItem(env, index, group, first = index == 0) } }
            } else {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(BOARD_COLUMN_GAP), Alignment.Top) {
                    for (col in 0 until columns) Column(Modifier.weight(1f)) {
                        groups.forEachIndexed { index, group ->
                            if (boardColumn(index, columns) == col) key(group.id) { GroupItem(env, index, group, first = index == col) }
                        }
                    }
                }
            }
        }
    }
}

/** 整块看板共用一个滚动观察器。分组移出组合时一并撤下它的坐标补查。 */
internal class BoardScrollBands {
    private val checks = mutableSetOf<() -> Unit>()

    @Composable
    fun Register(recheck: () -> Unit) {
        val current by rememberUpdatedState(recheck)
        DisposableEffect(this) {
            val check = { current() }
            checks.add(check)
            onDispose { checks.remove(check) }
        }
    }

    fun recheck() = checks.forEach { it() }
}

/** 位置回调偶尔缺帧时补查。按绝对位置分档，跳滚、反向跨档都立即检查，不等定时器。 */
@Composable
internal fun rememberBoardScrollBands(scroll: ScrollState, windowHeight: Int): BoardScrollBands {
    val bands = remember { BoardScrollBands() }
    LaunchedEffect(scroll, windowHeight) {
        // 一档重画距离 1/4 屏，加上补查间距 1/16 屏，仍小于绘制时两端各 35% 的余量。
        val step = (windowHeight / 16).coerceAtLeast(1)
        snapshotFlow { scroll.value / step }.collect { bands.recheck() }
    }
    return bands
}

/** 一组的外框：量出自己的顶边、离屏太远就不画，真内容由 [StagedGroup] 分帧组合。 */
@Composable
private fun GroupItem(env: BoardEnv, index: Int, group: BoardGroup, first: Boolean) {
    val board = env.board
    val staging = env.staging
    val window = staging.windowHeight
    // 不在屏幕附近就不画：整列都排出来，屏幕外的卡也在图层树里，而这棵树每帧要被各处玻璃的采样重放很多遍
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val band = remember { mutableIntStateOf(0) }
    // 这一组挪到了屏幕高度的哪一档（四分之一屏一档）：换档才通知重画，不每帧写状态
    fun noteBand() {
        val c = coords[0]?.takeIf { it.isAttached } ?: return
        val now = floor(c.positionInRoot().y / (window * 0.25f).coerceAtLeast(1f)).toInt()
        if (now != band.intValue) band.intValue = now
    }
    staging.bands.Register { noteBand() }
    val gap = if (first) FIRST_GROUP_GAP else GROUP_GAP
    Column(
        board.place.block(group.id, with(LocalDensity.current) { gap.roundToPx() })
            .drawWithContent {
                band.intValue
                val c = coords[0]?.takeIf { it.isAttached }
                val near = c == null || window <= 0 || run {
                    val top = c.positionInRoot().y
                    top < window * 1.35f && top + c.size.height > -window * 0.35f
                }
                if (near) drawContent()
            }
            .onGloballyPositioned {
                coords[0] = it
                noteBand()
                // 量在整页缩放之前的坐标里：缩放只是画出来的效果，不该被当成版面位移去补滚动
                val top = board.viewportCoords[0]?.takeIf { v -> v.isAttached }?.localPositionOf(it, Offset.Zero)?.y
                    ?: (it.positionInRoot().y - board.session.pageOrigin.y)
                board.groupTops[group.id] = top
                // 进到视口下方一屏以内就记下（只增不减），这一组才组合真内容
                if (top < staging.nearLimitPx() && group.id !in staging.nearGroups) staging.nearGroups += group.id
            },
    ) {
        Spacer(Modifier.height(gap))
        StagedGroup(index, staging, group.id, placeholder = { BoardSectionPlaceholder(group, board.motion.chromeProgress) }) {
            CompositionLocalProvider(
                LocalWallpaperGlass provides env.look.glass,
                LocalHeadOverlap provides env.headOverlap?.takeIf { first },
            ) { GroupContent(env, index, group) }
        }
    }
}

/** 一组的内容：[BoardSection] 接上拖拽编排、编辑动作与材质。 */
@Composable
private fun GroupContent(env: BoardEnv, index: Int, group: BoardGroup) {
    val board = env.board
    val session = board.session
    val editing = board.editing
    // 头图取色等变化会重建 env。移除操作只在点击时读最新卡面与回调，别让每张卡跟着换闭包。
    val latest by rememberUpdatedState(env)
    BoardSection(
        group = group,
        faces = env.faces,
        editing = editing.on,
        headerEditing = board.editShown,
        look = env.look,
        session = session,
        budgetRows = board.rowBudget?.get(group.id),
        // 接收高亮：手指把这一组当落点，且它不是拖拽源组
        receiving = session.draggingTile && board.targetGroup == group.id && session.sourceGroupId != group.id,
        // 传 lambda：手指位置与回弹动画逐帧变化，只在绘制阶段读，不让整页逐帧重组
        reorderLift = board.reorderLift(group.id),
        reorderShift = board.reorderShiftMap[group.id] ?: 0f,
        reorderPush = { board.reorderPush(group.id) },
        editProgress = board.motion.editProgress,
        chromeProgress = board.motion.chromeProgress,
        ghostCell = { board.ghostCenterIn(group.id) },
        overlay = env.overlay,
        resizeSpan = board::resizeSpan,
        onOpen = { it.onClick() },
        // 鼠标右键。手指长按是拿起来挪，见 idleGrab
        onStartEdit = board::startEditing,
        onRename = { title -> board.update { it.renameGroup(group.id, title) } },
        onAddTile = { editing.addTo = group },
        addTileMenu = { env.addMenu(group) },
        onDeleteGroup = { editing.confirmDelete = group },
        onRemoveTile = { id -> if (!board.removeTile(id)) board.layout.tile(id)?.let { latest.faces[it.faceKey] }?.let(latest.onLastTile) },
        enterIndex = index,
        boardWidthPx = env.staging.columnWidth,
    )
}

/** 首帧只组合视口里看得到的组，其余先用同高空位占住，之后每帧接一组（见 [StagedGroup]）。 */
@Stable
private class GroupStaging(
    val bands: BoardScrollBands,
    val firstGroups: Int,
    val composed: MutableIntState,
    /** 进过视口附近（下方一屏以内）的组；首屏以外的组只在这里面才组合真内容。 */
    val nearGroups: SnapshotStateSet<String>,
    val nearLimitPx: () -> Float,
    val windowHeight: Int,
    val columnWidth: () -> Float,
)

/** 各组共用实测列宽。量到之前用估值，两者相等时不用在首帧之后重新组合每一组。 */
@Composable
internal fun rememberBoardColumnWidth(session: BoardDragSession, estimated: Float, metrics: BoardMetrics): () -> Float {
    val width by remember(session, estimated, metrics) {
        derivedStateOf {
            val total = session.boardWidth.takeIf { it > 0f } ?: estimated
            boardColumnWidth(total, metrics.columns, metrics.colGapPx)
        }
    }
    return { width }
}

@Composable
private fun rememberGroupStaging(
    board: BoardState,
    editShown: Boolean,
    density: Density,
    estimatedBoardWidth: Float,
    metrics: BoardMetrics,
): GroupStaging {
    val groups = board.visibleGroups
    val scroll = board.scroll
    // 估算把卡片区当作从屏幕顶开始（实际更靠下），宁可多组合、不会让看得见的组空着
    val window = LocalWindowInfo.current.containerSize
    val firstGroups = remember(metrics.columns) {
        if (window.height <= 0) return@remember Int.MAX_VALUE
        val width = boardColumnWidth(estimatedBoardWidth, metrics.columns, metrics.colGapPx).toInt()
        val gap = with(density) { GROUP_GAP.roundToPx() }
        var budget = (window.height + scroll.value) * metrics.columns
        var count = 0
        for (group in groups) {
            if (budget <= 0) break
            budget -= gap + density.groupRestHeightPx(group, if (editShown) 1f else 0f, width)
            count++
        }
        count
    }
    val composed = remember { mutableIntStateOf(firstGroups) }
    val near = remember { mutableStateSetOf<String>() }
    val count = rememberUpdatedState(groups.size)
    LaunchedEffect(Unit) {
        while (composed.intValue < count.value) {
            withFrameNanos { }
            composed.intValue++
        }
        composed.intValue = Int.MAX_VALUE
    }
    val bands = rememberBoardScrollBands(scroll, window.height)
    val columnWidth = rememberBoardColumnWidth(board.session, estimatedBoardWidth, metrics)
    val predictor = remember { BoardScrollPredictor() }
    val nearLimitPx = remember(window.height) { androidx.compose.runtime.mutableFloatStateOf(window.height * 2f) }
    val readNearLimit = remember(nearLimitPx) { { nearLimitPx.floatValue } }
    val clockStart = remember { kotlin.time.TimeSource.Monotonic.markNow() }
    LaunchedEffect(scroll, window.height) {
        predictor.reset()
        nearLimitPx.floatValue = predictor.lookahead(window.height).belowPx
        snapshotFlow { scroll.value to scroll.isScrollInProgress }.collect { (offset, inProgress) ->
            if (!inProgress) {
                predictor.reset()
            } else {
                predictor.update(offset, clockStart.elapsedNow().inWholeNanoseconds, window.height)
            }
            nearLimitPx.floatValue = predictor.lookahead(window.height).belowPx
        }
    }
    return GroupStaging(bands, firstGroups, composed, near, readNearLimit, window.height, columnWidth)
}

/**
 * 第 [index] 组什么时候组合真内容：首屏那几组随分帧补组轮到就组合；其余的要等它进到视口附近。
 * 远处的组一直是同高空位——板子再长，切过来、进编辑态时也只组合看得见的那些。拖拽、落点都按模型几何算，空位不影响。
 */
@Composable
private fun StagedGroup(index: Int, staging: GroupStaging, id: String, placeholder: @Composable () -> Unit, content: @Composable () -> Unit) {
    val ready by remember(index, staging.composed, staging.firstGroups) {
        derivedStateOf { index < staging.composed.intValue && (index < staging.firstGroups || id in staging.nearGroups) }
    }
    if (ready) content() else placeholder()
}

/** 整页的根：挂手势层、量页面根坐标，常规态长按空白处进编辑态。 */
@Composable
private fun Modifier.pageRoot(board: BoardState, gestures: Modifier): Modifier {
    val session = board.session
    return fillMaxSize()
        .then(gestures)
        .onGloballyPositioned {
            // positionInRoot 而不是 boundsInRoot().topLeft：后者按裁剪边界取框，节点被滚出一半时会拿到被夹住的值
            session.pageOrigin = it.positionInRoot()
            // 活坐标：起手时现场算组区原点用
            session.rootCoords = it
            board.pageSize = Offset(it.size.width.toFloat(), it.size.height.toFloat())
        }
        // 已经有手势的地方（卡片、头卡）自己吃掉了指针，不受影响
        .then(
            if (board.editing.on) Modifier
            else Modifier.appCombinedClickable(remember { MutableInteractionSource() }, null, onClick = {}, onLongClick = { board.startEditing() }),
        )
}

/** 编辑态的两道守卫：返回键先退编辑，页面变得不可见（切走页签、被别的页盖住）时退出编辑并保存。可见性只在这里读，不牵动整页。 */
@Composable
private fun EditGuards(editing: Boolean, onExit: () -> Unit) {
    val pageVisible = LocalPageVisible.current.value
    val exit by rememberUpdatedState(onExit)
    BackHandler(enabled = editing && pageVisible) { exit() }
    LaunchedEffect(pageVisible) { if (!pageVisible) exit() }
}

/** 删除分组前问一句：整组连同里面的卡片一起删，没法撤销。只在这组有卡的功能各留一张，挪进剩下的第一组。 */
@Composable
private fun DeleteGroupDialog(board: BoardState, faces: Map<String, CardFace>) {
    val words = LocalUiWords.current
    val close = { board.editing.confirmDelete = null }
    // 说明在弹出那一刻定下：删完再算，留下的卡片已经不在这一组了
    val asking = board.editing.confirmDelete?.let { group -> remember(group) { DeleteAsk(board, group, faces, words) } }
    RoundDialog(asking, close, title = { words.board.removeGroup }, summary = { it.note }) { ask ->
        DialogButtons(
            words.delete,
            {
                board.update { if (ask.into != null) it.removeGroupKeepingLast(ask.group.id, ask.into) else it.removeGroup(ask.group.id) }
                close()
            },
            cancel = words.cancel, onCancel = close, danger = true,
        )
    }
}

private class DeleteAsk(board: BoardState, val group: BoardGroup, faces: Map<String, CardFace>, words: UiWords) {
    private val next = board.layout.groups.firstOrNull { it.id != group.id }
    val into = next?.id
    val note: String

    init {
        val kept = if (next == null) emptyList() else board.layout.lastTilesIn(group.id).mapNotNull { faces[it.faceKey]?.title }
        note = words.board.removeGroupNote(group.title.ifBlank { words.board.untitled }, group.tiles.size) +
            if (kept.isEmpty()) "" else "\n" + words.board.keptNote(kept, next?.title?.ifBlank { words.board.untitled }.orEmpty())
    }
}

/** 编辑态最下面的「新建分组」。 */
@Composable
private fun AddGroupRow(onClick: () -> Unit) = PillButton(LocalUiWords.current.board.newGroup, onClick, Modifier.fillMaxWidth(), icon = Glyphs.Add)

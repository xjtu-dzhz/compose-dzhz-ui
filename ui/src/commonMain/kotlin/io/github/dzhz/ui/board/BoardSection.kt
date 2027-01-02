package io.github.dzhz.ui.board

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.controls.keyPress
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.motion.rememberRevealProgress
import io.github.dzhz.ui.page.LocalEnterAnimations
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 一个卡片组：标题行 + 组件网格。
 *
 * 组本身没有底，所有组平级，这里只画一行标题和一片毛玻璃组件；标题为空串时整行都不画。
 *
 * **渲染的输入是实时布局**（拖拽中 = 主页每帧按快照重算的那份）：
 * - 被拖的那一块不画真身，改画一个弹簧跟随数据位置的**落点占位框**（[DropSlot]）；
 *   跟手的是页面顶层那一只幽灵块（[BoardDragGhost]）。
 * - 其余块弹簧补位到各自的数据格。
 *
 * [budgetRows] 是拖动中这一组的**行数锁**（= 起手快照的行数）：有了它，组高在整场拖拽里
 * 恒定，于是「命中用的几何」和「画出来的几何」永远严格相等——这是落点不飘的物理保证
 * （详见 [BoardLayout.moveTile] 的 rowBudget 说明）。非拖动时为 null，组高跟随实时数据。
 *
 * 组排序（拖标题行左侧的把手）走的是另一套：被拖组跟手浮起（[reorderLift]）、其它组按
 * 「越过中线」纯函数让位（[reorderShift]），松手才落盘。那套几何也是纯函数、按快照算，
 * 与卡片拖拽共用同一个 [BoardGeometry]，坐标一律内容坐标（见 [BoardDragSession]）。
 */
@Composable
internal fun BoardSection(
    group: BoardGroup,
    faces: Map<String, CardFace>,
    editing: Boolean,
    /** 标题行按不按编辑态画。捏合预备期间卡片已经按编辑态组合好了，标题行等松手才换。 */
    headerEditing: Boolean = editing,
    look: BoardLook,
    session: BoardDragSession,
    /** 拖动中锁定的行数；null = 跟随实时数据。 */
    budgetRows: Float?,
    /** 手指当前把这一组当成落点（且不是拖拽源组）：画接收高亮。派生量，由主页算。 */
    receiving: Boolean,
    /** 被拖组的跟手位移（含松手后的归位补偿），只在绘制阶段读，逐帧变化不触发重组；null = 这一组不在被拖。 */
    reorderLift: (() -> Float)?,
    /** 组排序中这一组的让位目标（px）：被拖组抽走后它该往哪挪。 */
    reorderShift: Float,
    /**
     * 组排序中被拿起的那一组挨得有多近（−1..1，正 = 它在上面、把这一组往下推），只在绘制阶段读。
     * 真正换位之前先被推开一点，手一掠过又弹回来。
     */
    reorderPush: () -> Float = { 0f },
    /** 编辑态进度（0 常规 → 1 编辑），只在绘制阶段读：捏合时跟手，卡片按它收一圈。 */
    editProgress: () -> Float,
    /**
     * 编辑态「装饰」的进度：角标、把手、组头按钮、无名组的标题区。它不跟手——捏合途中只有整页在缩，
     * 真正进了编辑态（松手那一刻）这些才依次出来。
     */
    chromeProgress: () -> Float,
    /** 被拖卡片（含松手后飞向落点途中）的中心，换算成这一组的格坐标；没在拖为 null。只在绘制阶段读。 */
    ghostCell: () -> Offset? = { null },
    onOpen: (CardFace) -> Unit,
    onStartEdit: () -> Unit,
    /**
     * 应用盖在两格见方以上的大卡上的一层，不盖就什么都不画。
     * 参数依次是：哪张卡、圆角、此刻要不要刷新（编辑态为 false）、淡掉了几成（绘制阶段读）。
     */
    overlay: @Composable (CardFace, Dp, Boolean, () -> Float) -> Unit = { _, _, _, _ -> },
    /** 被缩放那一块此刻跟手的连续尺寸（格）。 */
    resizeSpan: (BoardTile) -> Offset? = { null },
    /** 编辑态原地改组名：打一个字回调一次。 */
    onRename: (String) -> Unit,
    /** 编辑态往这一组加功能（组头的「+」、空组占位都走它）。 */
    onAddTile: () -> Unit,
    /** 添加功能的菜单，从组头的「+」展开。 */
    addTileMenu: @Composable () -> Unit,
    onDeleteGroup: () -> Unit,
    onRemoveTile: (tileId: String) -> Unit,
    /** 这一组在页面上排第几（从 0 起）：入场按它整组顺延，组头与卡片从上到下依次弹入。 */
    enterIndex: Int = 0,
    /** 卡片区宽度（px），由页面量好往下传；在组合里读，宽度变了只有各组重组。 */
    boardWidthPx: () -> Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val gapPx = with(density) { BoardTileGap.toPx() }
    val tiles = group.tiles
    val contentRows = BoardGrid.contentBottom(tiles).coerceAtLeast(1f)
    // 拖动中用锁定的行数，否则用实时行数；组高据此弹簧伸缩
    val rows = budgetRows ?: contentRows
    val animRows = animateFloatAsState(targetValue = rows, animationSpec = ReorderMotion, label = "groupRows")

    // 一拿起东西（卡片或组）就收掉组名输入框的焦点和键盘：正在改名时也能直接长按标题拖走
    val focusManager = LocalFocusManager.current
    val dragging = session.mode != BoardDragMode.IDLE
    LaunchedEffect(dragging) { if (dragging) focusManager.clearFocus() }
    val motion = rememberGroupReorderMotion(session, group.id, reorderShift, lifted = reorderLift != null, reorderPush)

    Box(
        modifier
            .fillMaxWidth()
            .zIndex(if (reorderLift != null) 6f else 0f)
            .groupReorderMotion(motion, reorderLift),
    ) {
    Column(Modifier.fillMaxWidth()) {
        GroupHeaderBlock(
            group = group,
            editing = editing,
            headerEditing = headerEditing,
            enterIndex = enterIndex,
            chromeProgress = chromeProgress,
            onRename = onRename,
            onAddTile = onAddTile,
            addTileMenu = addTileMenu,
            onDeleteGroup = onDeleteGroup,
        )

        // 一格是正方形，「一格边长」从卡片区宽度推，宽度由页面量一次往下传：每组各套一层
        // BoxWithConstraints 的话，十几组就是十几个子组合，而且只能在测量时一次做完、没法分段预组合。
        run {
            val colUnit = (boardWidthPx() + gapPx) / BoardGrid.COLUMNS
            // 正方格：一格的高 = 一格的宽（见文件头那段「网格是正方格」）
            val rowUnit = colUnit
            Box(
                Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val height = (animRows.value * rowUnit - gapPx).roundToInt()
                            .coerceIn(constraints.minHeight, constraints.maxHeight)
                        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    },
            ) {
                // 手指当前认定的目标组画一圈接收高亮：松手会落到哪，按下那一刻就看得见
                if (receiving) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(DzhzTheme.colors.accent.copy(alpha = 0.06f), ContinuousRoundedShape(Corners.Block)),
                    )
                }

                if (tiles.isEmpty() && editing) EmptyGroupHint(onAddTile)

                // 入场只给跟着这一组一起出生的卡片演：拖完换回真身、后来才加进来的卡片是重新组合的，
                // 再演一遍就是松手后先消失、再淡入上浮
                val bornWithGroup = remember { booleanArrayOf(true) }
                LaunchedEffect(Unit) {
                    androidx.compose.runtime.withFrameNanos { }
                    bornWithGroup[0] = false
                }
                val dragId = session.tileId
                // 被拖那张此刻占的空位中心（格）：别的卡片让位时按离它的远近错峰
                val avoidFrom = tiles.firstOrNull { it.id == dragId }
                    ?.takeIf { session.draggingTile }
                    ?.let { Offset(it.x + it.w / 2f, it.y + it.h / 2f) }
                // 拖动中与**结算中**都画占位框：松手后幽灵从手指位置飞向落点，落点这一块先留成
                // 占位框；幽灵飞到与它重合才 finish() 切回真实块——外观一样，切换无感。
                // 只判 draggingTile 的话，结算期它会立刻变成落点处的真实块，和还在飞的幽灵重影。
                val ghosted = session.draggingTile || session.settling
                tiles.forEach { tile ->
                    val face = faces[tile.faceKey] ?: return@forEach
                    key(tile.id) {
                        if (ghosted && tile.id == dragId) {
                            // 被拖块：不画真身，画一个弹簧跟随数据位置的落点占位框。
                            // 真身由顶层的幽灵块画（跟手），松手时幽灵吸附到这里、占位框渐隐。
                            DropSlot(tile, colUnit, rowUnit, gapPx, settling = session.settling, cardCorner = look.corner)
                        } else {
                            BoardItem(
                                tile = tile,
                                face = face,
                                editing = editing,
                                look = look,
                                colUnit = colUnit,
                                rowUnit = rowUnit,
                                gapPx = gapPx,
                                avoidFrom = avoidFrom,
                                ghostCell = ghostCell,
                                editProgress = editProgress,
                                chromeProgress = chromeProgress,
                                overlay = overlay,
                                resizeSpan = {
                                    if (session.mode == BoardDragMode.RESIZE && tile.id == dragId) resizeSpan(tile) else null
                                },
                                resizing = session.mode == BoardDragMode.RESIZE && tile.id == dragId,
                                onOpen = { onOpen(face) },
                                onStartEdit = onStartEdit,
                                onRemoveTile = onRemoveTile,
                                onPlacedCoords = { session.tileCoords[tile.id] = it },
                                // 入场序号只在这张卡加入时决定。组再重组时，已在场的卡不用改成跳过入场。
                                enterIndex = remember { if (bornWithGroup[0]) enterIndex else GROUP_ENTER_MAX },
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

/** 组排序时这一组的动效：让位（[shift]）、被拿起浮起（[lift]）、其余组退后（[recede]）、挨近被推开（[push]）。 */
private class GroupReorderMotion(
    val shift: Animatable<Float, AnimationVector1D>,
    val lift: Animatable<Float, AnimationVector1D>,
    val recede: Animatable<Float, AnimationVector1D>,
    val push: Animatable<Float, AnimationVector1D>,
)

/** [lifted]：这一组正被拿起（它自己跟手，不吃让位）。 */
@Composable
private fun rememberGroupReorderMotion(
    session: BoardDragSession,
    groupId: String,
    reorderShift: Float,
    lifted: Boolean,
    reorderPush: () -> Float,
): GroupReorderMotion {
    // 组排序的让位：被拖组跟手（lift），其它组弹簧到让位目标；排序一结束立刻 snap 回 0——
    // 那一刻布局已按新顺序就位，偏移只有立刻归零，视觉位置才连续
    val reordering = session.mode == BoardDragMode.GROUP
    val shiftAnim = remember { Animatable(0f) }
    LaunchedEffect(reorderShift, lifted, reordering) {
        if (lifted || !reordering) {
            if (!shiftAnim.settledAt(0f)) shiftAnim.snapTo(0f)
        } else {
            launch { shiftAnim.animateIfNeeded(reorderShift, GroupAvoidMotion) }
        }
    }
    // 被拿起的这一组像一张大卡片那样浮起来；其余的组退后一层（缩一点、变淡），
    // 这样它越过别的组时是「上面一层盖过下面一层」，不是两块内容互相穿过去
    val held = reordering && session.groupId == groupId
    val lift = remember { Animatable(0f) }
    LaunchedEffect(held) { lift.animateIfNeeded(if (held) 1f else 0f, if (held) BoardGrabMotion else BoardEditMotion) }
    val recede = remember { Animatable(0f) }
    LaunchedEffect(reordering && !held) { recede.animateIfNeeded(if (reordering && !held) 1f else 0f, BoardEditMotion) }
    // 挨近先被推开：弹簧阻尼很小，被拿起的组掠过时这一组晃一下再回正
    val pushAt = rememberUpdatedState(reorderPush)
    val push = remember { Animatable(0f) }
    LaunchedEffect(push) {
        snapshotFlow { pushAt.value() }.collectLatest { push.animateIfNeeded(it, GroupNudgeMotion) }
    }
    return GroupReorderMotion(shiftAnim, lift, recede, push)
}

/** 位移与缩放、淡出都在绘制阶段读，逐帧变化不触发重组。 */
private fun Modifier.groupReorderMotion(motion: GroupReorderMotion, reorderLift: (() -> Float)?): Modifier = this
    .graphicsLayer {
        val up = motion.lift.value
        val back = motion.recede.value
        val pushPx = motion.push.value * GROUP_PUSH.toPx()
        translationY = (reorderLift?.invoke() ?: motion.shift.value) + pushPx
        // 让位途中按速度轻轻收一点，停下时回到原大
        val speed = abs(motion.shift.velocity) + abs(motion.push.velocity) * GROUP_PUSH.toPx()
        val squeeze = (speed / 60_000f).coerceAtMost(0.02f)
        val s = (1f + GROUP_LIFT_SCALE * up) * (1f - GROUP_RECEDE_SCALE * back) * (1f - squeeze)
        scaleX = s
        scaleY = s
        alpha = (1f - 0.04f * up - GROUP_RECEDE_FADE * back).coerceIn(0f, 1f)
    }

/** 组标题区（含无名组随编辑态进度展开的那一截）：和本组第一排卡片同一拍弹入。 */
@Composable
private fun GroupHeaderBlock(
    group: BoardGroup,
    editing: Boolean,
    headerEditing: Boolean,
    enterIndex: Int,
    chromeProgress: () -> Float,
    onRename: (String) -> Unit,
    onAddTile: () -> Unit,
    addTileMenu: @Composable () -> Unit,
    onDeleteGroup: () -> Unit,
) {
    // 无名组的标题区常驻组合，高度按编辑态进度从 0 展开（只在布局、绘制阶段读）：
    // 进出编辑态与捏合时卡片是被平滑推开的，不是突然多出一行
    val headerReveal = if (group.title.isNotBlank()) {
        Modifier
    } else {
        Modifier
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = (GROUP_HEADER_HEIGHT.toPx() * chromeProgress().coerceIn(0f, 1f)).roundToInt()
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
            .graphicsLayer { alpha = chromeProgress().coerceIn(0f, 1f) }
    }
    // 整个标题区一次定高：标题行和下面的空分开取整，加起来会和几何表差一个像素
    Column(headerReveal.height(GROUP_HEADER_HEIGHT)) {
        // 组头和本组第一排卡片同一拍弹入（同一套缩放 + 上浮 + 淡入），不在卡片弹入时干等着
        val headerEntrance = rememberRevealProgress(
            key = group.id,
            delayMillis = groupEnterDelay(enterIndex),
            spec = BoardTileMotion,
            skip = editing || enterIndex >= GROUP_ENTER_MAX || !LocalEnterAnimations.current.peek(),
        )
        Box(
            Modifier.graphicsLayer {
                val entry = headerEntrance.value
                val s = 0.92f + 0.08f * entry
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 0.5f)
                translationY = 16.dp.toPx() * (1f - entry)
                alpha = entry.coerceIn(0f, 1f)
            },
        ) {
            GroupHeader(
                group = group,
                editing = headerEditing,
                onRename = onRename,
                onAddTile = onAddTile,
                addTileMenu = addTileMenu,
                onDeleteGroup = onDeleteGroup,
                editProgress = chromeProgress,
            )
        }
    }
}

/** 空组在编辑态里的占位：整块可点，加第一个功能。 */
@Composable
private fun EmptyGroupHint(onAddTile: () -> Unit) {
    val words = LocalUiWords.current.board
    val touch = rememberTouch(light = SpotlightPreset.OpaqueMedium1, follow = false, letGoOnScroll = true)
    Box(
        Modifier.fillMaxSize().touchable(touch).solidSurface(touch, ContinuousRoundedShape(Corners.Menu), LayerColors.button)
            .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onAddTile),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            words.addTile,
            fontSize = TextSizes.Note,
            color = DzhzTheme.colors.muted,
        )
    }
}

/** [BoardSection] 静止时的高度（px）：组头 + 「行数 × 边长 − 缝」，只取决于数据和板宽。 */
internal fun Density.groupRestHeightPx(group: BoardGroup, editProgress: Float, boardWidthPx: Int): Int {
    val gapPx = BoardTileGap.toPx()
    val rowUnit = (boardWidthPx + gapPx) / BoardGrid.COLUMNS
    val rows = BoardGrid.contentBottom(group.tiles).coerceAtLeast(1f)
    val grid = (rows * rowUnit - gapPx).roundToInt().coerceAtLeast(0)
    // 无名组的标题区随编辑态进度展开（见 BoardSection）
    val header = GROUP_HEADER_HEIGHT.toPx().let { if (group.title.isBlank()) it * editProgress.coerceIn(0f, 1f) else it }.roundToInt()
    return header + grid
}

/** 还没组合的组：按 [groupRestHeightPx] 占住同样的高度，组合进来时下方内容不挪位。 */
@Composable
internal fun BoardSectionPlaceholder(group: BoardGroup, editProgress: () -> Float) {
    Spacer(
        Modifier.fillMaxWidth().layout { measurable, constraints ->
            val height = groupRestHeightPx(group, editProgress(), constraints.maxWidth)
                .coerceIn(constraints.minHeight, constraints.maxHeight)
            val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
    )
}

/**
 * 组标题行：编辑态左侧把手（拖动上下排序，手势在 [boardDragLayer] 上）、**点组名**打开
 * 「分组设置」抽屉，右侧一个删除按钮。
 *
 * 把手只画记号、不挂手势：命中与拖动全在手势层按快照几何判定，这里不回读把手的位置。
 */
@Composable
private fun GroupHeader(
    group: BoardGroup,
    editing: Boolean,
    /** 编辑态原地改组名：打一个字回调一次。 */
    onRename: (String) -> Unit,
    onAddTile: () -> Unit,
    addTileMenu: @Composable () -> Unit,
    onDeleteGroup: () -> Unit,
    /** 编辑态进度，见 [BoardSection] 的同名参数。 */
    editProgress: () -> Float,
) {
    val dark = LocalIsDarkTheme.current
    // 压在头图上的那一组跟头图的字色；编辑态头图压暗、标题换成输入框，用回主题字色
    val ink = LocalHeadOverlap.current?.ink?.takeUnless { editing } ?: DzhzTheme.colors.ink
    val muted = DzhzTheme.colors.muted
    // 把手、按钮、命名胶囊共用的一层很淡的底：同一行里的可操作件读成一套
    val chip = ink.copy(alpha = if (dark) 0.12f else 0.06f)

    val words = LocalUiWords.current.board
    var titleFocused by remember { mutableStateOf(false) }
    // 高度固定（GROUP_HEADER_ROW）：组的总高因此是数据的纯函数，组排序的让位几何不依赖回读
    Row(
        Modifier.fillMaxWidth().height(GROUP_HEADER_ROW).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (editing) {
            // 编辑态这一行只有一条组名输入框：点一下改名，长按整行拖这一组（手势层按几何判定，正在打字也一样），「+」收在框内右端。
            // 无名组这一行常规态高度为 0，看得见时一定在编辑态里
            GroupTitleField(
                group.title, ink, muted, chip, onRename,
                onFocusChange = { titleFocused = it },
                modifier = Modifier.weight(1f),
            ) {
                Box {
                    GroupIconButton(Glyphs.Add, words.addTileHere, muted, Color.Transparent, true, onAddTile)
                    addTileMenu()
                }
            }
            // 删除不常驻：空组，或正在改这一组的名字时才出现
            AnimatedVisibility(
                visible = group.tiles.isEmpty() || titleFocused,
                enter = expandHorizontally(tween(200, easing = FastOutSlowInEasing)) + fadeIn(),
                exit = shrinkHorizontally(tween(140)) + fadeOut(tween(100)),
            ) {
                Box(Modifier.padding(start = 8.dp)) {
                    GroupIconButton(Glyphs.Close, words.removeGroup, muted, chip, true, onDeleteGroup)
                }
            }
        } else {
            Text(
                group.title,
                fontSize = TextSizes.Title,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val GROUP_BUTTON_SIZE = 30.dp

/**
 * 组标题行的添加 / 删除：一层很淡的圆底（框内的「+」不带底）、无投影。
 * 玻璃圆钮只留给顶栏那两颗，组里再用一遍，顶栏的主操作就不显眼了。
 */
@Composable
private fun GroupIconButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    fill: Color,
    /** 非编辑态时按钮仍在组合里（看不见），不接点击、不进无障碍树。 */
    enabled: Boolean,
    onClick: () -> Unit,
) {
    // 键只有文案：同一位置换成别的组时手势不重启，必须调最新的回调，否则删的是原来那一组
    val latestClick by rememberUpdatedState(onClick)
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall1, follow = false)
    Box(
        Modifier
            .size(GROUP_BUTTON_SIZE)
            .keyPress(enabled) { latestClick() }
            .touchable(touch)
            .solidSurface(touch, ContinuousCapsule, fill)
            .pointerInput(label, enabled) { if (enabled) detectTapGestures(onTap = { latestClick() }) }
            .then(if (!enabled) Modifier else Modifier.semantics(mergeDescendants = true) { role = Role.Button; onClick { latestClick(); true } }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = if (enabled) label else null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

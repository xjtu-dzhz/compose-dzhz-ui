package io.github.dzhz.ui.board

import io.github.dzhz.ui.nav.RecedingContent
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.background.OpaquePageOverWallpaper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.DisposableEffect
import io.github.dzhz.ui.adaptive.LocalBottomBarHidden
import io.github.dzhz.ui.overlay.closingInert
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.feedback.RefreshActionButton
import io.github.dzhz.ui.feedback.RefreshState
import io.github.dzhz.ui.glass.FadingBarSurface
import io.github.dzhz.ui.glass.GlassPageBackdrop
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.ProvideGlassHostTransform
import io.github.dzhz.ui.input.LocalInputProfile
import io.github.dzhz.ui.theme.TextSizes

/**
 * 主页的折叠顶栏：左侧头像（随上滑淡入放大），功能圆钮全在右上角；
 * 编辑态左边是标题，右边齿轮 + 对勾。
 *
 * 背景是渐隐的玻璃表面（[FadingBarSurface]），圆钮采样同一层。
 */
@Composable
fun BoardTopBar(
    /** 折叠进度 0（停在顶部）→ 1（刊头完全滚走）。 */
    progress: () -> Float,
    /** 状态栏高度：顶栏内容从它下面开始。 */
    topInset: Dp,
    /** 本页正文采样源（背景 + 滚动内容），交给顶栏按钮采样；null = 经典风格，实色底。 */
    pageBackdrop: GlassPageBackdrop?,
    onTapCollapsed: () -> Unit,
    /** 右上角那一排宿主按钮（搜索、通知这类）。null = 这一端没有这排按钮。 */
    actions: (@Composable () -> Unit)?,
    /** 顶栏中段的可展开搜索；null = 这一端没有。 */
    searchContent: (@Composable () -> Unit)? = null,
    /** 搜索展开态：收起头像，把中段整段让给搜索组件。 */
    searching: Boolean = false,
    /** 编辑态：左侧换成「编辑主页」，右侧换成齿轮 + 对勾。 */
    editing: Boolean = false,
    onHomeSettings: () -> Unit = {},
    onSaveEdit: () -> Unit = {},
    /** 停在顶部时左侧的问好，上滑淡出、换成头像；null = 不画。 */
    greeting: (@Composable () -> Unit)? = null,
    /** 折叠后出现在左侧的那颗头像；null = 不画。 */
    avatar: (@Composable (Modifier) -> Unit)? = null,
    /** 和 `DropRefresh` 共用的那份刷新：还在拉时头像露出来、外圈转一道环，下拉的圆钮先收起；键鼠下另放一颗刷新按钮。null = 这一端不能刷新。 */
    refresh: RefreshState? = null,
) {
    val refreshButton = refresh?.takeIf { LocalInputProfile.current.isPointer }
    if (refresh != null && avatar != null) DisposableEffect(refresh) {
        refresh.shownInBar = true
        onDispose { refresh.shownInBar = false }
    }
    // 刊头量完高度会换进度函数。折叠到底后滚动位置还在变，各图层只订阅算出的进度。
    val latestProgress by rememberUpdatedState(progress)
    val fold by remember { derivedStateOf { latestProgress() } }
    val collapsed by remember { derivedStateOf { fold > 0.5f } }
    // 搜索结果层是淡入的（见 BoardSearchLayer）：盖满之前底下还是滚过的主页，雾得留着，
    // 等它完全盖住再撤，否则展开那一两百毫秒里顶栏下面是没糊的主页。
    // 盖满后底下是实底，雾撤掉看不出来；收起时立刻恢复，淡出期间照常糊。
    val searchCover = animateFloatAsState(
        if (searching) 1f else 0f,
        tween(if (searching) SEARCH_FADE_IN_MS else SEARCH_FADE_OUT_MS),
        label = "searchCover",
    )
    val barFog by remember {
        derivedStateOf { if (searchCover.value >= 1f) 0f else (fold / 0.3f).coerceIn(0f, 1f) }
    }
    // 圆钮常驻玻璃底（不像各页那样停在顶部时只剩图标）：搜索钮自带底，铃铛等也得一样；主页叠在壁纸上，有底更好认
    FadingBarSurface(
        pageBackdrop = pageBackdrop,
        modifier = Modifier.fillMaxWidth(),
        // 停在顶部不画背景，随折叠淡入；搜索页是一张实底的新页面，顶上不留主页的雾
        backgroundAlpha = { barFog },
    ) {
        Box(Modifier.fillMaxWidth().height(topInset + BOARD_BAR_HEIGHT)) {
            // 折叠后点顶栏空白回到顶部；展开时不拦截（内容本来就在上面）
            Box(
                Modifier
                    .matchParentSize()
                    .then(
                        if (collapsed && !editing) {
                            Modifier.clickable(interactionSource = null, indication = null, onClick = onTapCollapsed)
                        } else {
                            Modifier
                        },
                    ),
            )

            // 编辑态的标题靠左，让人一眼知道现在在摆桌面
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = topInset, start = 20.dp)
                    .height(BOARD_BAR_HEIGHT),
                contentAlignment = Alignment.CenterStart,
            ) {
                AnimatedContent(editing, transitionSpec = { BarSwap }, label = "barTitle") { edit ->
                    if (edit) {
                        Text(
                            LocalUiWords.current.board.editing,
                            fontSize = TextSizes.Body,
                            fontWeight = FontWeight.SemiBold,
                            color = DzhzTheme.colors.ink,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = topInset)
                    .height(BOARD_BAR_HEIGHT)
                    // end 用 12dp：按钮自身还有 4dp 内边距，视觉右边距 = 16dp，
                    // 与玻璃顶栏（horizontalPadding 12dp + 4dp）和其他页面一致。
                    .padding(start = 20.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lift = Modifier.graphicsLayer {
                    translationY = if (greeting != null) 0f else -BUTTON_LIFT.toPx() * (1f - fold)
                }
                // 搜索展开时头像当帧让出宽度、只做淡出：搜索组件在展开第一帧记下终点，
                // 头像若边收窄边让位，终点会偏右一个头像宽，取消胶囊先溢出、动画结束再跳回
                val avatarAlpha by animateFloatAsState(
                    if (searching) 0f else 1f,
                    tween(if (searching) 140 else 200),
                    label = "boardBarAvatar",
                )
                Box(
                    lift
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(if (searching) 0 else placeable.width, placeable.height) { placeable.place(0, 0) }
                        }
                        .graphicsLayer { alpha = avatarAlpha },
                ) {
                    AnimatedContent(editing, transitionSpec = { BarSwap }, label = "barLeading") { edit ->
                        if (!edit && avatar != null) BarAvatar(
                            avatar,
                            // 停在顶部时这里是问好：头像等它淡完（折叠过半）才出来，刷新的转圈也交给网络状态那个点
                            progress = { if (greeting == null) fold else ((fold - 0.5f) * 2f).coerceIn(0f, 1f) },
                            refreshing = refresh?.refreshing == true && (greeting == null || collapsed),
                        )
                    }
                }
                if (!editing && searchContent != null) {
                    Box(Modifier.weight(1f).then(lift)) { searchContent() }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Box(lift) {
                    AnimatedContent(
                        editing,
                        transitionSpec = { GlassBarSwap },
                        contentAlignment = Alignment.CenterEnd,
                        label = "barActions",
                    ) { edit ->
                        // 缩放和透明度都交给按钮自己画（见 GlassHostTransform），节奏同 BarSwap
                        val scale = transition.animateFloat(
                            transitionSpec = {
                                if (targetState == EnterExitState.Visible) tween(220, delayMillis = 60) else tween(120)
                            },
                            label = "barActionsScale",
                        ) { if (it == EnterExitState.Visible) 1f else SWAP_SCALE }
                        val alpha = transition.animateFloat(
                            transitionSpec = {
                                if (targetState == EnterExitState.Visible) tween(200, delayMillis = 60) else tween(120)
                            },
                            label = "barActionsAlpha",
                        ) { if (it == EnterExitState.Visible) 1f else 0f }
                        ProvideGlassHostTransform(scale = { scale.value }, alpha = { alpha.value }) {
                        if (edit) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassToolbarActionButton(onClick = onHomeSettings) {
                                    Icon(
                                        Glyphs.Settings,
                                        contentDescription = LocalUiWords.current.board.settings,
                                        tint = DzhzTheme.colors.ink,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                GlassToolbarActionButton(onClick = onSaveEdit) {
                                    Icon(
                                        Glyphs.Check,
                                        contentDescription = LocalUiWords.current.board.saveLayout,
                                        tint = DzhzTheme.colors.ink,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!searching) refreshButton?.let { RefreshActionButton(it::refresh) }
                                actions?.invoke()
                            }
                        }
                        }
                    }
                }
            }

            // 只画不接触摸：触摸归滚动内容里同一位置那份透明的
            if (greeting != null && !editing && !searching && !collapsed) {
                Box(
                    Modifier
                        .padding(top = topInset, start = 20.dp, end = 20.dp)
                        // 比一栏高：往下长到头图上
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .graphicsLayer {
                            val f = (fold * 2f).coerceIn(0f, 1f)
                            alpha = 1f - f
                            translationY = -BOARD_BAR_HEIGHT.toPx() * fold
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // 停在顶部时它是正文的一部分，打开下一页跟着卡片往后退；栏上其他东西不动
                    RecedingContent { greeting() }
                }
            }
        }
    }
}


/**
 * 顶栏左侧的头像：随上滑淡入、由 0.78 放大到 1，停在顶部时看不见。
 * [refreshing] 时停在顶部也露出来，外圈转一道细环；下拉圈早早收起后，靠它知道后台还在拉。
 */
@Composable
private fun BarAvatar(avatar: @Composable (Modifier) -> Unit, progress: () -> Float, refreshing: Boolean) {
    val busy = animateFloatAsState(
        if (refreshing) 1f else 0f,
        tween(if (refreshing) 220 else 360),
        label = "boardBarBusy",
    )
    // 只在环出现和完全消失时增删动画；中间各帧由绘制和头像图层直接读取透明度。
    val showRing by remember(busy) { derivedStateOf { busy.value > 0f } }
    val ringColor = DzhzTheme.colors.accent
    // 环画在头像格子外面：这一层不能带 graphicsLayer，带了透明度会进离屏图，格子外的部分被裁掉
    Box(
        Modifier.size(28.dp).then(
            if (showRing) Modifier.busyRing(ringColor, alpha = { busy.value }) else Modifier,
        ),
    ) {
        avatar(
            Modifier.matchParentSize().graphicsLayer {
                val f = maxOf(progress(), busy.value)
                alpha = f
                scaleX = 0.78f + 0.22f * f
                scaleY = scaleX
            },
        )
    }
}

/** 头像外圈的转环：一圈淡底加一段弧。只在要显示时挂上，平时不跑无限动画。 */
@Composable
private fun Modifier.busyRing(color: Color, alpha: () -> Float): Modifier {
    val angle = rememberInfiniteTransition(label = "boardBarRing").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "boardBarRingAngle",
    )
    return drawWithCache {
        val stroke = 1.5.dp.toPx()
        val radius = size.minDimension / 2f + 2.5.dp.toPx() + stroke / 2f
        val topLeft = Offset(size.width / 2f - radius, size.height / 2f - radius)
        val arcSize = Size(radius * 2f, radius * 2f)
        val circle = Stroke(stroke)
        val arc = Stroke(stroke, cap = StrokeCap.Round)
        onDrawBehind {
            val a = alpha()
            drawCircle(color, radius, center, alpha = 0.18f * a, style = circle)
            drawArc(
                color, angle.value - 90f, 100f, useCenter = false,
                topLeft = topLeft, size = arcSize, alpha = a, style = arc,
            )
        }
    }
}

/** 顶栏在常规 / 编辑两套按钮之间切换：旧的缩小淡出，新的放大淡入。 */
private val BarSwap = ContentTransform(
    targetContentEnter = fadeIn(tween(200, delayMillis = 60)) + scaleIn(tween(220, delayMillis = 60), initialScale = SWAP_SCALE),
    initialContentExit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = SWAP_SCALE),
    sizeTransform = SizeTransform(clip = false),
)

/**
 * 同一套切换给玻璃按钮用：容器只管新旧两组的进出时序，自己不淡也不缩——缩放和透明度
 * 由按钮按宿主变换自己画（[ProvideGlassHostTransform]）。容器一淡入淡出，半透明的那一两百毫秒
 * 两颗圆钮就画进一张按容器大小的离屏图，投影被裁出矩形切边；套缩放则采样位置晚一帧。
 * 退场那组不会被立刻撤掉：它所在的 Transition 要等挂在上面的子动画（下面 `transition.animateFloat`
 * 的透明度、缩放）都走完才到 PostExit，到了才移除。
 */
private val GlassBarSwap = ContentTransform(
    targetContentEnter = EnterTransition.None,
    initialContentExit = ExitTransition.None,
    sizeTransform = SizeTransform(clip = false),
)

private const val SWAP_SCALE = 0.8f

/**
 * 搜索结果层。放在录进顶栏采样层的那一层里（顶栏糊的就是它），结果从顶栏下面开始排、能滚到顶栏下面；
 * [topPadding] 交给结果列表当顶部留白。
 */
@Composable
fun BoardSearchLayer(visible: Boolean, topPadding: Dp, content: (@Composable (topPadding: Dp) -> Unit)?) {
    if (content == null) return
    // 搜索页盖住整个主页：底栏一起收掉
    val chrome = LocalBottomBarHidden.current
    DisposableEffect(visible, chrome) {
        if (visible) chrome?.value = true
        onDispose { if (visible) chrome?.value = false }
    }
    AnimatedVisibility(visible, enter = fadeIn(tween(SEARCH_FADE_IN_MS)), exit = fadeOut(tween(SEARCH_FADE_OUT_MS))) {
      // 实底页面：里面按没有壁纸画，状态栏图标也不用白的
      OpaquePageOverWallpaper {
        Box(
            Modifier.fillMaxSize()
                .background(DzhzTheme.colors.page)
                // 淡出时仍挡住下方的卡片，旧结果也不再接收点击。
                .closingInert(visible)
                .pointerInput(Unit) {
                    // 子控件先收到按下；消费空白处的按下，避免外层主页把长按当成编辑操作。
                    awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() }
                },
        ) { content(topPadding) }
      }
    }
}

/** 搜索结果层淡入 / 淡出的时长；顶栏撤雾按同一节奏等它盖满。 */
private const val SEARCH_FADE_IN_MS = 200
private const val SEARCH_FADE_OUT_MS = 160

/** 折叠顶栏（状态栏以下）的高度，几颗圆钮在里面居中。 */
val BOARD_BAR_HEIGHT = 52.dp

/** 展开时圆钮比顶栏正中上移的距离：顶栏里圆钮上方正好留这么多，不会顶进状态栏。 */
private val BUTTON_LIFT get() = (BOARD_BAR_HEIGHT - 36.dp) / 2 - 2.dp

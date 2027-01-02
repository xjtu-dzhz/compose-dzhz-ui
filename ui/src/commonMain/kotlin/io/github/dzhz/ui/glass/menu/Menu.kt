// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.ui.semantics.selected
import io.github.dzhz.ui.controls.AppCheckbox
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.overlay.ElementSurface
import androidx.compose.ui.layout.LayoutCoordinates
import io.github.dzhz.ui.page.LocalPageVisible
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import io.github.dzhz.ui.glass.live.Checkbox
import io.github.dzhz.ui.glass.live.GlassCornerWeight
import io.github.dzhz.ui.glass.live.GlassIcon as Icon
import io.github.dzhz.ui.glass.live.GlassShape
import io.github.dzhz.ui.glass.live.GlassStateProgress
import io.github.dzhz.ui.glass.live.GlassText as Text
import io.github.dzhz.ui.glass.live.GlassTouchMotion
import io.github.dzhz.ui.glass.live.SpotlightDiagnostic
import io.github.dzhz.ui.glass.live.glassEvaluateArgb
import io.github.dzhz.ui.glass.live.glassTouchMotion
import io.github.dzhz.ui.glass.live.isGlassTouchCancelled
import io.github.dzhz.ui.glass.live.rememberGlassTouchMotion
import io.github.dzhz.ui.glass.overlay.GlassAnchorSurface
import io.github.dzhz.ui.overlay.CoverWhile
import io.github.dzhz.ui.overlay.ElementTransform
import io.github.dzhz.ui.overlay.LocalOverlayPrivacy
import io.github.dzhz.ui.overlay.OverlayHostState
import io.github.dzhz.ui.overlay.guardOverlay
import io.github.dzhz.ui.overlay.OverlayLayer
import io.github.dzhz.ui.overlay.SurfaceFrame
import io.github.dzhz.ui.overlay.rememberOverlayHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** 菜单一行多高：平时 40dp，系统字号调大、一行字放不下时跟着长高。 */
@Composable
internal fun glassMenuItemHeight(style: TextStyle = LocalGlassMenuStyle.current.itemTextStyle): Dp = with(LocalDensity.current) {
    val line = if (style.lineHeight.isSp) style.lineHeight else style.fontSize * 1.4f
    maxOf(40.dp, line.toDp() + GlassMenuItemContentVerticalPadding * 2)
}

internal val GlassMenuMinWidth = 128.dp
internal val GlassMenuMaxWidth = 280.dp
internal val GlassMenuItemStateHorizontalInset = 8.dp
private val GlassMenuItemStateVerticalInset = 1.5.dp
internal val GlassMenuItemContentHorizontalPadding = 12.dp
private val GlassMenuItemContentVerticalPadding = 8.dp
internal val GlassMenuItemIconSize = 20.dp
internal val GlassMenuItemIconSpacing = 12.dp
internal val GlassMenuContentVerticalPadding = 8.dp
private val GlassMenuHeaderTopPadding = 4.dp
private val GlassMenuDividerGap = 5.dp
private val GlassMenuDividerHeight = (GlassMenuDividerGap - GlassMenuItemStateVerticalInset) * 2f + 1.dp
private const val GlassMenuSelectedContainerAlpha = 0.12f

/**
 * COUI 菜单项数据。
 *
 * @param value 菜单项提交给业务层的值。
 * @param text 菜单项显示文本。
 * @param icon 菜单项显示图标。
 * @param selected 是否展示为当前选中项。
 * @param enabled 是否允许点击或滑动提交。
 * @param checked 独立开关的勾选状态; null 表示普通菜单项, 与 selected 的选中样式独立。
 * @param danger 删除这类: 字和图标都用警示色。
 * @param dividerBefore 手动在菜单项前添加分隔区域, 该区域不参与选中或提交。
 * @param children 二级菜单项; 非空时本项只负责展开, 不提交业务值。分隔线由子项的 dividerBefore 指定。
 */
data class GlassMenuItem<T>(
    val value: T,
    val text: String,
    val icon: ImageVector? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val checked: Boolean? = null,
    val dividerBefore: Boolean = false,
    val danger: Boolean = false,
    val children: List<GlassMenuItem<T>> = emptyList(),
)

/**
 * COUI 菜单内容。
 *
 * @param expanded 菜单是否展开。
 * @param onDismissRequest 菜单请求关闭时的回调。
 * @param items 菜单项列表。
 * @param onItemClick 菜单项被点击或滑动松手提交时的回调。
 * @param modifier 菜单容器的修饰符。
 * @param offset 菜单相对锚点的偏移量。
 * @param properties 透传给底层 Popup 的弹窗属性；按钮变形（画在根部覆盖层）时只用 dismissOnBackPress、dismissOnClickOutside。
 * @param anchor 设置行提供的触点锚点; 不提供时沿用父布局定位。
 * @param headerText 顶部提示文本, 不参与选择或提交; null 或空字符串时不显示。
 * @param headerTextAlign 顶部提示文本的对齐方式。
 * @param themeTintEnabled 是否为采样材质叠加 Material 页面背景色的色相, 默认开启。
 */
@Composable
private fun <T> GlassMenuContent(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<GlassMenuItem<T>>,
    onItemClick: (GlassMenuItem<T>) -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    properties: PopupProperties = PopupProperties(focusable = true),
    anchor: GlassMenuAnchor? = null,
    placement: GlassMenuPlacement = GlassMenuPlacement.Touch,
    /** 按钮变形时，可见边缘相对布局边缘的内缩（触控区比可见圆钮大一圈时用）。 */
    anchorInset: DpOffset = DpOffset.Zero,
    headerText: String? = null,
    headerTextAlign: TextAlign = TextAlign.Center,
    themeTintEnabled: Boolean = true,
    trigger: (@Composable () -> Unit)? = null,
) {
    require(items.all { item -> item.children.all { it.children.isEmpty() } }) {
        "Menu 只支持两级菜单"
    }
    // 菜单所在的页面被切走（换了底栏页、被别的页盖住）：菜单连同它的动画状态整个移出组合，不演收起。
    // 菜单画在 应用根部的覆盖层（或 Popup 窗口）里，页面走了它不会跟着走；留着演完收起，
    // 就是一块按钮大小的东西挂在别的页面上。移出组合后覆盖层那一层随之撤掉，
    // 按钮也立刻放回来（CoverWhile 离开组合即交还），页面回来时是干净的
    if (!LocalPageVisible.current.value) {
        if (expanded) LaunchedEffect(Unit) { onDismissRequest() }
        return
    }
    if (items.any { it.children.isNotEmpty() }) {
        GlassMenuWithSubMenu(
            expanded, onDismissRequest, items, onItemClick, modifier, offset, properties,
            anchor, placement, anchorInset, headerText, headerTextAlign, themeTintEnabled, trigger,
        )
        return
    }
    val scope = rememberCoroutineScope()
    val selection = remember { GlassMenuSelection(scope) }
    val effectivePlacement = resolveGlassMenuPlacement(placement, anchor)
    val motion = rememberGlassMenuMotion(expanded, morph = effectivePlacement == GlassMenuPlacement.FromElement)
    val touchMotion = rememberGlassTouchMotion(expanded)
    val menuShape = LocalGlassMenuStyle.current.shape
    val menuBackdrop = LocalGlassMenuBackdrop.current
    val material = if (menuBackdrop != null && (expanded || motion.visible)) {
        glassMenuMaterial(menuBackdrop, menuShape, expanded, motion, touchMotion, themeTintEnabled)
    } else {
        GlassMenuMaterial()
    }

    fun dismissMenu() {
        if (!expanded) return
        selection.pressedIndex.value = null
        onDismissRequest()
    }

    GlassMenuPopup(
        expanded = expanded,
        motion = motion,
        touchMotion = touchMotion,
        anchor = anchor,
        placement = effectivePlacement,
        anchorInset = anchorInset,
        onDismissRequest = ::dismissMenu,
        offset = offset,
        shape = menuShape,
        containerColor = if (menuBackdrop != null) Color.Transparent else LocalGlassMenuStyle.current.colors.container,
        modifier = modifier.then(material.drawing).then(material.input)
            .widthIn(min = GlassMenuMinWidth, max = GlassMenuMaxWidth),
        properties = properties,
        trigger = trigger,
    ) { scrollState ->
        GlassMenuList(items = items, expanded = expanded, onItemClick = onItemClick,
            selection = selection, scrollState = scrollState, headerText = headerText, headerTextAlign = headerTextAlign)
    }
}

/**
 * 手指按在别处、滑到菜单上选：长按一条弹出菜单时手指还在那一条上，事件不会送到菜单这边，
 * 由那一条把窗口坐标转过来（见 `PreviewMenu`）。只认一级菜单。
 */
internal class GlassMenuSlide {
    var onMove: ((Offset) -> Unit)? = null
    var onRelease: ((cancelled: Boolean) -> Unit)? = null
}

internal val LocalGlassMenuSlide = androidx.compose.runtime.compositionLocalOf<GlassMenuSlide?> { null }

internal class GlassMenuSelection(private val scope: CoroutineScope) {
    val pressedIndex = mutableStateOf<Int?>(null)
    val pressedIndicatorIndex = mutableStateOf<Int?>(null)
    val pressedIndicatorSession = mutableIntStateOf(0)
    var pressedIndicatorProgress by mutableStateOf(GlassStateProgress(scope))
    var pressHandoff by mutableStateOf(false)

    fun restartIndicator() {
        pressedIndicatorProgress.dispose()
        pressedIndicatorProgress = GlassStateProgress(scope)
        pressHandoff = false
        pressedIndicatorSession.intValue++
    }

    fun handoffPress(progress: Float) {
        pressedIndicatorProgress.dispose()
        pressedIndex.value = null
        pressedIndicatorIndex.value = 0
        pressedIndicatorProgress = GlassStateProgress(scope, progress)
        pressHandoff = true
        pressedIndicatorSession.intValue++
    }

    fun clear() {
        pressedIndicatorProgress.dispose()
        pressedIndex.value = null
        pressedIndicatorIndex.value = null
    }
}

@Composable
internal fun <T> GlassMenuList(
    modifier: Modifier = Modifier,
    items: List<GlassMenuItem<T>>,
    expanded: Boolean,
    onItemClick: (GlassMenuItem<T>) -> Unit,
    selection: GlassMenuSelection,
    scrollState: ScrollState,
    headerText: String? = null,
    headerTextAlign: TextAlign = TextAlign.Center,
    panel: GlassMenuPanel<T>? = null,
    onSubMenuHeaderClick: (() -> Unit)? = null,
    focusIndex: Int? = null,
    /** 第几行的箭头弯下去了几成（0 = 朝右）；绘制阶段读。 */
    subMenuFold: (Int) -> Float = { 0f },
) {
    var pressedIndex by selection.pressedIndex
    var pressedIndicatorIndex by selection.pressedIndicatorIndex
    val pressedIndicatorSession by selection.pressedIndicatorSession
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    // 每一项里装着点击动作，外面一重组就是新的一份：手势用时现取，不因此重来
    val rows by rememberUpdatedState(items)
    val touchExploring = rememberTouchExploration()
    val hapticFeedback = LocalHapticFeedback.current
    var measuredHeaderHeightPx by remember { mutableStateOf(0) }
    val headerHeightPx = if (headerText.isNullOrEmpty()) 0 else measuredHeaderHeightPx
    val density = LocalDensity.current
    val itemHeightPx = with(density) { glassMenuItemHeight().roundToPx() }
    val dividerHeightPx = with(density) { GlassMenuDividerHeight.roundToPx() }
    val contentPaddingPx = with(density) { GlassMenuContentVerticalPadding.roundToPx() }
    var nextItemTopPx = 0
    val itemTopsPx = items.map { item ->
        if (item.dividerBefore) nextItemTopPx += dividerHeightPx
        val top = nextItemTopPx
        nextItemTopPx += itemHeightPx
        top
    }
    panel?.items = items
    panel?.itemTops = itemTopsPx
    panel?.headerHeight = headerHeightPx
    panel?.itemHeight = itemHeightPx
    val slide = LocalGlassMenuSlide.current?.takeIf { panel == null }
    val slideContent = remember { arrayOfNulls<LayoutCoordinates>(1) }
    if (slide != null) {
        SideEffect {
            slide.onMove = onMove@{ position ->
                val local = slideContent[0]?.takeIf { it.isAttached }?.windowToLocal(position) ?: return@onMove
                val inside = local.x >= 0f && local.x < slideContent[0]!!.size.width
                val index = itemTopsPx.indexOfFirst { local.y - headerHeightPx >= it && local.y - headerHeightPx < it + itemHeightPx }
                    .takeIf { expanded && inside && it >= 0 && items[it].enabled }
                if (index == pressedIndex) return@onMove
                if (index != null) {
                    if (pressedIndex == null) selection.restartIndicator()
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    pressedIndicatorIndex = index
                }
                pressedIndex = index
            }
            slide.onRelease = { cancelled ->
                val index = pressedIndex
                pressedIndex = null
                if (!cancelled && expanded && index != null) items.getOrNull(index)?.let(currentOnItemClick)
            }
        }
        DisposableEffect(slide) { onDispose { slide.onMove = null; slide.onRelease = null } }
    }
    Column(
        modifier = modifier.then(if (expanded && panel == null) {
            Modifier.pointerInput(expanded, items.size, itemHeightPx, dividerHeightPx, itemTopsPx, headerHeightPx, contentPaddingPx, hapticFeedback, touchExploring) {
                fun itemIndexAtY(positionY: Float): Int? {
                    return itemTopsPx.indexOfFirst { top ->
                        positionY >= top && positionY < top + itemHeightPx
                    }.takeIf { it >= 0 }
                }

                fun enabledItemIndexAt(position: Offset): Int? {
                    if (position.x < 0f || position.x >= size.width) return null
                    return itemIndexAtY(position.y - contentPaddingPx - headerHeightPx)?.takeIf { rows[it].enabled }
                }

                fun isNonSelectableContentAt(position: Offset): Boolean {
                    if (position.x < 0f || position.x >= size.width) return false
                    val contentY = position.y - contentPaddingPx
                    if (contentY < 0f) return false
                    if (contentY < headerHeightPx) return true
                    val itemY = contentY - headerHeightPx
                    return rows.indices.any { index ->
                        rows[index].dividerBefore &&
                            itemY >= itemTopsPx[index] - dividerHeightPx && itemY < itemTopsPx[index]
                    }
                }

                try {
                    awaitPointerEventScope {
                        while (true) {
                            // 对应 COUI dispatchTouchEvent 在 super 前记录 DOWN, 外层滚动条仍优先消费。
                            val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                            if (downEvent.changes.count { it.pressed } != 1) continue
                            val down = downEvent.changes
                                .firstOrNull { it.pressed && !it.previousPressed && !it.isConsumed }
                                ?: continue
                            if (scrollState.isScrollInProgress ||
                                touchExploring()
                            ) continue
                            val canSlideSelect = scrollState.maxValue == 0
                            var pendingIndex = enabledItemIndexAt(down.position)
                            val initialIndex = pendingIndex
                            var movedBetweenItems = false
                            if (pendingIndex != null) selection.restartIndicator()
                            pressedIndex = pendingIndex
                            pendingIndex?.let { pressedIndicatorIndex = it }
                            var pointerPressed = true
                            while (pointerPressed) {
                                val event = awaitPointerEvent()
                                if (event.isGlassTouchCancelled() || event.changes.count { it.pressed } > 1 ||
                                    touchExploring()
                                ) {
                                    event.changes.forEach { it.consume() }
                                    pendingIndex = null
                                    break
                                }
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    if (change == null) pendingIndex = null
                                    pointerPressed = false
                                } else if (!canSlideSelect) {
                                    // 厂商可滚动菜单超过 touch slop 后交给滚动, 不切换滑选项。
                                    if (scrollState.isScrollInProgress ||
                                        kotlin.math.abs(change.position.y - down.position.y) > viewConfiguration.touchSlop
                                    ) {
                                        pendingIndex = null
                                        break
                                    }
                                } else {
                                    val nextIndex = enabledItemIndexAt(change.position)
                                    if (isNonSelectableContentAt(change.position)) {
                                        // COUI 的提示与分隔区域不切换目标, 也不让共享遮罩退场。
                                        if (pendingIndex != null) movedBetweenItems = true
                                    } else if (nextIndex == null) {
                                        movedBetweenItems = true
                                        pendingIndex = null
                                        pressedIndex = null
                                    } else if (nextIndex != pendingIndex) {
                                        if (pendingIndex == null) selection.restartIndicator()
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pendingIndex = nextIndex
                                        pressedIndex = nextIndex
                                        pressedIndicatorIndex = nextIndex
                                        if (nextIndex != initialIndex) movedBetweenItems = true
                                    }
                                    // 对应厂商 cancelLastItemSelect, 防止原项点击与滑选各提交一次。
                                    if (movedBetweenItems || pendingIndex == null) change.consume()
                                }
                            }
                            if (movedBetweenItems) {
                                pendingIndex?.let { index -> currentOnItemClick(rows[index]) }
                            }
                            pressedIndex = null
                        }
                    }
                } finally {
                    // 列表更新或修饰符移除也会取消协程, 此时不能保留旧项遮罩。
                    pressedIndex = null
                    pressedIndicatorIndex = null
                }
            }
        } else {
            Modifier
        })
            // 留白须在 DOWN 命中范围内; 内容坐标仍以留白内侧为原点, 并随列表滚动。
            .padding(vertical = GlassMenuContentVerticalPadding)
            .onGloballyPositioned { panel?.contentCoordinates = it; slideContent[0] = it },
    ) {
        if (!headerText.isNullOrEmpty()) {
            GlassMenuHeader(
                modifier = Modifier.onSizeChanged { measuredHeaderHeightPx = it.height },
                text = headerText,
                textAlign = headerTextAlign,
            )
        }
        Box {
            key(pressedIndicatorSession) {
                GlassMenuPressedIndicator(
                    itemTop = pressedIndicatorIndex?.let { index ->
                        itemTopsPx.getOrNull(index)?.let { with(density) { it.toDp() } }
                    },
                    visible = pressedIndex != null,
                    progress = selection.pressedIndicatorProgress,
                    pressHandoff = selection.pressHandoff,
                    onFadeOutFinished = {
                        if (pressedIndex == null) pressedIndicatorIndex = null
                    }
                )
            }
            Column {
                items.forEachIndexed { index, item ->
                    // 子菜单标题下面那条线从箭头底下长出来
                    if (item.dividerBefore) GlassMenuDivider()
                    val headerClick = if (index == 0) onSubMenuHeaderClick else null
                    GlassMenuRow(
                        modifier = Modifier.menuRowFocus(expanded && index == focusIndex).then(
                            if (panel == null || item.children.isEmpty()) Modifier else Modifier.onFocusChanged {
                                if (it.hasFocus) panel.focusedRow = index
                                else if (panel.focusedRow == index) panel.focusedRow = null
                            },
                        ),
                        item = item,
                        fold = { subMenuFold(index) },
                        sharedMaskVisible = pressedIndicatorIndex != null,
                        onClick = if (!item.enabled || (!expanded && headerClick == null)) null else {
                            {
                                pressedIndex = null
                                if (headerClick != null) headerClick() else onItemClick(item)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassMenuHeader(modifier: Modifier = Modifier, text: String, textAlign: TextAlign) {
    val dark = LocalGlassMenuStyle.current.isDark
    val horizontalPadding = GlassMenuItemStateHorizontalInset + GlassMenuItemContentHorizontalPadding
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                top = GlassMenuHeaderTopPadding,
                end = horizontalPadding,
                bottom = GlassMenuItemContentVerticalPadding,
            ),
        style = LocalGlassMenuStyle.current.headerTextStyle,
        color = Color(if (dark) 0x8AFFFFFF else 0x8A000000),
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 按钮变形（[GlassMenuPlacement.FromElement]）只在和按钮同一个窗口的根部覆盖层里做；
 * 没有锚点、或这个窗口没有覆盖层宿主（对话框、底部弹窗里）时退回从触点弹出。
 */
@Composable
internal fun resolveGlassMenuPlacement(placement: GlassMenuPlacement, anchor: GlassMenuAnchor?): GlassMenuPlacement {
    if (placement != GlassMenuPlacement.FromElement) return placement
    val host = rememberOverlayHost()
    return if (anchor != null && host != null) GlassMenuPlacement.FromElement else GlassMenuPlacement.Touch
}

/**
 * 菜单的容器。菜单本身（面板、材质、投影、子菜单）在各条路径上完全相同：
 *
 * - 从触点弹出（[GlassMenuPlacement.Touch]）：与 COUI 一致, 菜单在一块「可用区域」里独立定位和变换。
 *   有同窗口的覆盖层宿主时这块区域是根部覆盖层里摆在窗口可见区域上的一个盒子（[glassMenuVisibleFrame]），
 *   和页面同一个窗口、同一帧上屏；定位照 Popup 的入参自己算（[GlassMenuMotionPositionProvider.placeInLayer]），
 *   触点、父布局、可见区域、弹出路径与弹簧和 Popup 路径逐项一致。没有宿主（对话框、底部弹窗里）时这块区域是
 *   一个容纳整个可用区域的 Popup 窗口。
 * - 按钮变成菜单（[GlassMenuPlacement.FromElement]）：画在和按钮**同一个窗口**的根部覆盖层里（OverlayLayer）。
 *   Popup 是另一个窗口，和主窗口不在同一帧上屏，按钮和面板交接时总有一两帧两份叠着（投影加重）或一份都没有；
 *   同一个窗口里，「按钮藏」和「覆盖层画」读同一份状态（[GlassMenuMotion.coversElement]），同一帧切换。
 *   按钮那一端由覆盖层照按钮交出来的外观画（GlassAnchorSurface：同采样源、同材质、同投影、同图标、
 *   同按压形变），和按钮逐像素一样，所以整段变形只有打开、收起落定两次硬切，不需要任何交叉淡化。
 *   覆盖层宿主在窗口采样源之外，菜单采样时采不到自己。
 */
@Composable
internal fun GlassMenuPopup(
    expanded: Boolean,
    motion: GlassMenuMotion,
    touchMotion: GlassTouchMotion,
    anchor: GlassMenuAnchor?,
    placement: GlassMenuPlacement = GlassMenuPlacement.Touch,
    anchorInset: DpOffset = DpOffset.Zero,
    onDismissRequest: () -> Unit,
    offset: DpOffset,
    shape: Shape,
    containerColor: Color,
    modifier: Modifier,
    properties: PopupProperties,
    rootModifier: Modifier = Modifier,
    touchInputOnRoot: Boolean = false,
    mainTransition: Modifier = Modifier,
    transitionProgress: (() -> Float)? = null,
    onPositioned: (GlassMenuMotionPositionProvider) -> Unit = {},
    overlay: @Composable BoxScope.(GlassMenuMotionPositionProvider) -> Unit = {},
    onOutsideRequest: (Offset) -> Unit = { onDismissRequest() },
    scrollState: ScrollState = rememberScrollState(),
    scrollBar: GlassMenuScrollBar = remember(scrollState) { GlassMenuScrollBar(scrollState) },
    scrollEnabled: Boolean = true,
    /** 按钮变形时按钮里的图标：由面板带着走，在小面板上和内容交接。 */
    trigger: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.(ScrollState) -> Unit,
) {
    LaunchedEffect(expanded, scrollState) {
        if (expanded) {
            scrollState.stopScroll(MutatePriority.PreventUserInput)
            scrollState.scrollTo(0)
        }
    }
    // 同窗口的覆盖层宿主：有就画在覆盖层里（从触点弹出也一样），没有（对话框、底部弹窗里）才用 Popup 窗口
    val host = rememberOverlayHost()
    val inWindow = host != null
    // 按钮变形只走覆盖层（resolveGlassMenuPlacement 已确认有宿主和锚点）
    val morphInWindow = inWindow && placement == GlassMenuPlacement.FromElement && motion.morph && anchor != null
    val element = anchor?.element
    val anchorSurface = if (morphInWindow) element?.appearance as? ElementSurface else null
    if (morphInWindow && element != null) {
        // 覆盖层替按钮画着的这段时间按钮藏起来；离开组合（收起演完、页面被切走）立即交还
        element.CoverWhile { motion.coversElement }
        val landing = rememberCoroutineScope()
        SideEffect {
            // 换回真按钮的同一帧就得画在交接时的位置上，不能等下一次派发
            motion.onLanded = { offset, velocity ->
                landing.launch(start = CoroutineStart.UNDISPATCHED) { element.land(offset, velocity) }
            }
            motion.anchorTransform = anchorSurface?.transform ?: IdentityAnchorTransform
            motion.hasAnchorSurface = anchorSurface != null
        }
    }
    if (!expanded && !motion.visible) return
    val shadow = rememberGlassMenuShadow(shape, motion, touchMotion, transitionProgress)

    val density = LocalDensity.current
    val materialPositionProvider = remember(offset, density) { GlassMenuPositionProvider(offset, density) }
    val touchOffsetY = with(LocalDensity.current) { offset.y.roundToPx() }
    val marginPx = with(density) { 8.dp.roundToPx() }
    val insetX = with(density) { anchorInset.x.roundToPx() }
    val insetY = with(density) { anchorInset.y.roundToPx() }
    val positionProvider = remember(
        materialPositionProvider, motion, anchor, touchOffsetY, placement, marginPx, insetX, insetY,
    ) {
        GlassMenuMotionPositionProvider(
            materialPositionProvider, motion,
            anchorPosition = { anchor?.positionInWindow },
            visibleWindowBounds = { anchor?.visibleWindowBounds },
            touchOffsetY = touchOffsetY,
            elementBounds = { anchor?.boundsInWindow },
            placement = placement,
            horizontalMarginPx = marginPx,
            elementInsetX = insetX,
            elementInsetY = insetY,
            elementSurfaceBounds = { element?.takeIf { it.appearance is ElementSurface }?.surfaceBoundsInWindow },
        )
    }
    val currentOnOutsideRequest by rememberUpdatedState(onOutsideRequest)
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val hostWindow = rememberGlassHostWindow()
    val layoutDirection = LocalLayoutDirection.current
    val menuStyle = LocalGlassMenuStyle.current
    val morphWeight = (menuStyle.shape as? GlassShape)?.cornerWeight ?: GlassCornerWeight
    val outsideEnabled = expanded && properties.dismissOnClickOutside
    if (inWindow && !morphInWindow) {
        // Popup 的定位入参里有它在调用处的父布局矩形（键盘、无障碍点击没有触点时菜单按它摆）。
        // 覆盖层没有这个回调：和 Popup 自己一样，在调用处放一个零尺寸探针读父布局
        Spacer(Modifier.onGloballyPositioned { positionProvider.parentCoordinates = it.parentLayoutCoordinates })
    }
    val body: @Composable BoxScope.() -> Unit = {
        // 背景是菜单的兄弟节点, 仅菜单外的按下命中它, 不截获菜单拖动。
        // 覆盖层和页面在同一个窗口：这一下按住要吃掉，不能再落到下面的页面上（Popup 窗口原本就会吃掉）。
        Spacer(
            Modifier.matchParentSize().then(if (!outsideEnabled) Modifier else Modifier.pointerInput(inWindow) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.firstOrNull { it.pressed && !it.previousPressed }
                            ?.let { currentOnOutsideRequest(it.position) }
                        if (inWindow) event.changes.forEach { it.consume() }
                    }
                }
            }),
        )
        Box(
            Modifier
                .absoluteOffset {
                    // 覆盖层没有 Popup 的定位回调：摆放时自己算（元素 / 触点所在的行滚动、顶栏折叠时跟着重摆）
                    when {
                        morphInWindow -> positionProvider.placeFromElement() ?: positionProvider.menuPosition
                        inWindow -> positionProvider.placeInLayer(layoutDirection) ?: positionProvider.menuPosition
                        else -> positionProvider.menuPosition
                    }
                }
                .onSizeChanged { positionProvider.menuSize = it }
                .then(shadow.drawing),
        ) {
            Column(
                modifier = Modifier
                    .graphicsLayer {
                        val frame = motion.frame
                        scaleX = frame.scale * touchMotion.scaleX.value
                        scaleY = frame.scaleY * touchMotion.scaleY.value
                        translationX = frame.translation.x + touchMotion.translationX.value
                        translationY = frame.translation.y + touchMotion.translationY.value
                        alpha = frame.alpha
                        transformOrigin = TransformOrigin.Center
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        // 按钮变形：外框裁到此刻的轮廓
                        val morph = motion.mainMorphFrame
                        clip = morph != null
                        this.shape = if (morph != null) {
                            GlassMenuMorphShape(morph, menuStyle.resolvedRadius.toPx(), morphWeight)
                        } else RectangleShape
                    }
                    .then(mainTransition)
                    .then(shadow.surface)
                    .then(if (!touchInputOnRoot) Modifier.glassTouchMotion(touchMotion, expanded) else Modifier)
                    .menuGestureExclusion(properties)
                    .background(containerColor, shape)
                    .clip(shape)
                    .then(modifier)
                    .glassMenuContentLook(motion)
                    .width(IntrinsicSize.Max)
                    .then(glassMenuScrollBar(scrollBar, expanded, scrollEnabled,
                        dark = LocalGlassMenuStyle.current.isDark,
                        contentPadding = GlassMenuContentVerticalPadding))
                    .verticalScroll(scrollState, enabled = scrollEnabled)
                    .semantics { isTraversalGroup = true },
                content = { content(scrollState) },
            )
        }
        // 按钮那一端：照按钮交出来的外观画一份按钮（投影、材质、跟手光），面板长开时淡去
        if (anchorSurface != null) GlassMenuMorphFace(motion, anchorSurface)
        if (motion.morph) GlassMenuMorphIcon(motion, anchorSurface, trigger)
        overlay(positionProvider)
    }
    if (host != null) {
        // 从触点弹出时菜单根只占窗口可见区域：可见区域外（状态栏、导航栏、输入法那一块）的按下落到覆盖层的
        // 外部点击上，换成菜单根的坐标再交给同一个处理（子菜单据此判断按的是不是面板）
        val outsideOfRoot = remember(positionProvider, host) {
            { point: Offset ->
                val origin = positionProvider.popupOriginInHostWindow
                val rootOffset = if (origin == null) Offset.Zero else Offset(origin.x.toFloat(), origin.y.toFloat()) - host.originInWindow
                currentOnOutsideRequest(point - rootOffset)
            }
        }
        val safeDrawing = WindowInsets.safeDrawing
        OverlayLayer(
            interactive = expanded,
            onOutsideTap = if (outsideEnabled) outsideOfRoot else null,
            onBack = if (properties.dismissOnBackPress) ({ currentOnDismissRequest() }) else null,
            backGesture = motion.back,
        ) {
            motion.back.Answer(expanded)
            Box(
                modifier = (if (morphInWindow) Modifier.fillMaxSize() else Modifier.glassMenuVisibleFrame(hostWindow, host, safeDrawing))
                    // 按钮变形只在「激活」期画：打开前（还在定位）不画，收起落定的同一帧停画——和按钮藏 / 显读同一份状态。
                    // 从触点弹出没有要交接的元素，一直画（打开前透明度弹簧还在 0）
                    .graphicsLayer { alpha = if (!morphInWindow || motion.coversElement) 1f else 0f }
                    .onGloballyPositioned { coordinates ->
                        positionProvider.popupOriginInHostWindow = coordinates.positionInWindow().round()
                        positionProvider.hostSize = coordinates.size
                        onPositioned(positionProvider)
                    }.then(rootModifier),
                contentAlignment = AbsoluteAlignment.TopLeft,
                content = body,
            )
        }
        return
    }
    val privacy = LocalOverlayPrivacy.current
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = properties.withMenuInput(expanded),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().guardOverlay(privacy).onGloballyPositioned { coordinates ->
                positionProvider.popupOriginInHostWindow = hostWindow.originOf(coordinates)
                onPositioned(positionProvider)
            }.then(rootModifier),
            contentAlignment = AbsoluteAlignment.TopLeft,
            content = body,
        )
    }
}

private val IdentityAnchorTransform: () -> ElementTransform = { ElementTransform.Identity }

/**
 * 从触点弹出时覆盖层里的菜单根：摆在窗口的可见区域上（扣掉系统栏、输入法），占的正是 Popup 窗口占的那块。
 * 菜单的最大尺寸、Popup 的 windowSize、子菜单的上下边界都按这块区域算，和 Popup 路径一致。
 * 拿不到可见区域时铺满覆盖层。
 *
 * 可见区域是向视图查询的、不是状态：顺带读一下 [insets]（状态），输入法弹出 / 收起、系统栏变化时跟着重新量。
 */
private fun Modifier.glassMenuVisibleFrame(window: GlassHostWindow, host: OverlayHostState, insets: WindowInsets): Modifier =
    layout { measurable, constraints ->
        insets.getTop(this)
        insets.getBottom(this)
        insets.getLeft(this, layoutDirection)
        insets.getRight(this, layoutDirection)
        if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) {
            val placeable = measurable.measure(constraints)
            return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        val frame = window.visibleFrame
        if (frame == null) {
            val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight))
            return@layout layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
        }
        val width = frame.width.coerceIn(0, constraints.maxWidth)
        val height = frame.height.coerceIn(0, constraints.maxHeight)
        val placeable = measurable.measure(Constraints.fixed(width, height))
        layout(constraints.maxWidth, constraints.maxHeight) {
            // 宿主左上角的窗口坐标在摆放时读：宿主挪了跟着重摆
            val origin = host.originInWindow.round()
            placeable.place(
                (frame.left - origin.x).coerceIn(0, constraints.maxWidth - width),
                (frame.top - origin.y).coerceIn(0, constraints.maxHeight - height),
            )
        }
    }

/** 按钮那一端的按钮外观：尺寸进度 0 时就是按钮本身，长到 [MorphAnchorFaceFade] 时淡完、只剩菜单。 */
@Composable
private fun GlassMenuMorphFace(motion: GlassMenuMotion, surface: ElementSurface) {
    val bounds = motion.morphBounds ?: return
    surface.Surface(bounds.start.size) {
        motion.morphFrame?.let { SurfaceFrame(it.rect, it.faceAlpha) }
    }
}

/** 菜单里的内容：面板长开的途中由糊变清，收起时先糊再退。从按钮变出来、从触点弹出来是同一套（[GlassMenuMotion.contentLook]）。 */
internal fun Modifier.glassMenuContentLook(motion: GlassMenuMotion, active: () -> Boolean = { true }): Modifier = graphicsLayer {
    if (!active()) return@graphicsLayer
    val (seen, soft) = motion.contentLook
    alpha = seen
    val blur = MorphContentBlur.toPx() * soft
    renderEffect = if (blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
}

private val MorphIconOutsets = LayerOutsets(all = MorphContentBlur * 2)

/**
 * 按钮的图标：跟着面板走，在小面板上和内容交接。
 * 按钮交出了外观时用它的内容拷贝，按按钮表面的尺寸排版、跟着按钮的按压缩放，落在按钮上时和按钮里的图标重合；
 * 没交时退回调用方给的 [icon]。
 */
@Composable
private fun GlassMenuMorphIcon(motion: GlassMenuMotion, surface: ElementSurface?, icon: (@Composable () -> Unit)?) {
    val content = surface?.content ?: icon ?: return
    val start = motion.morphBounds?.start
    val density = LocalDensity.current
    val sizing = if (surface != null && start != null) {
        with(density) { Modifier.size(start.width.toDp(), start.height.toDp()) }
    } else Modifier
    Box(
        Modifier
            .clearAndSetSemantics {}
            .then(sizing)
            .graphicsLayer {
                val morph = motion.morphFrame
                alpha = morph?.iconAlpha ?: 0f
                val blur = MorphContentBlur.toPx() * (1f - alpha)
                renderEffect = if (blur > 0.5f && alpha > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
                // 糊开的部分比图标大，不留余量会被切成方的
                outsets = MorphIconOutsets
                if (morph != null) {
                    translationX = morph.rect.center.x - size.width / 2f
                    translationY = morph.rect.center.y - size.height / 2f
                    scaleX = morph.iconScaleX
                    scaleY = morph.iconScaleY
                }
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * 按钮变形中的面板轮廓：屏幕上是此刻的圆角矩形，圆角和圆角形状从按钮的正圆过渡到菜单的，
 * 再换回面板自身（缩放前）的坐标。
 */
internal class GlassMenuMorphShape(
    private val frame: GlassMenuMorphFrame,
    private val endRadius: Float,
    private val endWeight: Float,
    /** 变形的那一块在图层里的左上角（缩放前）。 */
    private val at: Offset = Offset.Zero,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = frame.radius(endRadius) / density.density
        val weight = lerp(2f, endWeight, frame.sizeProgress).coerceAtLeast(2f)
        val path = Path()
        path.addOutline(GlassShape(radius.dp, weight).createOutline(frame.rect.size, layoutDirection, density))
        path.transform(Matrix().apply { scale(1f / frame.scaleX, 1f / frame.scaleY) })
        if (at != Offset.Zero) path.translate(at)
        return Outline.Generic(path)
    }
}

/**
 * 绘制滑动预选框，使预选切换时只移动同一个状态层。
 *
 * @param itemTop 当前预选项的顶部位置, 包含分隔区域高度; null 时不绘制。
 * @param visible 是否显示预选框，用于按下和松手时的淡入淡出。
 * @param onFadeOutFinished 淡出完成后清理保留的绘制位置。
 */
@Composable
private fun GlassMenuPressedIndicator(
    itemTop: Dp?,
    visible: Boolean,
    progress: GlassStateProgress,
    pressHandoff: Boolean,
    onFadeOutFinished: () -> Unit
) {
    if (itemTop == null) {
        return
    }
    val dark = LocalGlassMenuStyle.current.isDark
    // COUITouchRecyclerView 的共享遮罩以 hover 色作为按压终色。
    val maskColor = if (dark) 0x26FFFFFF else 0x14000000
    val currentOnFadeOutFinished by rememberUpdatedState(onFadeOutFinished)
    DisposableEffect(progress) { onDispose { progress.dispose() } }
    LaunchedEffect(visible, progress, pressHandoff) {
        // animateToProgressFrom 交接的预选框直接淡出，不补短按最低进度。
        progress.setActive(visible, minimumPress = !pressHandoff, onHidden = { currentOnFadeOutFinished() })
    }
    val offsetY by animateDpAsState(
        targetValue = itemTop,
        // COUI TouchRecyclerView 的垂直菜单使用 response=0.15, bounce=0。
        animationSpec = spring(dampingRatio = 1f, stiffness = 1754.5962f),
        label = "glassMenuPressedIndicatorOffsetY",
    )

    Box(
        modifier = Modifier
            .offset { IntOffset(0, offsetY.roundToPx()) }
            .padding(horizontal = GlassMenuItemStateHorizontalInset)
            .fillMaxWidth()
            .height(glassMenuItemHeight())
            .clip(LocalGlassMenuStyle.current.itemShape)
            .drawBehind {
                drawRect(Color(glassEvaluateArgb(progress.value.coerceIn(0f, 1f), 0, maskColor)))
            }
    )
}

/** 键盘打开子菜单时转到子菜单，返回时只把焦点交还给仍在组合里的触发行。 */
@Composable
internal fun Modifier.menuRowFocus(request: Boolean): Modifier {
    if (!request) return this
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    return focusRequester(focus)
}

@Composable
private fun <T> GlassMenuRow(
    modifier: Modifier,
    item: GlassMenuItem<T>,
    sharedMaskVisible: Boolean,
    fold: () -> Float = { 0f },
    onClick: (() -> Unit)?
) {
    val clickInteractionSource = remember { MutableInteractionSource() }
    val selectedColor = LocalGlassMenuStyle.current.colors.primary
    val onSurfaceColor = LocalGlassMenuStyle.current.colors.onSurface
    val textColor = when {
        !item.enabled -> onSurfaceColor.copy(alpha = 0.38f)
        item.danger -> DzhzTheme.colors.danger
        item.selected -> selectedColor
        else -> onSurfaceColor
    }
    val rowModifier = modifier
        .fillMaxWidth()
        .height(glassMenuItemHeight())
        .padding(horizontal = GlassMenuItemStateHorizontalInset, vertical = GlassMenuItemStateVerticalInset)
        .clip(LocalGlassMenuStyle.current.itemShape)
        .then(
            if (item.selected) {
                Modifier.background(selectedColor.copy(alpha = GlassMenuSelectedContainerAlpha))
            } else {
                Modifier
            }
        )
        .then(glassMenuItemMask(clickInteractionSource, item.enabled && onClick != null, sharedMaskVisible,
            dark = LocalGlassMenuStyle.current.isDark))
        .then(
            if (item.checked != null) {
                Modifier.toggleable(
                    value = item.checked,
                    enabled = item.enabled && onClick != null,
                    role = Role.Checkbox,
                    interactionSource = clickInteractionSource,
                    indication = null,
                    onValueChange = { onClick?.invoke() }
                )
            } else if (onClick != null) {
                Modifier.clickable(
                    enabled = item.enabled,
                    interactionSource = clickInteractionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                ).semantics { if (item.selected) selected = true }
            } else {
                Modifier
            }
        )
        .padding(
            horizontal = GlassMenuItemContentHorizontalPadding,
            // 状态层内缩计入行内边距, 保持内容可用高度。
            vertical = GlassMenuItemContentVerticalPadding - GlassMenuItemStateVerticalInset
        )

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        item.checked?.let { checked ->
            AppCheckbox(checked, null, enabled = item.enabled)
            Spacer(modifier = Modifier.width(GlassMenuItemIconSpacing))
        }
        item.icon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(GlassMenuItemIconSize),
                tint = textColor
            )
            Spacer(modifier = Modifier.width(GlassMenuItemIconSpacing))
        }
        Text(
            text = item.text,
            modifier = Modifier.weight(1f),
            style = LocalGlassMenuStyle.current.itemTextStyle,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.children.isNotEmpty()) {
            Spacer(Modifier.width(GlassMenuItemIconSpacing))
            GlassMenuSubMenuArrow(onSurfaceColor, item.enabled, fold)
        }
    }
}

/** 两组之间空一截，不画线。 */
@Composable
private fun GlassMenuDivider() = Spacer(Modifier.fillMaxWidth().height(GlassMenuDividerHeight))

/** 默认使用当前 COUI 主题；显式 style 优先。菜单独立管理窗口、输入和退场资源。 */
@Composable
fun <T> Menu(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<GlassMenuItem<T>>,
    onItemClick: (GlassMenuItem<T>) -> Unit,
    style: GlassMenuStyle = GlassMenuDefaults.style(),
    offset: DpOffset = DpOffset.Zero,
    properties: PopupProperties = PopupProperties(focusable = true),
    anchor: GlassMenuAnchor? = null,
    /** 从触点长出来，还是按钮本身变成菜单（[GlassMenuPlacement.FromElement]）。 */
    placement: GlassMenuPlacement = GlassMenuPlacement.Touch,
    /** 按钮变形时，可见边缘相对布局边缘的内缩（触控区比可见圆钮大一圈时用）。 */
    anchorInset: DpOffset = DpOffset.Zero,
    headerText: String? = null,
    headerTextAlign: TextAlign = TextAlign.Center,
    onSpotlightDiagnostic: ((SpotlightDiagnostic) -> Unit)? = null,
    /** [GlassMenuPlacement.FromElement] 时按钮里的图标：变形时由面板带着走。 */
    trigger: (@Composable () -> Unit)? = null,
) {
    CompositionLocalProvider(
        LocalGlassMenuStyle provides style,
        LocalGlassMenuDiagnostic provides onSpotlightDiagnostic,
    ) {
        GlassMenuContent(
            expanded, onDismissRequest, items, onItemClick, modifier,
            offset, properties, anchor, placement, anchorInset, headerText, headerTextAlign,
            style.themeTint.alpha > 0f, trigger,
        )
    }
}

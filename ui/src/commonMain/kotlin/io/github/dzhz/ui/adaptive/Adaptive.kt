package io.github.dzhz.ui.adaptive

import io.github.dzhz.ui.lists.rememberRetainedLazyStaggeredGridState
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.speedBlur
import io.github.dzhz.ui.feedback.overScrollVertical
import io.github.dzhz.ui.glass.ReportScrollPosition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.tabContentPadding
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.round
import io.github.dzhz.ui.lists.VerticalSectionDivider

/**
 * 宽屏共用布局件。窄屏一律无操作 / 只渲染主内容，手机上的排版不因为它们改变。
 */

/**
 * 正文限宽并居中。一行文字横跨整个平板宽度读起来很累，超过 [max] 就不再拉长。
 *
 * 加在**内容根**上（Scaffold 内容里的 LazyColumn / Column），**不要**加在 Scaffold 上，
 * 否则顶栏也跟着变窄。窄屏下返回原样，手机排版一点不动。
 */
@Composable
fun Modifier.readableWidth(max: Dp = 720.dp): Modifier =
    if (isWideLayout()) {
        this
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = max)
    } else {
        this
    }

/**
 * 宽屏的内容宽度上限，比 [readableWidth] 的 720dp 宽得多：平板横屏将近 1400dp，
 * 限到 720 左右各空出三分之一屏。多列卡片流用这个上限，只防止超宽屏（外接显示器）拉得太散。
 */
val WideContentMaxWidth = 1280.dp

/**
 * 卡片流：窄屏一列（和 LazyColumn 一模一样），宽屏按 [minColumnWidth] 自动分成两三列的瀑布流。
 *
 * 给「一竖条卡片」的页面用。宽屏时只用
 * [readableWidth] 把一列卡片限在 720dp 居中，平板横屏左右各空一大块；硬拉满一列又是
 * 一张卡横跨整屏、字挤在左边。分列是这两种之间正确的做法。
 *
 * 用瀑布流（staggered）而不是等高网格：卡片高低不一（有的带展开的明细），等高网格会在
 * 矮卡片下面留出大块空白。搜索框、标签、汇总这种要横跨全宽的项用 [fullLineItem]。
 *
 * 滚动该有的都带了，和 [io.github.dzhz.ui.lists.PageList] 一样：位置报给顶栏、底部让位、到头回弹、快滑模糊。
 *
 * 注意列表状态是 [LazyStaggeredGridState]，不是 LazyListState：分页加载（滚到底加载更多）
 * 看 `layoutInfo.visibleItemsInfo` 的写法两边一样，直接换类型即可。
 */
@Composable
fun AdaptiveCardGrid(
    modifier: Modifier = Modifier,
    /** 给了名字，离开这一页再回来停在原处。 */
    memory: String? = null,
    state: LazyStaggeredGridState = if (memory != null) rememberRetainedLazyStaggeredGridState(memory) else rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    spacing: Dp = 12.dp,
    /**
     * 列与列之间的间距。卡片自己带左右 16dp 外边距的页面（在 LazyColumn 里写成
     * `Card(Modifier.padding(horizontal = 16.dp))`）传 0：两张卡的外边距加起来就是 32dp 的列间距。
     */
    horizontalSpacing: Dp = spacing,
    minColumnWidth: Dp = 280.dp,
    /** 名片墙：非 null 时手机上也按这个最小宽度排多列（一排两三张小卡），宽屏同理。 */
    tileMinWidth: Dp? = null,
    /** 甩得很快时顺着滚动方向糊一点。 */
    blur: Boolean = true,
    content: LazyStaggeredGridScope.() -> Unit,
) {
    val wide = isWideLayout()
    // 实际滚动位置报给本页顶栏（按钮轮廓、折叠状态都按它）；外面没有顶栏时不报
    ReportScrollPosition(state)
    val page = modifier.overScrollVertical().speedBlur(state, enabled = blur && !LocalReducedEffects.current)
    LazyVerticalStaggeredGrid(
        columns = when {
            tileMinWidth != null -> StaggeredGridCells.Adaptive(tileMinWidth)
            wide -> StaggeredGridCells.Adaptive(minColumnWidth)
            else -> StaggeredGridCells.Fixed(1)
        },
        modifier = if (wide) {
            page.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = WideContentMaxWidth)
        } else {
            page
        },
        state = state,
        contentPadding = tabContentPadding(contentPadding),
        verticalItemSpacing = spacing,
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        content = content,
    )
}

/**
 * 按行对齐的卡片网格：给**卡片会竖着展开**的页面用。
 *
 * 瀑布流（[AdaptiveCardGrid]）把每一项排进当前最短的那一列：一张卡展开变高，后面的卡就重新找
 * 最短列，从左边跑到右边，收起又跑回来。按行对齐时一张卡展开只撑高它自己那一行，
 * 别的卡原地不动，阅读顺序也固定是从左到右一行行读。代价是同一行里矮的卡下面留点空。
 *
 * 窄屏一列，和 LazyColumn 一样。横跨全宽的项同样用 [fullLineItem]（这里是 LazyGridScope 的重载）。
 */
@Composable
fun AdaptiveRowGrid(
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    spacing: Dp = 12.dp,
    horizontalSpacing: Dp = spacing,
    minColumnWidth: Dp = 360.dp,
    blur: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    val wide = isWideLayout()
    ReportScrollPosition(state)
    val page = modifier.overScrollVertical().speedBlur(state, enabled = blur && !LocalReducedEffects.current)
    LazyVerticalGrid(
        columns = if (wide) GridCells.Adaptive(minColumnWidth) else GridCells.Fixed(1),
        modifier = if (wide) {
            page.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = WideContentMaxWidth)
        } else {
            page
        },
        state = state,
        contentPadding = tabContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        content = content,
    )
}

/** [AdaptiveRowGrid] 里横跨所有列的一项。 */
fun LazyGridScope.fullLineItem(
    key: Any? = null,
    contentType: Any? = null,
    content: @Composable LazyGridItemScope.() -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = contentType, content = content)

/** [AdaptiveCardGrid] 里横跨所有列的一项（搜索框、分段标签、汇总卡、「加载更多」）。 */
fun LazyStaggeredGridScope.fullLineItem(
    key: Any? = null,
    contentType: Any? = null,
    content: @Composable LazyStaggeredGridItemScope.() -> Unit,
) = item(key = key, contentType = contentType, span = StaggeredGridItemSpan.FullLine, content = content)

/**
 * 分栏之间那条竖分隔线按 1dp 算（实际只有 1 像素，多算一点不碍事）。
 */
val PaneDividerWidth = 1.dp

/**
 * [available] 宽度里能否并排放下 [paneWidth] 宽的副栏、一条分隔线和至少 [minMainWidth] 宽的主栏。
 */
fun fitsSidePane(available: Dp, paneWidth: Dp, minMainWidth: Dp): Boolean =
    available >= paneWidth + PaneDividerWidth + minMainWidth

/**
 * 按本页**实际拿到的宽度**决定单栏还是双栏，结论交给 [content]。
 *
 * 全局 [isWideLayout] 只看窗口：窗口够宽，页面却可能被左侧导航、分屏分走一大块。
 * 只看它分栏，导航一展开右栏就被挤到零宽。这里先看全局开关（手机、平板竖屏仍是单栏），
 * 再看本页宽度放不放得下 [paneWidth] 的副栏和至少 [minMainWidth] 的主栏，规则同 Material 3
 * 的 ListDetailPaneScaffold：副栏给偏好宽度，主栏拿剩下的，放不下就单栏。
 *
 * 页面里只有单栏才有的行为（点开弹详情、返回先退一层）都按这个结论走，不要再另读全局开关。
 * 选中项放在页面自己的状态里，单栏、双栏来回切换时不会丢。
 */
@Composable
fun AdaptivePanes(
    paneWidth: Dp,
    minMainWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (twoPane: Boolean) -> Unit,
) {
    val wide = isWideLayout()
    BoxWithConstraints(modifier) {
        content(wide && fitsSidePane(maxWidth, paneWidth, minMainWidth))
    }
}

/**
 * 宽屏时把一段本来是「一竖条卡片」的普通 Column 内容排成两栏：[first] 在左、[second] 在右，
 * 两栏各自从上往下排；窄屏按 first、second 的顺序竖着排，和原来一样。
 * 宽屏但本页实际宽度放不下两栏各 [minColumnWidth] 时，也竖着排。
 *
 * 给不在 Lazy 列表里、用 verticalScroll 的页面用（内容不多的页）。
 */
@Composable
fun AdaptiveTwoColumns(
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    /** 同一栏里上下相邻两块之间的间距（窄屏时 first、second 连成一栏，也用它）。 */
    verticalSpacing: Dp = 0.dp,
    firstWeight: Float = 1f,
    secondWeight: Float = 1f,
    /** 每一栏至少要有的宽度，放不下就竖着排。 */
    minColumnWidth: Dp = 300.dp,
) {
    val wide = isWideLayout()
    BoxWithConstraints(modifier) {
        if (!wide || maxWidth < minColumnWidth * 2 + spacing) {
            Column(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
                first()
                second()
            }
            return@BoxWithConstraints
        }
        Row(
            Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = WideContentMaxWidth),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(firstWeight), verticalArrangement = Arrangement.spacedBy(verticalSpacing)) { first() }
            Column(Modifier.weight(secondWeight), verticalArrangement = Arrangement.spacedBy(verticalSpacing)) { second() }
        }
    }
}

/**
 * 「左列表 + 右详情」分屏。[twoPane] 由页面用 [AdaptivePanes] 算好传进来。
 *
 * 双栏：左栏固定 [listWidth]，一条分隔线，右栏占满剩余宽度。
 * 单栏：只渲染 [list]——怎么进详情（弹窗 / 全屏 Dialog / push 一页）由各页面保持自己原来的逻辑，
 * 这里不替它们决定。
 *
 * 返回键的统一约定：**详情有内容时先清详情，再走原返回逻辑**，由各页面自己写 `BackHandler`，
 * 因为「详情有没有内容」只有页面自己知道。
 */
@Composable
fun TwoPane(
    twoPane: Boolean,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    listWidth: Dp = 360.dp,
) {
    if (!twoPane) {
        Box(modifier.fillMaxSize()) { list() }
        return
    }
    // 折痕只影响测量。两个内容槽不随折痕出现或消失而离开组合。
    TwoPaneLayout(LocalWindowCreasePx.current, modifier, listWidth, list, detail)
}

/** 窗口本地像素坐标。没有折痕或折痕在当前窗口以外时为 null。 */
val LocalWindowCreasePx = compositionLocalOf<IntRect?> { null }

/** 只有贯穿可用区域、两侧都能放下内容的折痕才用来分栏。 */
internal fun splitAtCrease(
    crease: IntRect, origin: IntOffset, size: IntSize, minimum: Int, rtl: Boolean,
): Pair<IntRect, IntRect>? {
    val x = crease.left - origin.x
    val y = crease.top - origin.y
    val right = crease.right - origin.x
    val bottom = crease.bottom - origin.y
    val w = size.width
    val h = size.height
    if (y <= 0 && bottom >= h && x >= minimum && right >= x && w - right >= minimum) {
        val a = IntRect(0, 0, x, h)
        val b = IntRect(right, 0, w, h)
        return if (rtl) b to a else a to b
    }
    if (x <= 0 && right >= w && y >= minimum && bottom >= y && h - bottom >= minimum) {
        return IntRect(0, 0, w, y) to IntRect(0, bottom, w, h)
    }
    return null
}

@Composable
internal fun TwoPaneLayout(
    crease: IntRect?,
    modifier: Modifier,
    listWidth: Dp,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    var origin by remember { mutableStateOf(IntOffset.Zero) }
    Layout(
        modifier = modifier.fillMaxSize().then(
            if (crease == null) Modifier
            else Modifier.onGloballyPositioned { origin = it.positionInWindow().round() },
        ),
        content = {
            Box { list() }
            Box { detail() }
            VerticalSectionDivider()
        },
    ) { children, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val rtl = layoutDirection == LayoutDirection.Rtl
        val split = if (crease != null && constraints.hasBoundedWidth && constraints.hasBoundedHeight) {
            splitAtCrease(crease, origin, IntSize(w, h), 180.dp.roundToPx(), rtl)
        } else null
        if (split == null) {
            // 折痕没有穿过这个布局，仍按普通双栏测量。滚动容器的无限高度不能传给 fixed。
            val width = listWidth.roundToPx().coerceIn(0, w)
            val a = children[0].measure(constraints.copy(minWidth = width, maxWidth = width))
            val divider = children[2].measure(constraints.copy(
                minWidth = 0, maxWidth = if (constraints.hasBoundedWidth) w - width else Constraints.Infinity,
            ))
            val start = width + divider.width
            val remaining = if (constraints.hasBoundedWidth) w - start else Constraints.Infinity
            val b = children[1].measure(constraints.copy(
                minWidth = if (constraints.hasBoundedWidth) remaining else 0, maxWidth = remaining,
            ))
            return@Layout layout(
                constraints.constrainWidth(start + b.width),
                constraints.constrainHeight(maxOf(a.height, b.height)),
            ) {
                a.placeRelative(0, 0)
                divider.placeRelative(width, 0)
                b.placeRelative(start, 0)
            }
        }
        val (first, second) = split
        val a = children[0].measure(Constraints.fixed(first.width, first.height))
        val b = children[1].measure(Constraints.fixed(second.width, second.height))
        layout(w, h) {
            a.place(first.left, first.top)
            b.place(second.left, second.top)
        }
    }
}

package io.github.dzhz.ui.glass

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.background.LocalWallpaperBackdrop
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.pageBackgroundColor
import io.github.dzhz.ui.controls.BackButton

/**
 * 当前是不是玻璃风格。页面不直接拼玻璃顶栏，一律交给 [PageScaffold]；
 * 下面这些采样、留白工具是骨架和少数自管顶栏的容器（主界面、底栏页）用的。
 * 采样源别挂在整个 Scaffold 上（顶栏会采样自己，RenderThread 崩溃）；
 * 不跟着滚的横幅、筛选条要自己让出顶栏高度，别压在玻璃后面。
 */
val LocalGlassStyle = compositionLocalOf { false }

/** 二级页被用户放到了底栏上（没有上一级）：[io.github.dzhz.ui.controls.BackButton] 不画。 */
val LocalTabRoot = compositionLocalOf { false }

/** 一页自己的玻璃：[source] 录着这一页的内容，给顶栏、圆钮取样；null = 没有显卡加速。顶栏折叠多少也记在这里，内容跟着上移。 */
@Stable
class PageGlass internal constructor(val source: GlassPageBackdrop?, internal val follow: TopBarFollow)

/** 每页自己建一份，不借主界面的；经典风格时为 null。 */
@Composable
fun rememberPageGlass(): PageGlass? {
    if (!LocalGlassStyle.current) return null
    return pageGlassOf(rememberGlassPageBackdrop(LocalWallpaperBackdrop.current))
}

/** 共享壁纸换了会重建 [source]，折叠的记录不跟着丢。 */
@Composable
internal fun pageGlassOf(source: GlassPageBackdrop?): PageGlass {
    val follow = remember { TopBarFollow() }
    return remember(source, follow) { PageGlass(source, follow) }
}

/**
 * 录下这一层作为采样源；[glass] 为 null 时什么都不做。
 * 同时让内容跟着顶栏折叠走：页面按稳定的最大留白排版，实际矮多少就在布局阶段上移多少。
 */
fun Modifier.glassSource(glass: PageGlass?): Modifier {
    if (glass == null) return this
    return this
        .then(glass.source?.recordInto(Modifier) ?: Modifier)
        // 页面使用纯色时把底色录进采样层，使用共享壁纸时透出外层图片。
        .composed { background(pageBackgroundColor) }
        .shiftUpBy { glass.follow.stable - glass.follow.current() }
}

/**
 * 内容往上挪 [amount]（布局阶段算），高度补上同样的量，底边不动。
 * 高度必须随位移变：固定多量一截的话，折叠后内容底部会落到可视区外面、滑不到。
 */
private fun Modifier.shiftUpBy(amount: () -> Dp): Modifier =
    this.layout { measurable, constraints ->
        val shift = amount().roundToPx().coerceAtLeast(0)
        val c = if (constraints.hasBoundedHeight) {
            constraints.copy(minHeight = constraints.minHeight + shift, maxHeight = constraints.maxHeight + shift)
        } else constraints
        val placeable = measurable.measure(c)
        layout(placeable.width, constraints.constrainHeight(placeable.height - shift)) {
            placeable.place(0, -shift)
        }
    }

/** 顶栏高度：[stable] 是见过的最大值，[current] 只在布局阶段读。 */
@Stable
internal class TopBarFollow {
    var stable by mutableStateOf(0.dp)
    var padding: PaddingValues? = null
    fun current(): Dp = padding?.calculateTopPadding() ?: stable
}

/**
 * 页面骨架之外的玻璃顶栏：玻璃大标题折叠顶栏、左上角返回。
 * 页面请用 [PageScaffold]；这里只剩不用骨架的浮层在用。
 * [scrollBehavior] 必须接到正文的滚动上（`Modifier.nestedScroll` 或交给 `DropRefresh`），
 * 否则大标题收不起来。
 */
@Composable
fun GlassTopAppBar(
    title: String,
    glass: PageGlass?,
    scrollBehavior: GlassTopBarScrollBehavior,
    onBack: () -> Unit,
    largeTitle: String = title,
    /** 大标题下面的一行小字，收起时淡出。 */
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    GlassPageTopAppBar(
        title = title,
        largeTitle = largeTitle,
        subtitle = subtitle,
        color = glassBarColor(glass),
        scrollBehavior = scrollBehavior,
        pageBackdrop = glass?.source,
        navigationIcon = { BackButton(onBack) },
        actions = actions,
        bottomContent = bottomContent,
    )
}

/** 顶栏底色：玻璃顶栏自己画背景，玻璃时透明；画不了玻璃时是页面底色。 */
@Composable
fun glassBarColor(glass: PageGlass?): Color =
    // 玻璃的折叠顶栏由 GlassTopAppBarSurface 自己铺底色渐隐，这里必须透明；
    if (glass != null) Color.Transparent
    else DzhzTheme.colors.page

/** 玻璃时内容容器不吃顶部 padding（铺到顶栏下面）；画不了玻璃时原样返回。 */
@Composable
fun PaddingValues.withoutTop(glass: PageGlass?): PaddingValues {
    if (glass == null) return this
    val dir = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(dir),
        end = calculateEndPadding(dir),
        bottom = calculateBottomPadding(),
    )
}

/**
 * 玻璃时放进滚动内容的顶部留白（经典时为 0）。返回见过的最大顶栏高度而不是实时高度，
 * 免得顶栏折叠时整页每帧重组；差额由 [glassSource] 在布局阶段补。
 */
@Composable
fun PaddingValues.glassTop(glass: PageGlass?): Dp {
    if (glass == null) return 0.dp
    val follow = glass.follow
    remember(follow) { Snapshot.withoutReadObservation { calculateTopPadding() }.let { if (it > follow.stable) follow.stable = it } }
    follow.padding = this
    LaunchedEffect(follow, this) {
        snapshotFlow { calculateTopPadding() }.collect { if (it > follow.stable) follow.stable = it }
    }
    return follow.stable
}

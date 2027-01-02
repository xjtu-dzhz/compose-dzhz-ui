package io.github.dzhz.ui.glass

import io.github.dzhz.ui.controls.rememberIconTip
import io.github.dzhz.ui.controls.showsTip
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import io.github.dzhz.ui.glass.live.GlassText
import io.github.dzhz.ui.glass.live.GlassTopAppBarButton
import io.github.dzhz.ui.glass.live.GlassTopAppBarSurface
import io.github.dzhz.ui.glass.live.LocalGlassContentColor
import io.github.dzhz.ui.glass.live.LocalGlassDarkTheme
import io.github.dzhz.ui.glass.live.LocalGlassToolbarBackdrop
import io.github.dzhz.ui.glass.live.glassBackdrop
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 玻璃顶栏表面：背景铺渐进模糊 + 深灰叠色，把录好的表面通过 `LocalGlassToolbarBackdrop`
 * 交给顶栏按钮采样。
 *
 * 不用标准顶栏版式、自己排内容的顶栏，用它当背景。[pageBackdrop] 为 null（画不了玻璃）时是实色底，内容原样画。
 */
@Composable
fun FadingBarSurface(
    pageBackdrop: GlassPageBackdrop?,
    modifier: Modifier = Modifier,
    /** 背景不透明度，绘制阶段读；停在顶部时为 0。 */
    backgroundAlpha: () -> Float = { 1f },
    content: @Composable () -> Unit,
) {
    val backdrop = pageBackdrop.liveSource()
    if (backdrop == null) {
        // 没有页面采样源。按钮仍然需要一颗 `LocalGlassToolbarBackdrop`
        // （玻璃的 `TopAppBarButton` 会 checkNotNull），这里录一层实色当采样源：
        // 材质照原版画，只是采到的是这层底色而不是背后的画面。
        val solidBackdrop = rememberGlassBackdrop()
        // 停在顶部时透出下面的头图，折叠时才铺实底
        val solid = DzhzTheme.colors.page
        Box(modifier) {
            // 只录这层实底，按钮放在外面：按钮采的就是它，录在一起就成了自己画自己
            Box(Modifier.matchParentSize().glassBackdrop(solidBackdrop).drawBehind { drawRect(solid, alpha = backgroundAlpha()) })
            CompositionLocalProvider(LocalGlassToolbarBackdrop provides solidBackdrop, content = content)
        }
        return
    }
    CompositionLocalProvider(LocalGlassDarkTheme provides LocalIsDarkTheme.current) {
        GlassTopAppBarSurface(
            modifier = modifier,
            backdrop = backdrop,
            backgroundAlpha = backgroundAlpha,
            blockTouches = false,
            content = content,
        )
    }
}

/**
 * 顶栏动作按钮的公共入口：各页顶栏右上角的图标按钮、编辑态的齿轮和对勾都用它。
 *
 * 在顶栏表面里（`LocalGlassToolbarBackdrop` 有值）是 `TopAppBarButton`：AGSL 材质、边缘光、
 * 内光晕、跟手、按压，40dp 视觉 + 48dp 交互尺寸。不在顶栏表面里时退回同尺寸的
 * 实底圆钮（[GlassToolbarActionButtonFallback]）。
 *
 * 鼠标停着、手指长按时写出图标的 `contentDescription`，见 [HoverTip]。
 *
 * [content] 是按钮内容槽（一般是一颗 `Icon`），[enabled] 为 false 时点击不触发、内容变淡。
 */
@Composable
fun GlassToolbarActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val tip = rememberIconTip()
    if (LocalGlassToolbarBackdrop.current == null) {
        GlassToolbarActionButtonFallback(
            onClick = onClick,
            modifier = modifier.showsTip(tip, enabled),
            enabled = enabled,
            tip = tip,
            content = content,
        )
        return
    }
    CompositionLocalProvider(LocalGlassDarkTheme provides LocalIsDarkTheme.current) {
        GlassTopAppBarButton(
            onClick = onClick,
            modifier = modifier.showsTip(tip, enabled),
            enabled = enabled,
            tip = tip,
        ) {
            // 原版内容槽是 RowScope；对外仍按 BoxScope 提供。
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}

/**
 * 顶栏上的胶囊文字按钮（如「发布」「提交」）：[GlassToolbarActionButton] 那套 `TopAppBarButton` 的
 * `text` 分支，宽 ≥ 60dp、高 40dp、内容水平留 12dp，宽高不等时自动用胶囊形状。
 * 不在顶栏表面里时退回同尺寸的实底胶囊（[GlassToolbarTextButtonFallback]）。
 */
@Composable
fun GlassToolbarTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalGlassToolbarBackdrop.current == null) {
        GlassToolbarTextButtonFallback(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
        return
    }
    CompositionLocalProvider(LocalGlassDarkTheme provides LocalIsDarkTheme.current) {
        GlassTopAppBarButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            text = true,
        ) {
            GlassText(
                text = text,
                color = LocalGlassContentColor.current,
                maxLines = 1,
            )
        }
    }
}

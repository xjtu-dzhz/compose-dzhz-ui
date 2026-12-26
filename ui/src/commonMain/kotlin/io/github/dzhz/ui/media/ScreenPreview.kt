package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.FloatShade
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 一块缩小的屏幕：按 [screen] 的比例，在给的地方里摆到最大、居中。挑壁纸、换头图、看主题时，照真实界面画一遍给人看。
 *
 * 里面 1dp 就是真实屏幕的 1dp 缩小以后的样子，同一份界面代码放进来原样能用；不想缩的（按比例画的画布）把 [shrink] 关掉。
 * 要能拖动、双指缩放，把手势挂在 [content] 里铺满的那一层上，量到的就是这块屏幕的大小。
 *
 * @param screen 真实屏幕多大，默认是现在这个窗口
 * @param color 屏幕的底色，默认是页面底色
 * @param description 给读屏的一句话；给了就只念它，不把里面缩小的界面逐个念一遍
 */
@Composable
fun ScreenPreview(
    modifier: Modifier = Modifier, screen: DpSize = windowDpSize(), shrink: Boolean = true, color: Color = Color.Unspecified, description: String? = null,
    content: @Composable BoxScope.() -> Unit,
) = BoxWithConstraints(modifier, Alignment.Center) {
    val dark = LocalIsDarkTheme.current
    val ratio = screen.width / screen.height
    // 没给高度就只按宽度来
    val wide = if (constraints.hasBoundedHeight) minOf(maxWidth, maxHeight * ratio) else maxWidth
    val shape = ContinuousRoundedShape(if (wide < 110.dp) Corners.Block else if (wide < 170.dp) Corners.Menu else Corners.Card)
    val full = LocalDensity.current
    val inner = remember(full, wide, screen, shrink) { if (shrink) Density(full.density * (wide / screen.width), full.fontScale) else full }
    Box(
        Modifier.requiredSize(wide, wide / ratio).graphicsLayer {
            // 和页面分开靠影子，不描边；深色下没有影子
            shadowElevation = if (dark) 0f else 5.dp.toPx()
            ambientShadowColor = FloatShade
            spotShadowColor = FloatShade
            this.shape = shape
            clip = true
        }.background(color.takeOrElse { DzhzTheme.colors.page })
            .then(if (description == null) Modifier else Modifier.clearAndSetSemantics { contentDescription = description }),
    ) { CompositionLocalProvider(LocalDensity provides inner) { content() } }
}

/** 现在这个窗口多大。 */
@Composable
private fun windowDpSize(): DpSize {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(size.width.coerceAtLeast(1).toDp(), size.height.coerceAtLeast(1).toDp()) }
}

package io.github.dzhz.ui.glass

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.glass.live.GlassFabDefaults
import io.github.dzhz.ui.glass.live.GlassFloatingRenderer
import io.github.dzhz.ui.glass.live.GlassFloatingShadow
import io.github.dzhz.ui.glass.live.GlassFloatingSurface
import io.github.dzhz.ui.glass.live.GlassShape
import io.github.dzhz.ui.glass.live.LocalGlassContourGlowEnabled
import io.github.dzhz.ui.glass.live.LocalGlassDarkTheme
import io.github.dzhz.ui.glass.live.glassFloatingSurface
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 通用玻璃面板：圆角矩形 + 自带浮层材质（AGSL 材质、边缘光、内光晕）。
 *
 * 给输入框、气泡这类「内容层上面的浮层」用。采样源用 [pageBackdrop]
 * （由调用方决定采哪一层：输入框采聊天列表那层、气泡采页面内容那层），
 * **不能**直接把浮层自己录进去的那层传进来——那会形成 RenderNode 环。
 *
 * 材质复用 [GlassFabDefaults.material]（自带有色浮层），形状是 [GlassShape] 平滑圆角；投影给全透明，
 * 外圈光影由调用方自己决定（气泡那圈主色柔影）。
 *
 * 拿不到采样源（经典风格 / 没有显卡加速）时退回 [GlassPanelFallback]：
 * 纯白或纯黑实底，不带任何半透明玻璃感——和「界面质感：经典」是同一种观感。
 */
@Composable
fun GlassPanel(
    pageBackdrop: GlassPageBackdrop?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = Corners.Card,
    /** 面板染色（含 alpha）；[Color.Unspecified] 用主题表面色。 */
    tint: Color = Color.Unspecified,
    /** 兜底实底颜色；[Color.Unspecified] = 纯白（浅色）/ 纯黑（深色）。承白字的表面要传自己的主色。 */
    fallbackColor: Color = Color.Unspecified,
    /** 背后内容的模糊半径（像素）；默认与有色浮层一致。 */
    blurRadius: Float = 10f,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = pageBackdrop.liveSource()
    if (backdrop == null) {
        GlassPanelFallback(modifier, cornerRadius, fallbackColor, content)
        return
    }
    val dark = LocalIsDarkTheme.current
    val density = LocalDensity.current.density
    val contour = LocalGlassContourGlowEnabled.current
    val resolvedTint = if (tint.isSpecified) tint
    else if (dark) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f)
    val shape = remember(cornerRadius) { GlassShape(cornerRadius, cornerWeight = 2f) }
    val cornerRadiusPx = cornerRadius.value * density
    val material = remember(resolvedTint, dark, blurRadius) { GlassFabDefaults.material(resolvedTint, dark).copy(blurRadius = blurRadius) }
    val renderer = remember { GlassFloatingRenderer.standalone() }
    val contentLayer = rememberGraphicsLayer()
    var boundsSize by remember { mutableStateOf(IntSize.Zero) }
    CompositionLocalProvider(LocalGlassDarkTheme provides dark) {
        // 尺寸由内容决定：材质层用 matchParentSize（不参与定尺寸），内容层不 fillMaxSize，
        // 否则放进 Column 会撑满剩余高度，整块玻璃糊满屏幕。
        Box(modifier.onSizeChanged { boundsSize = it }) {
            Box(
                Modifier
                    .matchParentSize()
                    .glassFloatingSurface(
                        backdrop = backdrop,
                        renderer = renderer,
                        material = material,
                        shadow = GlassPanelNoShadow,
                        shape = shape,
                        contentLayer = contentLayer,
                        contourGlowEnabled = contour,
                        foregroundComposition = true,
                    ) {
                        GlassFloatingSurface(
                            bounds = Rect(
                                Offset.Zero,
                                Size(boundsSize.width.toFloat(), boundsSize.height.toFloat()),
                            ),
                            scaleX = 1f,
                            scaleY = 1f,
                            cornerWeight = 2f,
                            // 显式给半径：不传会按 min(宽,高)/2 画成胶囊，长条输入框就圆过头了。
                            cornerRadius = cornerRadiusPx,
                        )
                    },
            )
            Box(
                Modifier
                    .drawWithContent { contentLayer.record { this@drawWithContent.drawContent() } }
                    .clip(shape),
            ) {
                content()
            }
        }
    }
}

/** 面板不要玻璃那层投影：气泡 / 输入框的外圈光影由调用方给。 */
private val GlassPanelNoShadow = GlassFloatingShadow(
    elevation = 0f,
    color = Color.Transparent,
    lightY = 0f,
    lightZ = 0f,
    lightRadius = 0f,
    causticColor = Color.Transparent,
    layout = Rect.Zero,
    sdf = 1f,
)

/**
 * 没有玻璃材质时的兜底面板：纯白（浅色）/ 纯黑（深色）实底。
 *
 * 兜底一律实底，不摆半透明的：那会让人以为是玻璃没生效。
 */
@Composable
internal fun GlassPanelFallback(
    modifier: Modifier,
    cornerRadius: Dp,
    fallbackColor: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val fill = fallbackColor.takeOrElse { DzhzTheme.colors.card }
    Box(
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(fill),
    ) {
        content()
    }
}

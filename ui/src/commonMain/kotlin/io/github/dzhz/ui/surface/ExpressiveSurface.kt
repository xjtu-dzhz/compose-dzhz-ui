package io.github.dzhz.ui.surface

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 卡片的底。层级是：页面 `page` → 卡片 `card` → 卡片里嵌的一块 [AppInsetColor]。 */
val AppCardColor: Color
    @Composable get() = DzhzTheme.colors.card

/** 卡片内部再嵌一层时用（比卡片略重），例如统计块、内嵌列表行。 */
val AppInsetColor: Color
    @Composable get() = DzhzTheme.colors.fill.copy(alpha = 0.5f)

/**
 * 卡片下面一层很淡的投影，只在浅色下画：深色时层级靠更亮的卡面表现，投影会变成一圈外发光。
 *
 * @param shape 要和卡片本身一致的形状，否则投影和卡片轮廓对不上。
 * @param strong 长列表里稀疏、重要的大卡片用 true（投影略重一点）；列表项这种密集小卡片
 *   用默认的 false，避免滚动时大量投影拖垮帧率。
 */
@Composable
fun Modifier.appCardShadow(
    shape: Shape = ContinuousRoundedShape(Corners.Card),
    strong: Boolean = false,
): Modifier {
    // 深色下不画：深底上的主色投影成了一圈彩色外发光，层级靠更亮的卡面表现
    if (LocalIsDarkTheme.current) return this
    val tint = DzhzTheme.colors.accent
    val radiusDp = if (strong) 16.dp else 10.dp
    val offsetYDp = if (strong) 6.dp else 3.dp
    val alpha = if (strong) 0.10f else 0.06f
    return this.dropShadow(shape) {
        // ShadowScope 继承自 Density：radius/offset 要的是像素 Float，不是 Dp，这里手动转一下。
        this.radius = radiusDp.toPx()
        this.color = tint
        this.alpha = alpha
        this.offset = Offset(0f, offsetYDp.toPx())
    }
}

@Composable
fun ExpressiveIcon(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
) {
    // 字形按槽位的 62% 画（54dp 槽 → 33dp 字形）
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.62f))
    }
}

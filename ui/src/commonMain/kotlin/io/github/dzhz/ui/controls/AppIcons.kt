package io.github.dzhz.ui.controls

import androidx.compose.ui.draw.clip
import io.github.dzhz.ui.overlay.SmoothRoundedShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 应用图标的样子：分类色的对角渐变铺满超椭圆，上半截一层柔和高光，字形用白色。 */
@Composable
fun GradientAppIcon(
    icon: ImageVector,
    color: Color,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
) {
    val radius = size * 0.3f
    val top = lerp(color, Color.White, 0.22f)
    val bottom = lerp(color, Color.Black, 0.10f)
    Box(
        Modifier
            .size(size)
            .clip(SmoothRoundedShape(radius))
            .background(Brush.linearGradient(listOf(top, color, bottom)))
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                        endY = this.size.height * 0.55f,
                    )
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

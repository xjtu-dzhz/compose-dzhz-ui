package io.github.dzhz.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape

/**
 * 靠颜色分类的地方用的图标底板：行程、账单、消息。设置页的行不用它，直接放图标。
 * 里面放 [SoftIcon] 的 `duo`，线条是正色、身子填一层淡的。它自己不能点，所以没有光；圆角和图标按 [size] 走。
 */
@Composable
fun IconTile(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp) =
    IconTile(color, modifier, size) { Icon(icon, null, Modifier.size(size * 0.56f), tint = color) }

/** 里面放首字、表情或加载来的小图。字的颜色自己用 [color]。 */
@Composable
fun IconTile(color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp, content: @Composable BoxScope.() -> Unit) = Box(
    modifier.size(size).clip(remember(size) { ContinuousRoundedShape(size * 0.32f) })
        .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.11f), color.copy(alpha = 0.24f)))),
    Alignment.Center, content = content,
)

package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.theme.LocalContentColor

/**
 * 单色图标，染成 [tint]，不给就用所在位置的字色；`Color.Unspecified` 是不染，画原来的颜色。
 * [contentDescription] 给读屏念，旁边已经有字的给 null。
 */
@Composable
fun Icon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) =
    Icon(rememberVectorPainter(imageVector), contentDescription, modifier, tint)

@Composable
fun Icon(bitmap: ImageBitmap, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) =
    Icon(remember(bitmap) { BitmapPainter(bitmap) }, contentDescription, modifier, tint)

@Composable
fun Icon(painter: Painter, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    val filter = remember(tint) { if (tint == Color.Unspecified) null else ColorFilter.tint(tint) }
    val own = painter.intrinsicSize
    IconTipLabel(contentDescription)
    Box(
        modifier
            .then(if (own == Size.Unspecified || own.width.isInfinite() && own.height.isInfinite()) Modifier.size(24.dp) else Modifier)
            .paint(painter, colorFilter = filter, contentScale = ContentScale.Fit)
            .then(
                if (contentDescription == null) Modifier else Modifier.semantics {
                    this.contentDescription = contentDescription
                    role = Role.Image
                },
            ),
    )
}

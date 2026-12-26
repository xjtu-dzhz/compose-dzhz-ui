package io.github.dzhz.ui.surface

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.min

/** 按自己坐标里的一块 [rect] 裁，不管图层多大：变形途中外框和内容不一样大时用。[radius] 是像素，最多到短边的一半。[smooth] 是和卡片一样的连续圆角。 */
internal class RoundRectIn(private val rect: Rect, private val radius: Float, private val smooth: Boolean = false) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        min(radius, rect.minDimension / 2f).let { r ->
            if (smooth) Outline.Generic(Path().apply { addContinuousRoundRect(rect, r, r) }) else Outline.Rounded(RoundRect(rect, CornerRadius(r)))
        }
}

package io.github.dzhz.ui.surface

import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** 气泡朝哪个角是说话的人：那个角收小，其余一样圆。 */
enum class BubbleTail { None, TopStart, TopEnd, BottomStart, BottomEnd }

/** 四个角各自多圆的连续圆角。 */
internal data class BubbleShape(val corner: Dp, val tail: BubbleTail, val tip: Dp = 6.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun r(at: BubbleTail) = if (tail == at) tip.toPx() else corner.toPx()
        val ts = r(if (rtl) BubbleTail.TopEnd else BubbleTail.TopStart)
        val te = r(if (rtl) BubbleTail.TopStart else BubbleTail.TopEnd)
        val be = r(if (rtl) BubbleTail.BottomStart else BubbleTail.BottomEnd)
        val bs = r(if (rtl) BubbleTail.BottomEnd else BubbleTail.BottomStart)
        Outline.Generic(Path().apply { addContinuousRoundRect(Rect(Offset.Zero, size), ts, te, be, bs) })
    }
}

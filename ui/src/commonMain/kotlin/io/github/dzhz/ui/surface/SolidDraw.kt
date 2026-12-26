package io.github.dzhz.ui.surface

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/**
 * 按 [softRim] 的画法画一块实底，给位置自己算的东西用：滑来滑去的选中底、连成一条的格子。[path] 是它的轮廓，[box] 是它占的地方。
 * 比例和 [softRim] 一样：上沿一道细光往下淡没，底沿压一丝暗；给了 [touch] 就带手指的光，和滑动条、切换条是同一种。
 *
 * @param solid 主色那种饱和的底
 */
internal fun DrawScope.drawSolid(path: Path, box: Rect, fill: Color, solid: Boolean, dark: Boolean, alpha: Float = 1f, touch: Touch? = null) {
    if (box.width < 1f || box.height < 1f || alpha <= 0f) return
    val top = when { solid -> if (dark) 0.34f else 0.46f; else -> if (dark) 0.2f else 0.95f }
    fun white(a: Float) = Color.White.copy(alpha = a)
    val reach = box.width * 0.62f
    val head = Offset(box.center.x, box.top)
    clipPath(path) {
        drawRect(Brush.verticalGradient(listOf(lerp(fill, Color.White, 0.02f), fill), box.top, box.top + box.height * 0.7f), box.topLeft, box.size, alpha)
        touch?.light?.invoke(this)
        // 描边压在轮廓上，外面那半被裁掉，看见的是一半宽
        drawPath(path, Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = if (solid) 0.04f else if (dark) 0.12f else 0.03f), startY = box.top, endY = box.bottom), alpha, Stroke(2.dp.toPx()))
        drawPath(path, Brush.radialGradient(0f to white(top * 0.22f), 0.45f to white(top * 0.136f), 1f to white(0f), center = head, radius = reach), alpha, Stroke(5.dp.toPx()))
        drawPath(path, Brush.verticalGradient(0f to white(top), 0.22f to white(top * 0.35f), 0.5f to Color.Transparent, startY = box.top, endY = box.bottom), alpha, Stroke(2.dp.toPx()))
    }
}

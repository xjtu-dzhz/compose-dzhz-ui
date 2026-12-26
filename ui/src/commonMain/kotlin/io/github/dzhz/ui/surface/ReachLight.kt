package io.github.dzhz.ui.surface

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp

/**
 * 从 [from] 往外照的一片光，没有边：[reach] 是照多远。颜色先和 [ground] 混好再画，半透明的渐变在很淡的地方会分出竖纹。
 *
 * @param base 光照不到的地方也留的底色，0 就是完全没有
 * @param strong 最亮处有多浓
 */
internal fun DrawScope.reachLight(ground: Color, color: Color, from: Offset, reach: Float, base: Float = 0.075f, strong: Float = 0.27f, alpha: Float = 1f) {
    if (reach < 1f || alpha <= 0f) return
    val stops = Array(STEPS + 1) { i ->
        val u = i / STEPS.toFloat()
        val fall = (1f - u * u) * (1f - u * u)
        u to lerp(ground, color, base + strong * fall)
    }
    scale(1f, 0.66f, from) { drawRect(Brush.radialGradient(*stops, center = from, radius = reach), Offset(0f, -size.height), Size(size.width, size.height * 3f), alpha) }
}

private const val STEPS = 12

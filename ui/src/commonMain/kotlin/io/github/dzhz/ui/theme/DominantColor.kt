package io.github.dzhz.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap

/**
 * 图里最显眼的颜色，拿去当 [DzhzTheme] 的 `wallpaperSeed`。相近的颜色归在一起比，越鲜艳的分量越重；透明的地方不算，全透明时是 null。
 *
 * 大图隔着点取样，但读像素仍要整张：在后台线程里调用，图先用 `decodeImage` 解小。
 */
fun ImageBitmap.dominantColor(): Color? {
    val pixels = toPixelMap()
    val step = (maxOf(width, height) / SAMPLES).coerceAtLeast(1)
    // 红绿蓝各分 16 档，每一格记总分量和加权后的红绿蓝
    val sums = FloatArray(16 * 16 * 16 * 4)
    for (y in 0 until height step step) for (x in 0 until width step step) {
        val color = pixels[x, y]
        if (color.alpha < 0.5f) continue
        val (r, g, b) = color
        val at = ((r * 15).toInt() * 256 + (g * 15).toInt() * 16 + (b * 15).toInt()) * 4
        val weight = 0.25f + maxOf(r, g, b) - minOf(r, g, b)
        sums[at] += weight
        sums[at + 1] += r * weight
        sums[at + 2] += g * weight
        sums[at + 3] += b * weight
    }
    val best = (sums.indices step 4).maxBy { sums[it] }
    val weight = sums[best]
    return if (weight > 0f) Color(sums[best + 1] / weight, sums[best + 2] / weight, sums[best + 3] / weight) else null
}

/** 长边大约取这么多个点。 */
private const val SAMPLES = 96

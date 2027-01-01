package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.SamplingMode

// 先按页面原尺寸栅格化，再对整层做亚像素采样，避免每行字各自取整到不同帧。
internal actual fun cardPageTransform(scale: Float, offset: Offset): RenderEffect? {
    val matrix = Matrix33(scale, 0f, offset.x, 0f, scale, offset.y, 0f, 0f, 1f)
    return ImageFilter.makeMatrixTransform(matrix, SamplingMode.LINEAR, null).asComposeRenderEffect()
}

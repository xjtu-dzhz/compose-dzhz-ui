// 改自 kyant backdrop 2.0.1（https://github.com/Kyant0/AndroidLiquidGlass ，Apache-2.0，Copyright 2025 Kyant），见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.base

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asSkiaColorFilter
import androidx.compose.ui.graphics.skiaImageFilter
import androidx.compose.ui.graphics.skiaPaint
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.MaskFilter

actual fun RenderEffect?.chain(other: RenderEffect): RenderEffect {
    return if (this != null) {
        ImageFilter.makeCompose(other.skiaImageFilter, this.skiaImageFilter).asComposeRenderEffect()
    } else {
        other
    }
}

actual fun RuntimeShaderEffect(
    runtimeShader: RuntimeShader,
    uniformShaderName: String
): RenderEffect {
    return ImageFilter.makeRuntimeShader(
        runtimeShader.asSkikoRuntimeShader(),
        uniformShaderName,
        null
    ).asComposeRenderEffect()
}

actual fun ColorFilterEffect(
    renderEffect: RenderEffect?,
    colorFilter: ColorFilter
): RenderEffect {
    return ImageFilter.makeColorFilter(
        colorFilter.asSkiaColorFilter(),
        renderEffect?.skiaImageFilter,
        null
    ).asComposeRenderEffect()
}

actual fun OverlayEffect(background: RenderEffect, foreground: RenderEffect): RenderEffect =
    ImageFilter.makeBlend(BlendMode.SRC_OVER, background.skiaImageFilter, foreground.skiaImageFilter, null)
        .asComposeRenderEffect()

// SkImageFilters::Blend 的空输入就是原始图层。保留前景的整条过滤链及原图的透明度。
internal actual fun overlayOnSource(foreground: RenderEffect): RenderEffect =
    ImageFilter.makeBlend(BlendMode.SRC_OVER, null, foreground.skiaImageFilter, null).asComposeRenderEffect()

actual fun Paint.blur(radius: Float) {
    this.skiaPaint.maskFilter =
        if (radius > 0f) MaskFilter.makeBlur(FilterBlurMode.NORMAL, radius)
        else null
}

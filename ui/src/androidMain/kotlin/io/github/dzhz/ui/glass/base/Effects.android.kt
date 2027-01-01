// 改自 kyant backdrop 2.0.1（https://github.com/Kyant0/AndroidLiquidGlass ，Apache-2.0，Copyright 2025 Kyant），见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.base

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.nativePaint

@RequiresApi(Build.VERSION_CODES.S)
actual fun RenderEffect?.chain(other: RenderEffect): RenderEffect {
    return if (this != null) {
        android.graphics.RenderEffect.createChainEffect(
            other.asAndroidRenderEffect(),
            this.asAndroidRenderEffect()
        ).asComposeRenderEffect()
    } else {
        other
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
actual fun RuntimeShaderEffect(
    runtimeShader: RuntimeShader,
    uniformShaderName: String
): RenderEffect {
    return android.graphics.RenderEffect.createRuntimeShaderEffect(
        runtimeShader.asAndroidRuntimeShader(),
        uniformShaderName
    ).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.S)
actual fun ColorFilterEffect(
    renderEffect: RenderEffect?,
    colorFilter: ColorFilter
): RenderEffect {
    return if (renderEffect != null) {
        android.graphics.RenderEffect.createColorFilterEffect(
            colorFilter.asAndroidColorFilter(),
            renderEffect.asAndroidRenderEffect()
        ).asComposeRenderEffect()
    } else {
        android.graphics.RenderEffect.createColorFilterEffect(
            colorFilter.asAndroidColorFilter(),
        ).asComposeRenderEffect()
    }
}

@RequiresApi(Build.VERSION_CODES.S)
actual fun OverlayEffect(background: RenderEffect, foreground: RenderEffect): RenderEffect =
    android.graphics.RenderEffect.createBlendModeEffect(
        background.asAndroidRenderEffect(),
        foreground.asAndroidRenderEffect(),
        android.graphics.BlendMode.SRC_OVER,
    ).asComposeRenderEffect()

// Android 的 createBlendModeEffect 要求两路输入均非空。透传效果没有可变参数，所有浮层复用。
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object SourceInput {
    val effect = RuntimeShaderEffect(RuntimeShader("uniform shader image; half4 main(float2 p) { return image.eval(p); }"), "image")
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal actual fun overlayOnSource(foreground: RenderEffect): RenderEffect =
    OverlayEffect(SourceInput.effect, foreground)

actual fun Paint.blur(radius: Float) {
    this.nativePaint.maskFilter =
        if (radius > 0f) BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
        else null
}

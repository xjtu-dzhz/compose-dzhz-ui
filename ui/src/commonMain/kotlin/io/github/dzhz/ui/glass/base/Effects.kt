// 改自 kyant backdrop 2.0.1（https://github.com/Kyant0/AndroidLiquidGlass ，Apache-2.0，Copyright 2025 Kyant），见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.base

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RenderEffect

/** 先做自己、再做 [other]。 */
expect fun RenderEffect?.chain(other: RenderEffect): RenderEffect

expect fun RuntimeShaderEffect(
    runtimeShader: RuntimeShader,
    uniformShaderName: String
): RenderEffect

expect fun ColorFilterEffect(
    renderEffect: RenderEffect? = null,
    colorFilter: ColorFilter
): RenderEffect

/** 把 [foreground] 的结果盖在 [background] 的结果上（SrcOver），两边的输入都是这一层的内容。 */
expect fun OverlayEffect(background: RenderEffect, foreground: RenderEffect): RenderEffect

/** 高斯模糊画出来的边，[radius] 是标准差（像素）；0 为不模糊。 */
expect fun Paint.blur(radius: Float)

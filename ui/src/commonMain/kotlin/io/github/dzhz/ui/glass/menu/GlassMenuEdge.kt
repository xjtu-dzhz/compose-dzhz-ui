// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.glass.live.GlassEdge
import io.github.dzhz.ui.glass.live.GlassEdgeStyle
import io.github.dzhz.ui.glass.live.currentGlassLight

@Composable
internal fun rememberGlassMenuEdge(dark: Boolean, radiusPx: Float, cornerWeight: Float, mix: Color, blend: Color): GlassEdge {
    val light = currentGlassLight()
    return remember(dark, radiusPx, cornerWeight, mix, blend, light) {
        GlassEdge(
            style = if (dark) GlassEdgeStyle.Dark else GlassEdgeStyle.Light,
            radiusPx = radiusPx,
            cornerWeight = cornerWeight,
            mix = mix,
            blend = blend,
            innerGlowAlpha = 0.6f * (if (dark) 0.1f else 0.9f) * (light?.glowScale ?: 0f),
            contourGlowEnabled = light != null,
            lineAlpha = (if (dark) 0.55f else 0.8f) * (light?.edgeScale ?: 0f),
            innerGlowScale = 0.9f,
            bottomLineScale = 1.25f,
        )
    }
}

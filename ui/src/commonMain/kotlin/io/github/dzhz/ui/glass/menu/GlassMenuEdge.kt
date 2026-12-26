// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.glass.live.GlassEdge
import io.github.dzhz.ui.glass.live.GlassEdgeStyle
import io.github.dzhz.ui.glass.live.LocalGlassContourGlowEnabled

@Composable
internal fun rememberGlassMenuEdge(dark: Boolean, radiusPx: Float, cornerWeight: Float, mix: Color, blend: Color): GlassEdge {
    val contourGlowEnabled = LocalGlassContourGlowEnabled.current
    return remember(dark, radiusPx, cornerWeight, mix, blend, contourGlowEnabled) {
        GlassEdge(
            style = if (dark) GlassEdgeStyle.Dark else GlassEdgeStyle.Light,
            radiusPx = radiusPx,
            cornerWeight = cornerWeight,
            mix = mix,
            blend = blend,
            innerGlowAlpha = 0.6f * if (dark) 0.1f else 0.9f,
            contourGlowEnabled = contourGlowEnabled,
            lineAlpha = if (dark) 0.55f else 0.8f,
            innerGlowScale = 0.9f,
            bottomLineScale = 1.25f,
        )
    }
}

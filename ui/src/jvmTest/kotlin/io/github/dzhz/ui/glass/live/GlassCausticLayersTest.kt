package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.motion.LocalReducedEffects
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class GlassCausticLayersTest {
    @Test fun mountedPairHandlesLightChangesWhileOneSurfaceIsHidden() {
        val previous = DesktopGraphics.accelerated
        DesktopGraphics.accelerated = true
        val density = Density(1f)
        var lit by mutableStateOf(false)
        var reduced by mutableStateOf(false)
        var second by mutableStateOf(true)
        val drawn = mutableSetOf<Int>()
        val scene = ImageComposeScene(160, 96, density) {
            val backdrop = rememberGlassBackdrop()
            val pair = remember { GlassFloatingRenderer.pair() }
            val material = navigationMaterial(false, Color.White, Color.Transparent, density)
            val shadow = navigationShadow(false, Color.White, density, contour = true)
            val layers = List(2) { rememberGraphicsLayer() }
            Box(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxSize().glassBackdrop(backdrop)) { drawRect(Color.Blue) }
                CompositionLocalProvider(LocalGlassContourGlowEnabled provides lit, LocalReducedEffects provides reduced) {
                    Spacer(Modifier.fillMaxSize().glassFloatingPair(
                        backdrop, pair, listOf(material, material.copy(index = 2)), listOf(shadow, shadow),
                        listOf(CircleShape, CircleShape), layers, contourGlowEnabled = true,
                        beforeContent = { index, _ -> drawn.add(index) },
                    ) {
                        listOf(
                            GlassFloatingSurface(Rect(8f, 16f, 76f, 84f)),
                            GlassFloatingSurface(Rect(72f, 16f, 140f, 84f), visible = second),
                        )
                    })
                }
            }
        }
        try {
            var frame = 0L
            fun checkDrawn() {
                drawn.clear()
                repeat(3) { scene.render(frame++ * 16_000_000L).close() }
                assertEquals(if (second) setOf(0, 1) else setOf(0), drawn)
            }
            checkDrawn()
            second = false
            lit = true
            checkDrawn()
            second = true
            checkDrawn()
            reduced = true
            checkDrawn()
            reduced = false
            checkDrawn()
            lit = false
            checkDrawn()
        } finally {
            scene.close()
            DesktopGraphics.accelerated = previous
        }
    }
}

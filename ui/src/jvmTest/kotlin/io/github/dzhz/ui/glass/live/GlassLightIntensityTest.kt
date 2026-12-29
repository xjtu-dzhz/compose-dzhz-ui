package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.menu.rememberGlassMenuEdge
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.motion.LocalReducedEffects
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GlassLightIntensityTest {
    @AfterTest fun reset() { DesktopGraphics.accelerated = false }

    @Test fun menuLightChangesAtFixedSizeInBothThemes() {
        DesktopGraphics.accelerated = true
        for (dark in listOf(false, true)) {
            var strength by mutableStateOf(GlassLightIntensity.Weak)
            var reduced by mutableStateOf(true)
            InputScene.run(InputProfile.Touch, {
                CompositionLocalProvider(LocalGlassLightIntensity provides strength, LocalReducedEffects provides reduced) {
                    val edge = rememberGlassMenuEdge(
                        dark, 28f, GlassCornerWeight,
                        if (dark) Color(0x99262626) else Color(0x99CDCDCD),
                        if (dark) Color(0x99262626) else Color(0xBFEEEEEE),
                    )
                    Box(Modifier.size(240.dp, 160.dp)
                        .graphicsLayer { renderEffect = edge.renderEffect(size, density) }
                        .background(if (dark) Color(0xFF222222) else Color(0xFFBBBBBB)))
                }
            }) {
                val off = framePixels()
                reduced = false
                val differences = GlassLightIntensity.entries.map {
                    strength = it
                    frame()
                    val pixels = framePixels()
                    // 面板与材质不动，比较上边缘相对关掉光效时的亮度变化。
                    (0 until 12).sumOf { y -> (32 until 208).sumOf { x ->
                        val i = (y * 400 + x) * 4
                        abs((pixels[i].toInt() and 255) - (off[i].toInt() and 255))
                    } }
                }
                assertTrue(differences[0] > 0 && differences.zipWithNext().all { (a, b) -> a < b },
                    "dark=$dark, differences=$differences")
            }
        }
    }

    @Test fun menuAndFloatingSurfacesRespectBothSwitches() {
        var strength by mutableStateOf(GlassLightIntensity.Weak)
        var reduced by mutableStateOf(false)
        var contour by mutableStateOf(true)
        var light: GlassLightIntensity? = null
        lateinit var edge: GlassEdge
        InputScene.run(InputProfile.Touch, {
            assertEquals(GlassLightIntensity.Strong, LocalGlassLightIntensity.current)
            CompositionLocalProvider(
                LocalGlassLightIntensity provides strength,
                LocalReducedEffects provides reduced,
                LocalGlassContourGlowEnabled provides contour,
            ) {
                light = currentGlassLight()
                edge = rememberGlassMenuEdge(true, 28f, 2f, Color.Gray, Color.Black)
            }
        }) {
            val bar = navigationMaterial(true, Color.White, Color.Transparent, Density(1f))
            assertEquals(0.2f, bar.edgeAlpha * checkNotNull(light).edgeScale)
            assertEquals(0.003f, bar.innerGlowAlpha * checkNotNull(light).glowScale, 0.00001f)
            val weak = edge
            strength = GlassLightIntensity.Balanced
            frame()
            assertNotSame(weak, edge)
            assertEquals(0.6f, checkNotNull(light).edgeScale)
            assertEquals(0.45f, checkNotNull(light).glowScale)
            reduced = true
            frame()
            val off = edge
            strength = GlassLightIntensity.Strong
            frame()
            assertNull(light)
            assertSame(off, edge)
            reduced = false
            frame()
            assertNotSame(off, edge)
            assertEquals(GlassLightIntensity.Strong, light)
            contour = false
            frame()
            assertNull(light)
            contour = true
            frame()
            assertEquals(GlassLightIntensity.Strong, light)
        }
    }
}

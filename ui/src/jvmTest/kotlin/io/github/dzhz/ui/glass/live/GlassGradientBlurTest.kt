package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class GlassGradientBlurTest {
    @Test fun switchingRendererOnAMountedBarRestoresTheFullResolutionFallback() {
        val previous = DesktopGraphics.accelerated
        DesktopGraphics.accelerated = false
        val scene = ImageComposeScene(160, 128, Density(1f)) {
            val source = rememberGlassBackdrop()
            Box(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxSize().glassBackdrop(source)) {
                    drawRect(Color.Black)
                    drawRect(Color.White, topLeft = Offset(80f, 0f))
                }
                Spacer(Modifier.size(160.dp, 96.dp).drawGlassGradientBackdrop(source, 64f, 9f))
            }
        }
        try {
            var frame = 0L
            fun lowerEdge(accelerated: Boolean): Int {
                DesktopGraphics.accelerated = accelerated
                repeat(3) { scene.render(frame++ * 16_000_000L).close() }
                return scene.render(frame++ * 16_000_000L).use { image ->
                    Bitmap.makeFromImage(image).use { it.getColor(77, 95) and 255 }
                }
            }
            val uniform = lowerEdge(false)
            val faded = lowerEdge(true)
            assertTrue(uniform > faded + 10, "普通模糊 $uniform，渐隐 $faded")
            assertEquals(uniform, lowerEdge(false))
        } finally {
            scene.close()
            DesktopGraphics.accelerated = previous
        }
    }

    @Test fun adjacentKernelsAndFloatingRenderersReusePrograms() {
        assertSame(gradientGaussianProgram(9), gradientGaussianProgram(12))
        assertNotSame(gradientGaussianProgram(8), gradientGaussianProgram(9))
        val standalone = GlassFloatingRenderer.standalone()
        val pair = GlassFloatingRenderer.pair()
        assertSame(standalone.shaders, GlassFloatingRenderer.standalone().shaders)
        assertSame(pair.shaders, GlassFloatingRenderer().shaders)
        assertSame(standalone.causticShader, pair.causticShader)
        assertNotSame(standalone.shaders.first(), pair.shaders.first())
    }

    @Test fun pairedAndUnpairedKernelsSoftenTheEdgeAndFadeBackToTheSource() {
        val previous = DesktopGraphics.accelerated
        DesktopGraphics.accelerated = true
        try {
            // 8/9 跨程序档位；9/12/9 在同一程序里切换奇偶核，并验证参数恢复。
            for (radius in listOf(8f, 9f, 12f, 9f)) {
                val scene = ImageComposeScene(160, 128, Density(1f)) {
                    val source = rememberGlassBackdrop()
                    Box(Modifier.fillMaxSize()) {
                        Canvas(Modifier.fillMaxSize().glassBackdrop(source)) {
                            drawRect(Color.Black)
                            drawRect(Color.White, topLeft = Offset(80f, 0f))
                        }
                        Spacer(Modifier.size(160.dp, 96.dp).drawGlassGradientBackdrop(source, 64f, radius))
                    }
                }
                try {
                    repeat(3) { scene.render(it * 16_000_000L).close() }
                    scene.render(48_000_000L).use { image ->
                        Bitmap.makeFromImage(image).use { pixels ->
                            fun value(x: Int, y: Int) = pixels.getColor(x, y) and 255
                            val left = value(77, 24)
                            val right = value(82, 24)
                            assertTrue(left in 10..125 && right in 130..245, "半径 $radius 边缘 $left / $right")
                            assertTrue(value(77, 95) < left && value(82, 95) > right)
                            assertTrue(value(20, 24) <= 2 && value(140, 24) >= 253)
                        }
                    }
                } finally {
                    scene.close()
                }
            }
        } finally {
            DesktopGraphics.accelerated = previous
        }
    }
}

package io.github.dzhz.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.dzhz.ui.glass.base.ColorFilterEffect
import io.github.dzhz.ui.glass.base.OverlayEffect
import io.github.dzhz.ui.glass.base.RuntimeShader
import io.github.dzhz.ui.glass.base.RuntimeShaderEffect
import io.github.dzhz.ui.glass.base.overlayOnSource
import io.github.dzhz.ui.glass.live.drawFloatingSource
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap

@OptIn(ExperimentalComposeUiApi::class)
class GlassSourceOverlayTest {
    @BeforeTest fun initializeDesktopGraphics() {
        // 两个用例都在创建场景之前使用图形 API，需要先注册桌面实现。
        ImageComposeScene(1, 1, Density(1f)) {}.close()
    }

    @Test fun onlyAnOpaqueBackingCanSkipTheLiveBackdrop() {
        var samples = 0
        fun pixel(backing: Color?): Color {
            val image = ImageBitmap(16, 16)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr,
                androidx.compose.ui.graphics.Canvas(image), Size(16f, 16f)) {
                drawFloatingSource(backing) {
                    samples++
                    drawRect(Color.Blue)
                }
            }
            return image.toPixelMap()[8, 8]
        }
        assertEquals(Color.Red, pixel(Color.Red))
        assertEquals(0, samples)
        val partial = pixel(Color.Red.copy(alpha = 0.5f))
        assertTrue(partial.red in 0.49f..0.51f && partial.blue in 0.49f..0.51f)
        assertEquals(Color.Blue, pixel(Color.Transparent))
        assertEquals(Color.Blue, pixel(null))
        assertEquals(3, samples)
    }

    private fun draw(effect: RenderEffect?): IntArray {
        val scene = ImageComposeScene(48, 16, Density(1f)) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { renderEffect = effect }) {
                drawRect(Color(0xFF306078), size = Size(16f, 16f))
                drawRect(Color(0x805688AA), Offset(16f, 0f), Size(16f, 16f))
            }
        }
        return try {
            scene.render(0L).use { image ->
                Bitmap.makeFromImage(image).use { bitmap -> IntArray(48) { bitmap.getColor(it, 8) } }
            }
        } finally {
            scene.close()
        }
    }

    @Test fun composingOverSourcePreservesOpaqueTranslucentAndTransparentPixels() {
        val foreground = ColorFilterEffect(colorFilter = ColorFilter.tint(Color(0x7044DD66)))
        val passThrough = RuntimeShaderEffect(
            RuntimeShader("uniform shader image; half4 main(float2 p) { return image.eval(p); }"), "image",
        )
        val expected = draw(OverlayEffect(passThrough, foreground))
        assertNotEquals(draw(null)[5], expected[5])
        assertContentEquals(expected, draw(overlayOnSource(foreground)))
    }
}

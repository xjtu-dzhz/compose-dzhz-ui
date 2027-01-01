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
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class GlassGradientBlurTest {
    @Test fun pairedAndUnpairedKernelsSoftenTheEdgeAndFadeBackToTheSource() {
        val previous = DesktopGraphics.accelerated
        DesktopGraphics.accelerated = true
        try {
            // 两个参考半径分别生成 8 和 9 个正向采样点，后者末项单独采样。
            for (radius in listOf(8f, 9f)) {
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

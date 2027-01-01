package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 往后退：背景铺满不动，正文和底栏绕页面中心一起缩；回来以后原样。页面 400×800。 */
@OptIn(ExperimentalComposeUiApi::class)
class PageRecedeTest {
    @Test fun aRepeatedFrameReusesItsClipAndMatrixWithoutSnappingSubpixels() {
        val layers = CardLayers()
        val rect = Rect(0.1f, 0.2f, 1279.9f, 2831.8f)
        val clip = layers.clipAt(rect, 96f)
        val transform = assertNotNull(layers.transform(0.9999f, rect.topLeft))
        assertSame(clip, layers.clipAt(rect, 96f))
        assertSame(transform, layers.transform(0.9999f, rect.topLeft))
        assertNotSame(clip, layers.clipAt(rect, 95.999f))
        val moved = rect.translate(Offset(0.01f, 0f))
        assertNotSame(layers.clipAt(rect, 96f), layers.clipAt(moved, 96f))
        assertNotSame(transform, layers.transform(0.9999f, moved.topLeft))
        assertNotSame(layers.transform(0.9999f, moved.topLeft), layers.transform(0.99999f, moved.topLeft))
    }

    @Test fun pageAndBackdropRetainOnlyTheirExactBlur() {
        val layers = CardLayers()
        val behind = layers.behindBlur(32f)
        val page = layers.pageBlur(26f)
        assertSame(behind, layers.behindBlur(32f))
        assertNotSame(behind, layers.behindBlur(32.0001f))
        assertSame(page, layers.pageBlur(26f))
        assertNotSame(page, layers.pageBlur(26.0001f))
        assertNotSame(behind, layers.behindBlur(32f))
    }

    @Test fun movingShadeDoesNotRerecordTheUnderlyingPageOrFreezeItsContent() {
        var depth by mutableFloatStateOf(0f)
        var white by mutableFloatStateOf(1f)
        var draws = 0
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize().graphicsLayer()) {
                Box(Modifier.fillMaxSize().drawWithContent {
                    draws++
                    drawRect(Color(white, white, white))
                    drawContent()
                })
                RootPageShade { depth }
            }
        }) {
            advance(160)
            val baseline = draws
            for (step in (0..12) + (11 downTo 0)) {
                depth = step / 12f
                val actual = (framePixels()[0].toInt() and 255) / 255f
                assertEquals(1f - Recede.dim(depth), actual, 0.005f)
            }
            assertEquals(baseline, draws)
            white = 0f
            assertEquals(0f, luminance(100, 100), 0.005f)
            assertTrue(draws > baseline)
        }
    }

    @Test fun changingNavigationDepthWithoutRecedingDoesNotRedrawContent() {
        var depth by mutableFloatStateOf(-1f)
        var draws = 0
        InputScene.run(InputProfile.Touch, {
            RecedePage({ depth.coerceIn(0f, 1f) }) {
                RecedingContent(Modifier.fillMaxSize(), Color.White) {
                    Box(Modifier.fillMaxSize().drawWithContent {
                        draws++
                        drawContent()
                    }.background(Color.Black))
                }
            }
        }) {
            advance(500)
            fun checkFlat() {
                val baseline = draws
                repeat(16) {
                    depth = -1f + it / 16f
                    frame()
                }
                assertEquals(baseline, draws)
                assertEquals(0f, luminance(1, 1), 0.01f)
            }
            checkFlat()
            depth = 1f
            advance(64)
            assertEquals(1f, luminance(1, 1), 0.01f)
            assertEquals(0f, luminance(200, 400), 0.01f)
            depth = 0f
            advance(64)
            checkFlat()
        }
    }

    @Test
    fun onlyContentRecedes() {
        var depth by mutableFloatStateOf(0f)
        var card: LayoutCoordinates? = null
        val scene = ImageComposeScene(400, 800, Density(1f)) {
            RecedePage({ depth }) {
                Box(Modifier.fillMaxSize().background(Color.Red)) {
                    RecedingContent(Modifier.matchParentSize()) {
                        Box(Modifier.fillMaxSize().background(Color.Blue)) {
                            Box(Modifier.offset(100.dp, 200.dp).size(80.dp).onGloballyPositioned { card = it })
                        }
                    }
                    RecedingContent(Modifier.align(Alignment.BottomCenter)) {
                        // 里面再包一次也只退一次
                        RecedingContent { Box(Modifier.fillMaxWidth().height(56.dp).background(Color.Green)) }
                    }
                }
            }
        }
        var now = 0L
        fun pixels(): (Int, Int) -> Color {
            var image = scene.render(now)
            repeat(3) { now += 16_000_000; image = scene.render(now) }
            val map = org.jetbrains.skia.Bitmap.makeFromImage(image).asComposeImageBitmap().toPixelMap()
            return { x, y -> map[x, y] }
        }
        fun rest(at: (Int, Int) -> Color) {
            assertEquals(Color.Blue, at(1, 1))
            assertEquals(Color.Green, at(1, 798))
            assertEquals(Offset(100f, 200f), card!!.localToRoot(Offset.Zero))
        }
        try {
            rest(pixels())

            depth = 1f
            val at = pixels()
            // 绕页面中心缩：原来在 (x, y) 的点现在画在哪
            fun x(v: Int) = (200 + (v - 200) * Recede.SCALE).toInt()
            fun y(v: Int) = (400 + (v - 400) * Recede.SCALE).toInt()
            for ((px, py) in listOf(1 to 1, 398 to 798, x(0) - 3 to 400, 200 to y(0) - 3, 200 to y(800) + 3)) {
                assertEquals(Color.Red, at(px, py), "背景应铺满：$px,$py")
            }
            assertEquals(Color.Blue, at(x(0) + 3, y(0) + 3))
            assertEquals(Color.Blue, at(200, y(744) - 3), "底栏上沿和正文一起往中间收")
            assertEquals(Color.Green, at(x(0) + 3, y(744) + 3))
            assertEquals(Color.Green, at(x(400) - 3, y(800) - 3))
            // 返回时卡片落到哪，读的就是退着的位置
            val moved = card!!.localToRoot(Offset.Zero)
            assertEquals(200 - 100 * Recede.SCALE, moved.x, 0.5f)
            assertEquals(400 - 200 * Recede.SCALE, moved.y, 0.5f)

            depth = 0f
            rest(pixels())
        } finally {
            scene.close()
        }
    }
}

package io.github.dzhz.ui.glass

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class WallpaperReadbackTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @BeforeTest fun initializeDesktopGraphics() {
        // 单独执行时也要先注册桌面后端，不能依赖其他用例已经创建过场景。
        ImageComposeScene(1, 1, Density(1f)) {}.close()
    }

    private class Trace(val image: ImageBitmap, val failure: Exception? = null) : ImageBitmap by image {
        val buffers = mutableListOf<IntArray>()
        var reader: Thread? = null

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) {
            reader = Thread.currentThread()
            buffers += buffer
            failure?.let { throw it }
            image.readPixels(buffer, startX, startY, width, height, bufferOffset, stride)
        }
    }

    @Test fun pixelReadAndFingerprintRunAwayFromTheCaller() = runBlocking {
        val trace = Trace(ImageBitmap(7, 5))
        val expected = trace.image.toPixelMap().buffer.contentHashCode()
        assertEquals(expected, WallpaperReadback().fingerprintOffMain(trace))
        assertNotSame(Thread.currentThread(), assertNotNull(trace.reader))
    }

    @Test fun unavailablePixelsAllowPublicationButCancellationPropagates() = runBlocking {
        val readback = WallpaperReadback()
        val image = ImageBitmap(7, 5)
        assertNull(readback.fingerprintOffMain(Trace(image, IllegalStateException())))
        assertFailsWith<CancellationException> {
            readback.fingerprintOffMain(Trace(image, CancellationException("disposed")))
        }
        assertEquals(readback.fingerprint(image), readback.fingerprintOffMain(image))
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun frostUsesTheWholeSourceAtQuarterSizeAndRejectsStaleGeometry() = runBlocking {
        val density = Density(1f)
        lateinit var source: GraphicsLayer
        lateinit var frost: GraphicsLayer
        lateinit var reference: GraphicsLayer
        val scene = ImageComposeScene(101, 77, density) {
            source = rememberGraphicsLayer()
            frost = rememberGraphicsLayer()
            reference = rememberGraphicsLayer()
        }
        try {
            scene.render(0L).close()
            val size = IntSize(101, 77)
            source.record(density, LayoutDirection.Ltr, size) {
                drawRect(Color.Red)
                drawRect(Color.Blue, Offset(51f, 0f), Size(50f, 77f))
            }
            val readback = WallpaperReadback()
            suspend fun capture(expected: IntSize) =
                captureFrost(source, frost, expected, density, LayoutDirection.Ltr, 10.dp, readback)?.image
            assertNull(capture(IntSize(77, 101)))
            val result = assertNotNull(capture(size))
            assertEquals(IntSize(25, 19), IntSize(result.width, result.height))
            val pixels = result.toPixelMap()
            assertTrue(pixels[0, 0].red > 0.95f)
            assertTrue(pixels[24, 18].blue > 0.95f)
            assertTrue(pixels[12, 9].blue in 0.1f..0.9f)

            // 以先栅格化再双线性缩小为基准。渐变、透明细线和非整数边缘应逐像素一致。
            val next = IntSize(103, 81)
            source.record(density, LayoutDirection.Ltr, next) {
                drawRect(Brush.linearGradient(listOf(Color(0xFF3F7DF0), Color(0xFFF4C05A), Color(0x80E2577A))))
                drawRect(Color(0xAAFE904E), Offset(51.25f, 0f), Size(51.75f, 81f))
                for (i in 0 until 12) {
                    drawRect(Color(0x887820C0), Offset(0f, 1.25f + 6f * i), Size(103f, 1f))
                }
            }
            val full = source.toImageBitmap()
            val small = IntSize(26, 20)
            reference.renderEffect = BlurEffect(2.5f, 2.5f, TileMode.Clamp)
            reference.record(density, LayoutDirection.Ltr, small) {
                drawImage(full, dstSize = small, filterQuality = FilterQuality.Low)
            }
            val expected = reference.toImageBitmap().toPixelMap()
            val actual = assertNotNull(capture(next)).toPixelMap()
            assertContentEquals(expected.buffer, actual.buffer)
        } finally {
            scene.close()
        }
    }

    @Test
    fun scratchIsLocalToOneSizeAndCaptureCycle() {
        val readback = WallpaperReadback()
        val size = IntSize(22, 35)
        val first = readback.workingBitmap(size)
        assertSame(first, readback.workingBitmap(size))
        assertNotSame(first, readback.workingBitmap(IntSize(35, 22)))
        val second = readback.workingBitmap(size)
        assertNotSame(first, second)
        readback.release()
        assertNotSame(second, readback.workingBitmap(size))
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun recordingSurvivesNestedRerecordingAndTransparentReuse() = runBlocking {
        val density = Density(1f)
        val direction = LayoutDirection.Ltr
        val source = IntSize(80, 120)
        val small = IntSize(20, 30)
        val capture = FrostRequest(source, small, density, direction, 0f, WallpaperReadback())
        lateinit var background: GraphicsLayer
        lateinit var child: GraphicsLayer
        val scene = ImageComposeScene(80, 120, density) {
            background = rememberGraphicsLayer()
            child = rememberGraphicsLayer()
        }
        try {
            scene.render(0L).close()
            child.record(density, direction, source) { drawRect(Color.Red) }
            background.record(density, direction, source) { drawLayer(child) }
            val original = capture.recordWallpaper(background)
            val first = try {
                child.record(density, direction, source) { drawRect(Color.Blue) }
                background.record(density, direction, source) {}
                capture.renderWallpaper(original)
            } finally {
                original.close()
            }
            val empty = capture.recordWallpaper(background)
            val second = try {
                capture.renderWallpaper(empty)
            } finally {
                empty.close()
            }
            assertEquals(Color.Red, first.image.toPixelMap()[0, 0])
            assertEquals(0f, second.image.toPixelMap()[0, 0].alpha)
            assertEquals(first.image.toPixelMap().buffer.contentHashCode(), first.fingerprint)
            assertNotEquals(first.fingerprint, second.fingerprint)
        } finally {
            scene.close()
        }
    }

    @Test
    fun sameFingerprintAsPixelMapAfterRepaintAndResize() {
        val reader = WallpaperReadback()
        val trace = Trace(ImageBitmap(7, 5))
        val canvas = Canvas(trace.image)
        canvas.drawRect(0f, 0f, 7f, 5f, Paint().apply { color = Color.Blue })
        val before = reader.fingerprint(trace)
        assertEquals(trace.image.toPixelMap().buffer.contentHashCode(), before)
        canvas.drawRect(6f, 4f, 7f, 5f, Paint().apply { color = Color.Red })
        val after = reader.fingerprint(trace)
        assertNotEquals(before, after)
        assertEquals(trace.image.toPixelMap().buffer.contentHashCode(), after)
        assertSame(trace.buffers[0], trace.buffers[1])

        val smaller = Trace(ImageBitmap(3, 4))
        assertEquals(smaller.image.toPixelMap().buffer.contentHashCode(), reader.fingerprint(smaller))
        assertEquals(12, smaller.buffers.single().size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun redrawAndFollowUpReuseStorageOnlyUntilQuiet() = runTest {
        val dirty = Channel<Unit>(Channel.CONFLATED)
        val trace = Trace(ImageBitmap(7, 5))
        backgroundScope.launch {
            runWallpaperCaptures(dirty, PageSignal { false }, { false }) { reader ->
                reader.fingerprint(trace)
                true
            }
        }
        dirty.trySend(Unit)
        advanceTimeBy(200)
        dirty.trySend(Unit)
        advanceTimeBy(1_100)
        runCurrent()
        assertEquals(3, trace.buffers.size)
        assertSame(trace.buffers[0], trace.buffers[1])
        assertSame(trace.buffers[1], trace.buffers[2])

        dirty.trySend(Unit)
        advanceTimeBy(120)
        runCurrent()
        assertEquals(4, trace.buffers.size)
        assertNotSame(trace.buffers[2], trace.buffers[3])
    }
}

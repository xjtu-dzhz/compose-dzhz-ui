package io.github.dzhz.ui.glass

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class WallpaperReadbackTest {
    private class Trace(val image: ImageBitmap) : ImageBitmap by image {
        val buffers = mutableListOf<IntArray>()

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) {
            buffers += buffer
            image.readPixels(buffer, startX, startY, width, height, bufferOffset, stride)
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

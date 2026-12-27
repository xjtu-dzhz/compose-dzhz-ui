package io.github.dzhz.ui.background

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntSize
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalComposeUiApi::class)
class WallpaperImagesTest {
    private val window = IntSize(320, 480)

    private fun picture(): WallpaperImage {
        ImageComposeScene(1, 1) {}.close()
        return WallpaperImage(ImageBitmap(10, 10), ImageBitmap(2, 2))
    }

    @Test
    fun cropCoversBothAxesWithoutUpscalingOrExceedingTheBudget() {
        val size = IntSize(4000, 3000)
        val budget = 32 * 1024 * 1024
        assertEquals(640, wallpaperLongEdge(size, window, budget))
        assertEquals(480, wallpaperLongEdge(size, IntSize(480, 320), budget))
        assertEquals(100, wallpaperLongEdge(IntSize(30, 100), window, budget))
        assertEquals(400, wallpaperLongEdge(size, window, 400 * 300 * 4))
        assertEquals(1440, wallpaperLongEdge(size, IntSize.Zero, budget))
    }

    @Test
    fun desktopDecodesThenShrinksAndKeepsTransparency() = runTest {
        ImageComposeScene(1, 1) {}.close()
        val source = BufferedImage(1280, 960, BufferedImage.TYPE_INT_ARGB)
        val bytes = ByteArrayOutputStream().apply { ImageIO.write(source, "png", this) }
        val image = assertNotNull(decodeWallpaper(Base64.getEncoder().encodeToString(bytes.toByteArray()), window))
        assertEquals(640, image.display.width)
        assertEquals(480, image.display.height)
        assertEquals(80, image.frost.width)
        assertEquals(60, image.frost.height)
        assertEquals(0f, image.frost.toPixelMap()[0, 0].alpha)
        assertNull(decodeWallpaper("bad data!", window))
    }

    @Test
    fun concurrentReadersShareWorkEvenIfTheFirstReaderLeaves() = runTest {
        var decodes = 0
        val image = picture()
        val cache = WallpaperImages(this) { _, _ ->
            decodes++
            image
        }
        val first = async(start = CoroutineStart.UNDISPATCHED) { cache.load("Aa", window) }
        val second = async(start = CoroutineStart.UNDISPATCHED) { cache.load("Aa", window) }
        first.cancel()
        assertFailsWith<CancellationException> { first.await() }
        assertSame(image, second.await())
        assertSame(image, cache.load("Aa", window))
        assertEquals(1, decodes)
        // 同一个哈希值不能命中别的图片，尺寸变化也要重新解码。
        assertEquals("Aa".hashCode(), "BB".hashCode())
        assertNull(cache.cached("BB", window))
        assertNull(cache.cached("Aa", IntSize(640, 960)))
    }

    @Test
    fun lastReaderLeavingCancelsTheDecodeAndAllowsRetry() = runTest {
        val started = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        val image = picture()
        val cache = WallpaperImages(this) { _, _ ->
            if (started.complete(Unit)) {
                try {
                    awaitCancellation()
                } finally {
                    stopped.complete(Unit)
                }
            }
            image
        }
        val reader = async { cache.load("photo", window) }
        started.await()
        reader.cancel()
        stopped.await()
        assertNull(cache.latest)
        assertSame(image, cache.load("photo", window))
    }

    @Test
    fun clearingDoesNotLetOldWorkRepopulateTheCache() = runTest {
        val old = picture()
        val fresh = picture()
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val cache = WallpaperImages(this) { _, _ ->
            if (started.complete(Unit)) {
                release.await()
                old
            } else fresh
        }
        val pending = async { cache.load("wallpaper", window) }
        started.await()
        cache.clear()
        assertSame(fresh, cache.load("wallpaper", window))
        release.complete(Unit)
        assertSame(old, pending.await())
        assertSame(fresh, cache.cached("wallpaper", window))
        cache.latest!!.blurred[5f] = fresh.frost
        cache.clear()
        assertNull(cache.latest)
    }
}

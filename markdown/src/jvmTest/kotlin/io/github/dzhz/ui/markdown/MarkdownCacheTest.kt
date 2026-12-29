package io.github.dzhz.ui.markdown

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest

class MarkdownCacheTest {
    @Test fun boundedCacheRefreshesHitsAndRetriesMissingValues() {
        val cache = MarkdownLru<String, String>(2)
        assertNull(cache.getOrCompute("a") { null })
        assertEquals("A", cache.getOrCompute("a") { "A" })
        cache.getOrCompute("b") { "B" }
        assertEquals("A", cache.getOrCompute("a") { error("miss") })
        cache.getOrCompute("c") { "C" }
        assertEquals("new", cache.getOrCompute("b") { "new" })
    }

    @Test fun decodedImageIsCachedAndReleasedUnderPressure() = runTest {
        val bytes = ByteArrayOutputStream().apply {
            ImageIO.write(BufferedImage(800, 400, BufferedImage.TYPE_INT_RGB), "jpg", this)
        }.toByteArray()
        var calls = 0
        val loader = WidthImageLoader(200) { calls++; bytes }
        val url = "https://example.org/sample.jpg"
        assertNull(loader.cached(url))
        assertEquals(0, calls)
        val image = checkNotNull(loader.load(url))
        // JVM 的解码器保留原尺寸，按宽降采样在鸿蒙端验证。
        assertEquals(800, image.width)
        assertEquals(400, image.height)
        assertSame(image, loader.load(url))
        assertEquals(1, calls)
        loader.setLowMemory(true)
        assertNull(loader.cached(url))
        loader.load(url)
        assertNull(loader.cached(url))
        loader.setLowMemory(false)
        val restored = checkNotNull(loader.load(url))
        assertSame(restored, loader.cached(url))
        assertEquals(3, calls)
    }

    @Test fun cancellationIsNotRememberedAsFailure() = runTest {
        val loader = WidthImageLoader(200) { if (it == "cancel") throw CancellationException() else null }
        assertFailsWith<CancellationException> { loader.load("cancel") }
        assertFalse(loader.hasFailed("cancel"))
        assertNull(loader.load("missing"))
        assertTrue(loader.hasFailed("missing"))
        loader.setLowMemory(true)
        assertFalse(loader.hasFailed("missing"))
    }
}

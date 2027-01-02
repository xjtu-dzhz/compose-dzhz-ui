package io.github.dzhz.ui.glass.base

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.impl.use

class IncrementalBlurRegionTest {
    private fun patternSource(width: Int, height: Int, originX: Int, originY: Int): Bitmap {
        val bm = Bitmap()
        check(bm.allocN32Pixels(width, height, true))
        Canvas(bm).use { canvas ->
            canvas.save()
            canvas.translate(-originX.toFloat(), -originY.toFloat())
            Paint().use { paint ->
                for (sy in 0 until height + 64 step 8) {
                    for (sx in 0 until width + 64 step 8) {
                        val r = ((sx * 13 + sy * 7) and 0xFF)
                        val g = ((sx * 5 + sy * 17) and 0xFF)
                        val b = ((sx * 19 + sy * 3) and 0xFF)
                        paint.color = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                        canvas.drawRect(Rect.makeXYWH(sx.toFloat(), sy.toFloat(), 8f, 8f), paint)
                    }
                }
            }
            canvas.restore()
        }
        return bm
    }

    private fun fullBlur(source: Bitmap, sigma: Float): Bitmap {
        val out = Bitmap()
        check(out.allocN32Pixels(source.width, source.height, true))
        ImageFilter.makeBlur(sigma, sigma, FilterTileMode.CLAMP).use { blur ->
            Image.makeFromBitmap(source).use { img ->
                Paint().use { paint ->
                    paint.imageFilter = blur
                    Canvas(out).use { canvas ->
                        canvas.clear(0)
                        canvas.saveLayer(Rect.makeWH(source.width.toFloat(), source.height.toFloat()), paint)
                        canvas.drawImage(img, 0f, 0f)
                        canvas.restore()
                    }
                }
            }
        }
        return out
    }

    private fun pixels(bm: Bitmap): ByteArray =
        checkNotNull(bm.readPixels(ImageInfo.makeN32Premul(bm.width, bm.height), bm.width * 4, 0, 0))

    @Test
    fun pureIntegerShiftsMatchFullBlurByteForByte() {
        val width = 96
        val height = 128
        val sigma = 3f
        val executor = IncrementalBlurExecutor()
        val steps = listOf(
            Triple(0f, 0f, 1L),   // cold
            Triple(0f, 6f, 1L),   // down shift
            Triple(0f, 2f, 1L),   // up shift
            Triple(8f, 2f, 1L),   // right shift
            Triple(12f, 8f, 1L),  // diagonal shift
            Triple(12.5f, 8f, 1L),// subpixel fallback
            Triple(12f, 8f, 2L),  // content version fallback
            Triple(12f, 8f, 2L),  // same origin reuse
        )
        try {
            for ((idx, step) in steps.withIndex()) {
                val (ox, oy, ver) = step
                val key = BlurCacheKey(width, height, ver, sigma, 1f, ox, oy)
                patternSource(width, height, ox.toInt(), oy.toInt()).use { src ->
                    val actual = executor.render(src, key)
                    fullBlur(src, sigma).use { expected ->
                        assertContentEquals(pixels(expected), pixels(actual), "step=$idx key=$key plan=${executor.lastPlan}")
                    }
                }
            }
            assertEquals(5, executor.reusedFrames)
            assertEquals(3, executor.fullFrames)
            assertTrue(executor.totalCopiedPixels > 0L)
        } finally {
            executor.reset()
        }
    }

    @Test
    fun sigmaScaleSizeAndSubpixelChangesForceFullFallback() {
        val base = BlurCacheKey(100, 120, 1L, 3f, 1f, 10f, 20f)
        assertFalse(planIncrementalBlur(base, base.copy(sigma = 4f)).canReuse)
        assertFalse(planIncrementalBlur(base, base.copy(scale = 0.5f)).canReuse)
        assertFalse(planIncrementalBlur(base, base.copy(width = 104)).canReuse)
        assertFalse(planIncrementalBlur(base, base.copy(contentVersion = 2L)).canReuse)
        assertFalse(planIncrementalBlur(base, base.copy(originX = 10.5f)).canReuse)
        assertEquals("disjoint", planIncrementalBlur(base, base.copy(originY = 200f)).reason)
    }
}

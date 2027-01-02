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
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import org.jetbrains.skia.impl.use

class OcclusionStripCullerTest {
    @Test
    fun safeOpaqueRoundedOccluderMatchesFullBlurByteForByte() {
        val w = 128
        val h = 160
        val sigma = 3f
        val halo = 10
        val bounds = IntRegion(0, 0, w, h)
        val occ = OcclusionSpec(
            rect = IntRegion(16, 20, 112, 140),
            cornerRadiusPx = 16f,
            isOpaque = true,
            isReady = true,
            alpha = 1f,
        )
        val result = computeVisibleStrips(bounds, occ, halo)
        assertTrue(result.culled)
        assertEquals(4, result.visibleStrips.size)

        val src = Bitmap()
        check(src.allocN32Pixels(w, h, true))
        val fullOut = Bitmap()
        check(fullOut.allocN32Pixels(w, h, true))
        val culledOut = Bitmap()
        check(culledOut.allocN32Pixels(w, h, true))
        try {
            Canvas(src).use { c ->
                Paint().use { p ->
                    p.color = 0xFF336699.toInt()
                    c.drawRect(Rect.makeWH(w.toFloat(), h.toFloat()), p)
                    p.color = 0xFFFFCC44.toInt()
                    c.drawCircle(24f, 40f, 32f, p)
                }
            }
            val rrect = RRect.makeXYWH(16f, 20f, 96f, 120f, 16f)
            ImageFilter.makeBlur(sigma, sigma, FilterTileMode.CLAMP).use { blur ->
                Image.makeFromBitmap(src).use { img ->
                    Paint().use { p ->
                        p.imageFilter = blur
                        Canvas(fullOut).use { c ->
                            c.saveLayer(Rect.makeWH(w.toFloat(), h.toFloat()), p)
                            c.drawImage(img, 0f, 0f)
                            c.restore()
                        }
                        Canvas(culledOut).use { c ->
                            for (strip in result.visibleStrips) {
                                c.save()
                                c.clipRect(strip.toRect(), false)
                                val lb = Rect.makeLTRB(
                                    (strip.left - halo).coerceAtLeast(0).toFloat(),
                                    (strip.top - halo).coerceAtLeast(0).toFloat(),
                                    (strip.right + halo).coerceAtMost(w).toFloat(),
                                    (strip.bottom + halo).coerceAtMost(h).toFloat(),
                                )
                                c.saveLayer(lb, p)
                                c.drawImage(img, 0f, 0f)
                                c.restore()
                                c.restore()
                            }
                        }
                    }
                }
            }
            // 上层完全不透明圆角矩形覆盖两者。
            Paint().use { cover ->
                cover.isAntiAlias = true
                cover.color = 0xFF18222E.toInt()
                Canvas(fullOut).use { it.drawRRect(rrect, cover) }
                Canvas(culledOut).use { it.drawRRect(rrect, cover) }
            }
            val info = ImageInfo.makeN32Premul(w, h)
            assertContentEquals(
                checkNotNull(fullOut.readPixels(info, w * 4, 0, 0)),
                checkNotNull(culledOut.readPixels(info, w * 4, 0, 0)),
            )
        } finally {
            src.close()
            fullOut.close()
            culledOut.close()
        }
    }

    @Test
    fun counterexamplesForceFullRedrawFallback() {
        val bounds = IntRegion(0, 0, 128, 160)
        val safe = OcclusionSpec(IntRegion(10, 10, 118, 150), 12f, isOpaque = true, isReady = true, alpha = 1f)
        assertTrue(computeVisibleStrips(bounds, safe, haloPx = 9).culled)
        assertFalse(computeVisibleStrips(bounds, safe.copy(isOpaque = false), 9).culled)
        assertFalse(computeVisibleStrips(bounds, safe.copy(isReady = false), 9).culled)
        assertFalse(computeVisibleStrips(bounds, safe.copy(alpha = 0.99f), 9).culled)
        assertFalse(computeVisibleStrips(bounds, safe.copy(hasLiveGlassOrRefraction = true), 9).culled)
        assertFalse(computeVisibleStrips(bounds, safe.copy(hasHollowRegions = true), 9).culled)
        assertFalse(computeVisibleStrips(bounds, safe.copy(hasShadowDependency = true), 9).culled)
        assertFalse(computeVisibleStrips(bounds, null, 9).culled)
    }
}

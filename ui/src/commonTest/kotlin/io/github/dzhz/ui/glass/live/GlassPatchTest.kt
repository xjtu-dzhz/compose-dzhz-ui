package io.github.dzhz.ui.glass.live

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.glass.menu.menuBlurLayerCount
import io.github.dzhz.ui.glass.menu.menuCaptureSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GlassPatchTest {
    @Test fun onlyLitGroupsCanNeedSeparateCausticLayers() {
        for (count in 1..3) {
            assertEquals(0, separateCausticSlots(count, hasLight = false))
            assertEquals(if (count == 1) 0 else count, separateCausticSlots(count, hasLight = true))
        }
    }

    @Test fun sharedBoundsKeepWindowCoordinatesAndAvoidDrawingTheGapBetweenPatches() {
        val first = Rect(-6f, 9f, 40f, 42f)
        val inside = Rect(-5f, 10f, 30f, 41f)
        val second = Rect(30f, 9f, 78f, 42f)
        val remote = Rect(110f, 10f, 180f, 48f)
        assertNull(sharedSampleBounds(emptyList()))
        assertNull(sharedSampleBounds(listOf(first)))
        assertNull(sharedSampleBounds(listOf(first, remote)))
        assertEquals(first, sharedSampleBounds(listOf(first, inside)))
        assertNull(sharedSampleBounds(listOf(first, second)))
        assertNull(sharedSampleBounds(listOf(first, second, remote)))
    }

    @Test fun sharingNeedsBothEnoughPixelsAndEnoughOverlap() {
        // 两层各 80×80，相交宽度 32 时恰好节省 20%，±1 像素只跨相对门槛。
        val first = Rect(-6f, 9f, 74f, 89f)
        fun shifted(dx: Float) = sharedSampleBounds(listOf(first, Rect(-6f + dx, 9f, 74f + dx, 89f)))
        assertEquals(Rect(-6f, 9f, 121f, 89f), shifted(47f))
        assertEquals(Rect(-6f, 9f, 122f, 89f), shifted(48f))
        assertNull(shifted(49f))
        assertNull(shifted(79f))
        assertNull(shifted(80f))

        // 完全重叠时固定节省 50%，只跨绝对门槛。
        fun same(width: Float) = Rect(0f, 0f, width, 1f).let { sharedSampleBounds(listOf(it, it)) }
        assertNull(same(1023f))
        assertEquals(Rect(0f, 0f, 1024f, 1f), same(1024f))
        assertEquals(Rect(0f, 0f, 1025f, 1f), same(1025f))
        // 交叠大于绝对门槛，但共享与分开绘制几乎等面积。
        assertNull(sharedSampleBounds(listOf(Rect(0f, 0f, 2048f, 2048f), Rect(2047f, 0f, 4095f, 2048f))))
    }

    @Test fun menuAllocatesOnlyPassesThatFilterOrSupplyAnImage() {
        for (rasterized in listOf(true, false)) {
            for (shaders in listOf(true, false)) assertEquals(0, menuBlurLayerCount(0, shaders, rasterized))
            for (radius in listOf(160, 200)) {
                assertEquals(1, menuBlurLayerCount(radius, shaders = false, rasterized = rasterized))
                assertEquals(if (rasterized) 10 else 9, menuBlurLayerCount(radius, shaders = true, rasterized = rasterized))
            }
        }
    }

    @Test fun onlyAnActualDownsamplePassCanReadALargerInputGrid() {
        val grid = IntSize(42, 18)
        assertEquals(grid, menuCaptureSize(grid, downsample = false))
        assertEquals(IntSize(168, 72), menuCaptureSize(grid, downsample = true))
    }
}

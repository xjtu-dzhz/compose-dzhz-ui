package io.github.dzhz.ui.glass.live

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.glass.menu.menuBlurLayerCount
import io.github.dzhz.ui.glass.menu.menuCaptureSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GlassPatchTest {
    @Test fun sharedBoundsKeepWindowCoordinatesAndAvoidDrawingTheGapBetweenPatches() {
        val first = Rect(-6f, 9f, 40f, 42f)
        val inside = Rect(-5f, 10f, 30f, 41f)
        val second = Rect(30f, 9f, 78f, 42f)
        val remote = Rect(110f, 10f, 180f, 48f)
        assertNull(sharedSampleBounds(emptyList()))
        assertNull(sharedSampleBounds(listOf(first)))
        assertNull(sharedSampleBounds(listOf(first, remote)))
        assertEquals(first, sharedSampleBounds(listOf(first, inside)))
        assertEquals(Rect(-6f, 9f, 78f, 42f), sharedSampleBounds(listOf(first, second)))
        assertNull(sharedSampleBounds(listOf(first, second, remote)))
    }

    @Test fun menuAllocatesOnlyPassesThatFilterOrSupplyAnImage() {
        for (shaders in listOf(true, false)) assertEquals(0, menuBlurLayerCount(0, shaders))
        for (radius in listOf(160, 200)) {
            assertEquals(2, menuBlurLayerCount(radius, shaders = false))
            assertEquals(10, menuBlurLayerCount(radius, shaders = true))
        }
    }

    @Test fun onlyAnActualDownsamplePassCanReadALargerInputGrid() {
        val grid = IntSize(42, 18)
        assertEquals(grid, menuCaptureSize(grid, downsample = false))
        assertEquals(IntSize(168, 72), menuCaptureSize(grid, downsample = true))
    }
}

package io.github.dzhz.ui.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OverviewCanvasTest {
    private val home = OverviewTransform(Size(800f, 400f), Size(400f, 300f))

    @Test fun invalidGestureSamplesLeaveTheLastValidTransformIntact() {
        val center = home.viewport.center
        val view = home.move(center, 2f, 6f, 30f)
        for (bad in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertEquals(view, view.move(Offset(bad, 0f), 1f, 6f))
            assertEquals(view, view.move(center, bad, 6f))
            assertEquals(view, view.move(center, 1f, 6f, bad))
            assertEquals(view, view.move(center, 1f, 6f, pan = Offset(0f, bad)))
        }
        assertEquals(view, view.move(Offset.Unspecified, 1f, 6f))
        assertEquals(view, view.move(center, 0f, 6f))
        assertEquals(view, view.move(center, 1f, Float.NaN))
    }

    @Test fun fitCentersContentAndInvertsLetterboxing() {
        assertEquals(Offset(0f, 50f), home.toScreen(Offset.Zero))
        assertEquals(Offset(0f, -100f), home.toContent(Offset.Zero))
        assertEquals(home.content.center, home.toContent(home.viewport.center))
    }

    @Test fun simultaneousZoomRotationAndPanKeepTheAnchor() {
        val point = Offset(182f, 161f)
        val pan = Offset(20f, -10f)
        val moved = home.move(point, 3f, 6f, 37f, pan)
        assertTrue((moved.toScreen(home.toContent(point)) - point - pan).getDistance() < 0.001f)
        assertTrue((moved.toContent(point + pan) - home.toContent(point)).getDistance() < 0.001f)
    }

    @Test fun panStopsAtEdgeAndZoomingOutResets() {
        val moved = home.move(home.viewport.center, 10f, 2f, pan = Offset(500f, -500f))
        assertEquals(2f, moved.zoom)
        assertEquals(Offset(200f, 250f), moved.focus)
        assertEquals(home, moved.move(Offset.Zero, 0.25f, 2f))
    }

    @Test fun rotatedCornersRemainReachable() {
        for (angle in listOf(0f, 25f, 45f, 90f, -125f)) {
            val rotated = home.move(home.viewport.center, 4f, 6f, angle)
            val moved = rotated.move(home.viewport.center, 1f, 6f, pan = (home.viewport.center - rotated.toScreen(Offset.Zero)) * 2f)
            val corner = moved.toScreen(Offset.Zero)
            assertTrue(corner.x in -0.001f..400.001f && corner.y in -0.001f..300.001f)
        }
    }

    @Test fun edgeCenteringKeepsRotatedContentInViewAndRestoresItsFocus() {
        val full = OverviewTransform(Size(1000f, 1000f), Size(400f, 480f), allowEdgeCentering = true)
        val center = full.viewport.center
        val marker = Offset(50f, 950f)
        for (angle in listOf(0f, 35f, 90f, -125f)) {
            val zoomed = full.move(center, 2f, 6f, angle)
            val moved = zoomed.move(center, 1f, 6f, pan = center - zoomed.toScreen(marker))
            assertTrue((moved.toContent(center) - marker).getDistance() < 0.001f)
            val wide = moved.resized(Size.Zero).resized(Size(560f, 400f))
            assertEquals(angle, wide.rotation)
            assertEquals(2f, wide.zoom)
            assertTrue((wide.toScreen(marker) - wide.viewport.center).getDistance() < 0.001f)
            val point = wide.viewport.center + Offset(12f, 10f)
            val closer = wide.move(point, 1.5f, 6f)
            assertTrue((closer.toContent(point) - wide.toContent(point)).getDistance() < 0.001f)
            val limit = moved.move(center, 1f, 6f, pan = (center - moved.toScreen(Offset(0f, 1000f))) * 10f)
            assertEquals(Offset(0f, 1000f), limit.toContent(center))
            assertEquals(full, limit.move(center, 0.5f, 6f, -angle))
        }
    }

    @Test fun resizeWithoutExtraSpaceReappliesTheOriginalPanLimits() {
        val zoomed = home.move(home.viewport.center, 2f, 6f, pan = Offset(800f, -400f))
        assertEquals(Offset(200f, 250f), zoomed.focus)
        val resized = zoomed.resized(Size(800f, 300f))
        assertEquals(2f, resized.zoom)
        assertEquals(Offset(800f / 3f, 250f), resized.focus)
    }

    @Test fun initiallyCoveredViewportHasNoInvalidCoordinates() {
        val covered = OverviewTransform(home.content, Size.Zero)
        assertEquals(home.content.center, covered.toContent(Offset.Zero))
        assertEquals(covered, covered.move(Offset.Zero, 2f, 6f))
        assertEquals(home, covered.resized(home.viewport))
    }
}

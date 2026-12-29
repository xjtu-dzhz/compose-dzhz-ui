package io.github.dzhz.ui.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OverviewCanvasTest {
    private val home = OverviewTransform(Size(800f, 400f), Size(400f, 300f))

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
}

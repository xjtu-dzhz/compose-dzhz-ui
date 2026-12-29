package io.github.dzhz.ui.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RouteMapTest {
    @Test
    fun projectsFromTopLeftWithoutStretchingInteriorCoordinates() {
        val mark = RouteMark(0.25f, 0.75f, "A", 1)
        assertEquals(Offset(50f, 75f), mark.centerIn(Size(200f, 100f), 10f))
    }

    @Test
    fun keepsEdgeNumbersVisibleEvenWhenOneAxisIsTooSmall() {
        val mark = RouteMark(1f, 0f, "B", 12)
        assertEquals(Offset(90f, 10f), mark.centerIn(Size(100f, 50f), 10f))
        assertEquals(Offset(8f, 10f), mark.centerIn(Size(16f, 50f), 10f))
        assertEquals(Offset.Zero, mark.centerIn(Size.Zero, 10f))
    }

    @Test
    fun labelsAvoidPinsAndPreviousLabelsOrYieldWhenFull() {
        val map = Size(100f, 80f)
        val point = Offset(50f, 40f)
        val occupied = mutableListOf(Rect(60f, 30f, 90f, 50f))
        fun place() = routeLabelBounds(map, point, 10f, Size(30f, 20f), occupied)
        for (expected in listOf(Rect(10f, 30f, 40f, 50f), Rect(35f, 10f, 65f, 30f), Rect(35f, 50f, 65f, 70f))) {
            assertEquals(expected, place())
            occupied.add(expected)
        }
        assertEquals(null, place())
    }

    @Test
    fun rejectsInvalidCoordinates() {
        for (bad in listOf(-0.1f, 1.1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { RouteMark(bad, 0f, "") }
            assertFailsWith<IllegalArgumentException> { RouteMark(0f, bad, "") }
        }
    }
}

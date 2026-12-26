package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReorderRowsTest {
    private val items = mutableStateListOf("a", "b", "c", "d")
    private val places = HashMap<String, LayoutCoordinates>()

    private fun InputScene.drag(from: Int, rows: Float) {
        val start = Offset(300f - ROW / 2f, ROW * (from + 0.5f))
        touchDown(start)
        for (i in 1..12) touchMove(start + Offset(0f, ROW * rows * i / 12f))
        touchUp(start + Offset(0f, ROW * rows))
        advance(900)
    }

    private fun settled(order: String) {
        assertEquals(order, items.joinToString(""))
        val tops = items.map { places.getValue(it).positionInRoot().y }
        tops.forEachIndexed { i, top -> assertTrue(abs(top - tops[0] - ROW * i) < 1f, "第 $i 行不在自己那格：$tops") }
    }

    /** 被挤开的行曾经停在半路，两行叠在一起。 */
    @Test fun rowsLandInTheirOwnPlaces() = InputScene.run(InputProfile.Touch, {
        ReorderRows(items, { it }, { from, to -> items.add(to, items.removeAt(from)) }, Modifier.width(300.dp)) { name ->
            Spacer(Modifier.size(40.dp).onPlaced { places[name] = it }.weight(1f))
        }
    }) {
        advance(300)
        drag(0, 1f); settled("bacd")
        drag(3, -3f); settled("dbac")
        drag(1, 8f); settled("dacb")
    }

    private companion object { const val ROW = 56f }
}

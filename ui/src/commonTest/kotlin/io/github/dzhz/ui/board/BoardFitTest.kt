package io.github.dzhz.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardFitTest {
    private fun checkGrid(before: BoardLayout, after: BoardLayout) {
        assertEquals(before.groups.map { it.id }, after.groups.map { it.id })
        for (group in after.groups) {
            val original = before.group(group.id)!!
            assertEquals(original.tiles.associate { it.id to it.faceKey }, group.tiles.associate { it.id to it.faceKey })
            for (tile in group.tiles) {
                val source = original.tiles.single { it.id == tile.id }
                assertTrue(tile.w >= source.w && tile.h >= source.h)
                assertEquals(tile, BoardGrid.clampToBoard(tile, grid = true))
                assertTrue(BoardGrid.isFree(tile, group.tiles))
            }
            assertEquals(group.rows * BoardGrid.COLUMNS, group.tiles.sumOf { it.area.toInt() }.toFloat(), group.title)
        }
        assertEquals(after, after.fitVisibleGroups())
    }

}

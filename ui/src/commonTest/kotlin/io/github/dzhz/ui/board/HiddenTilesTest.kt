package io.github.dzhz.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 这一端不显示的卡片：保存时不能弄丢，换一端打开还在。 */
class HiddenTilesTest {
    private fun tile(id: String, face: String, x: Float = 0f, y: Float = 0f, h: Float = 1f) = BoardTile(id, face, x, y, 2f, h)

    @Test fun staysInItsGroupOrMovesToTheNextFreePlace() {
        val shown = tile("g/shared#0", "shared")
        val free = tile("g/free#1", "free", x = 2f)
        val blocked = tile("g/blocked#2", "blocked", h = 2f)
        val stored = BoardLayout(listOf(BoardGroup("g", "一", "#112233", listOf(shown, free, blocked))))
        val merged = BoardLayout(listOf(BoardGroup("g", "一", "#112233", listOf(shown)))).keepingHiddenRoutes(stored, setOf("shared"))
        val tiles = merged.group("g")!!.tiles
        assertEquals(3, tiles.size)
        assertEquals(free, tiles.first { it.id == free.id })
        assertEquals(2f to 2f, tiles.first { it.id == blocked.id }.let { it.w to it.h })
        assertTrue(merged.isConsistent())
    }

    @Test fun aDeletedGroupComesBackOnlyForItsHiddenTiles() {
        val only = tile("only/x#1", "hidden")
        val a = BoardGroup("a", "A", tiles = listOf(tile("a/s#0", "shared")))
        val c = BoardGroup("c", "C", tiles = listOf(tile("c/t#2", "tail")))
        val stored = BoardLayout(listOf(a, BoardGroup("only", "另一端的", "#FF5500", listOf(only)), BoardGroup("gone", "删了", tiles = listOf(tile("g/t#3", "tail"))), c))
        val merged = BoardLayout(listOf(a, c)).keepingHiddenRoutes(stored, setOf("shared", "tail"))
        assertEquals(listOf("a", "only", "c"), merged.groups.map { it.id })
        assertEquals(BoardGroup("only", "另一端的", "#FF5500", listOf(only)), merged.group("only"))
    }

    @Test fun oneMovedOutOfADeletedGroupIsNotDoubled() {
        val stored = BoardLayout(listOf(
            BoardGroup("quick", tiles = listOf(tile("quick/s#0", "shared"))),
            BoardGroup("custom", tiles = listOf(tile("custom/o#0", "other"), tile("custom/h#0", "hidden", x = 2f))),
        ))
        val saved = stored.removeGroupKeepingLast("custom", "quick").keepingHiddenRoutes(stored, setOf("shared", "other"))
        assertNull(saved.group("custom"))
        assertEquals(1, saved.groups.flatMap { it.tiles }.count { it.faceKey == "hidden" })
        assertTrue(saved.isConsistent())
    }
}

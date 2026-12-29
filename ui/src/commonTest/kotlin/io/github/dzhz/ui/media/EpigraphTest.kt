package io.github.dzhz.ui.media

import kotlin.test.Test
import kotlin.test.assertEquals

class EpigraphTest {
    @Test
    fun breaksShortCoupletsAfterPunctuation() {
        assertEquals("山高，\n水长。", epigraphLines("山高，水长。"))
        assertEquals("山高；\n水长。", epigraphLines("山高；水长。"))
    }

    @Test
    fun leavesExplicitBreaksAndLongOrIncompleteClausesAlone() {
        for (quote in listOf("山高，\n水长。", "山，", "，水", "无标点", "山，" + "水".repeat(15), "山".repeat(14) + "，水")) {
            assertEquals(quote, epigraphLines(quote))
        }
    }
}

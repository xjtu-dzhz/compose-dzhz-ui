package io.github.dzhz.ui.controls

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LetterIndexTest {
    @Test fun lettersSkipEmptyOnes() {
        val has = setOf("B", "L", "Z")
        assertEquals("B", LetterKeys[letterAt(0f, LetterKeys, has)])
        assertEquals("L", LetterKeys[letterAt(0.45f, LetterKeys, has)])
        assertEquals("Z", LetterKeys[letterAt(1f, LetterKeys, has)])
        assertEquals(-1, letterAt(0.5f, LetterKeys, emptySet()))
        val rows = letterRows(27, 11)
        assertTrue(rows.size <= 11 && rows.first() == 0 && rows.last() == 26 && rows.any { it == null })
        assertEquals(27, letterRows(27, 40).size)
    }
}

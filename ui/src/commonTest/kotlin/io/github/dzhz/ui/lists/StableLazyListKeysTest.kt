package io.github.dzhz.ui.lists

import kotlin.test.Test
import kotlin.test.assertEquals

class StableLazyListKeysTest {
    @Test fun duplicatesKeepDistinctKeysWhenOtherRowsMove() {
        val before = listOf("a", "b", "a").stableLazyListKeys { it }
        val after = listOf("b", "a", "a").stableLazyListKeys { it }
        assertEquals(3, before.toSet().size)
        assertEquals(listOf(before[1], before[0], before[2]), after)
    }

    @Test fun keysContainingTheSeparatorStayDistinct() {
        val keys = listOf("r", "r", "r#1", "r#1#0").stableLazyListKeys { it }
        assertEquals(keys.size, keys.toSet().size)
    }
}

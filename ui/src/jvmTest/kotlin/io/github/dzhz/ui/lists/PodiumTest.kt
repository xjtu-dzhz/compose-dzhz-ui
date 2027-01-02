package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

/** 台子长高时占的地方不变，外面的列表和面板才不会跟着跳。 */
class PodiumTest {
    @Test fun growingKeepsItsSize() {
        val heights = mutableListOf<Int>()
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.onSizeChanged { heights += it.height }) { Podium(listOf("甲", "乙", "丙").map { PodiumPlace(it, "100") }) }
        }) { advance(2000) }
        assertEquals(1, heights.distinct().size, "高度变过：$heights")
    }
}

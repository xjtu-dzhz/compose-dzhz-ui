package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NewsRowTest {
    private fun InputScene.state(title: String) = findNode(title)!!.config.getOrNull(SemanticsProperties.StateDescription)

    /** 圆点和字重读屏都念不出来，没看过要说出来；组名可以按标题跳。 */
    @Test fun unreadRowsAndGroupTitlesAreAnnounced() = InputScene.run(InputProfile.Touch, {
        LazyColumn {
            rowGroup("今天", listOf("没看过的", "看过的"), key = { it }) { title, _ ->
                NewsRow(title, "来源", onClick = {}, unread = title == "没看过的")
            }
        }
    }) {
        assertEquals("未读", state("没看过的"))
        assertNull(state("看过的"))
        assertTrue(SemanticsProperties.Heading in findNode("今天")!!.config)
    }

    @Test fun anEmptyNoteTakesNoSpace() = InputScene.run(InputProfile.Touch, {
        Column {
            NewsRow("有说明", "来源", onClick = {})
            NewsRow("没有说明", "", onClick = {})
        }
    }) {
        assertEquals(52f, findNode("没有说明")!!.boundsInRoot.height, 1f)
        assertTrue(findNode("有说明")!!.boundsInRoot.height > 60f)
    }

    /** 系统字号放大一倍，第一行的中线在 15 + 44 / 2 = 37，圆点也在那里。 */
    @Test fun theDotStaysOnTheFirstLineWithLargeFonts() = InputScene.run(InputProfile.Touch, {
        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
            NewsRow("没看过的", "来源", onClick = {}, unread = true)
        }
    }) {
        advance(800)
        assertTrue(luminance(10, 37) < 0.6f)
        assertTrue(luminance(10, 26) > 0.9f)
    }
}

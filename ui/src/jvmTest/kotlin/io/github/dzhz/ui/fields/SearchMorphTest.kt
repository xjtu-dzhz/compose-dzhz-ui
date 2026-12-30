package io.github.dzhz.ui.fields

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SearchMorphTest {
    @Test fun cancellingSearchOnlyClearsItsOwnFocus() {
        var open by mutableStateOf(false)
        val draft = FocusRequester()
        var editing = false
        InputScene.run(InputProfile.Touch, {
            val morph = rememberSearchMorph(open)
            Box(Modifier.fillMaxWidth().height(64.dp)) {
                BasicTextField("草稿", {}, Modifier.focusRequester(draft).onFocusChanged { editing = it.isFocused })
                SearchMorphField(morph, open, "查询", {}, { open = false })
            }
        }) {
            assertTrue(draft.requestFocus())
            open = true; frame(); frame()
            open = false; advance(900)
            assertTrue(editing)
            open = true; advance(900)
            assertFalse(editing)
            assertTrue(draft.requestFocus())
            open = false; advance(900)
            assertTrue(editing)
        }
    }

    /** 圆钮拉开成搜索框：能输入、能清空，取消后圆钮回来、还能再点开。 */
    @Test fun searchOpensTypesAndCloses() {
        var open by mutableStateOf(false)
        var text by mutableStateOf("")
        InputScene.run(InputProfile.Touch, {
            val morph = rememberSearchMorph(open)
            Box(Modifier.fillMaxWidth().height(64.dp)) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 60.dp)) { SearchMorphButton(morph, { open = true }) }
                SearchMorphField(morph, open, text, { text = it }, { open = false })
            }
        }) {
            repeat(2) {
                val button = assertNotNull(find("搜索"))
                touchDown(button); touchUp(button); advance(1500)
                assertTrue(open)
                text = "成绩"; advance(400)
                val clear = assertNotNull(find("清除"))
                touchDown(clear); touchUp(clear); advance(400)
                assertEquals("", text)
                val cancel = assertNotNull(find("取消"))
                touchDown(cancel); touchUp(cancel); advance(1500)
                assertTrue(!open)
                assertEquals(null, find("取消"))
            }
        }
    }

    /** 不在玻璃顶栏上的实底圆钮也报自己的位置：收起时回到它那儿，不会飞去最右边压住别的按钮。 */
    @Test fun solidButtonReportsWhereItIs() {
        lateinit var morph: SearchMorph
        InputScene.run(InputProfile.Touch, {
            morph = rememberSearchMorph(false)
            Box(Modifier.fillMaxWidth().height(64.dp)) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 60.dp)) { SearchMorphButton(morph, {}) }
            }
        }) {
            val button = assertNotNull(find("搜索"))
            val surface = assertNotNull(morph.anchor.surfaceBoundsInWindow)
            assertEquals(button.x, surface.center.x, 1f)
            assertEquals(40f, surface.width, 1f)
        }
    }
}

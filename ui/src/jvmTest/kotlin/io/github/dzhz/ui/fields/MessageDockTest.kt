package io.github.dzhz.ui.fields

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.page.BottomDock
import io.github.dzhz.ui.page.reportBottomDock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MessageDockTest {
    @Test fun multilineDraftStaysAboveTheKeyboardAndKeepsItsSelection() {
        var inset by mutableStateOf(0)
        var value by mutableStateOf(TextFieldValue("第一行"))
        val focus = FocusRequester()
        lateinit var window: Any
        InputScene.run(InputProfile.Touch, {
            window = LocalWindowInfo.current
            Box(Modifier.fillMaxSize().padding(bottom = inset.dp), contentAlignment = Alignment.BottomCenter) {
                MessageField(value, { value = it }, "消息", Modifier.reportBottomDock(), focusRequester = focus) {
                    Text("发送")
                }
            }
        }) {
            assertTrue(focus.requestFocus()); advance(500)
            val top = assertNotNull(BottomDock.topIn(window))
            val send = assertNotNull(find("发送"))
            val draft = TextFieldValue("第一行\n第二行\n第三行", TextRange(4, 7))
            value = draft
            repeat(20) { frame(); assertEquals(send.y, assertNotNull(find("发送")).y, 1f) }
            advance(600)
            val taller = assertNotNull(BottomDock.topIn(window))
            assertTrue(taller < top)
            for (height in listOf(80, 220, 80, 0)) {
                inset = height; advance(100)
                assertEquals(taller - height, BottomDock.topIn(window))
                assertEquals(send.y - height, assertNotNull(find("发送")).y, 1f)
                assertEquals(draft, value)
            }
            press(Key.Backspace)
            assertEquals("第一行\n\n第三行", value.text)
        }
        assertNull(BottomDock.topIn(window))
    }

    @Test fun refillingTheSameTextDoesNotReviveTheOldCursor() {
        var text by mutableStateOf("甲乙丙")
        val focus = FocusRequester()
        InputScene.run(InputProfile.Pointer, {
            MessageField(text, { text = it }, "消息", focusRequester = focus)
        }) {
            assertTrue(focus.requestFocus()); advance(300)
            press(Key.DirectionLeft)
            text = ""; advance(100)
            text = "甲乙丙"; advance(100)
            press(Key.Backspace)
            assertEquals("甲乙", text)
        }
    }
}

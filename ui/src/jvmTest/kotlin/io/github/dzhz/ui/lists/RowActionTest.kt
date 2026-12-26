package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

/** 行后面直接跟大括号写的是点，不是长按；开关行点哪儿都切换。 */
class RowActionTest {
    @Test fun trailingLambdaIsTheTap() {
        var taps = 0
        InputScene.run(InputProfile.Touch, { ListRow("课程成绩", chevron = true) { taps++ } }) {
            val at = find("课程成绩")!!
            touchDown(at); touchUp(at); advance(900)
            assertEquals(1, taps)
        }
    }

    @Test fun tappingTheTitleTurnsTheSwitch() {
        var on by mutableStateOf(false)
        InputScene.run(InputProfile.Touch, { Column { SwitchPreference("自动同步", on, { on = it }) } }) {
            val at = find("自动同步")!!
            touchDown(at); touchUp(at); advance(900)
            assertEquals(true, on)
        }
    }
}

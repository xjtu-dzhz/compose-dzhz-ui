package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals

/** 按住确认、提交中不接点按。 */
class PillButtonGestureTest {
    private val done = mutableListOf<String>()

    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

    @Test fun holdRunsOnlyWhenHeldLongEnough() = run({ PillButton("按住删除", { done += "删" }, Modifier.fillMaxWidth(), holdToConfirm = true) }) {
        val at = Offset(200f, 26f)
        touchDown(at); advance(400); touchUp(at); advance(600)
        assertEquals(emptyList(), done)
        touchDown(at); advance(1000); touchUp(at); advance(600)
        assertEquals(listOf("删"), done)
    }

    @Test fun busyButtonIgnoresTaps() {
        var phase by mutableStateOf(ButtonPhase.Idle)
        run({ PillButton("提交", { done += "交"; phase = ButtonPhase.Busy }, Modifier.fillMaxWidth(), phase = phase) }) {
            val at = Offset(200f, 26f)
            repeat(3) { touchDown(at); touchUp(at); advance(120) }
            assertEquals(listOf("交"), done)
        }
    }
}

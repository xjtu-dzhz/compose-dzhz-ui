package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

/** 父层只接走第一次抬手。子控件要取消本次操作，下一次仍能正常提交。 */
class ConsumedReleaseTest {
    private fun scene(content: @Composable () -> Unit, test: InputScene.() -> Unit) {
        var taken = false
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (!taken) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                        if (change.previousPressed && !change.pressed) {
                            change.consume()
                            taken = true
                        }
                    }
                }
            }) { content() }
        }, test)
        assertEquals(true, taken)
    }

    @Test fun wheelIgnoresTravelReportedOnlyByAConsumedRelease() {
        val changes = mutableListOf<Int>()
        scene({ AppWheelPicker(9, { changes += it }, 0..23, "小时", Modifier.width(100.dp)) }) {
            touchDown(Offset(50f, 67f))
            touchUp(Offset(50f, -3f))
            advance(600)
            assertEquals(emptyList(), changes)
            val below = Offset(50f, 115f)
            touchDown(below); touchUp(below)
            advance(600)
            assertEquals(listOf(10), changes)
        }
    }

    @Test fun sliderDoesNotFinishADragWhenTheParentTakesTheRelease() {
        var value by mutableStateOf(0f)
        var finished = 0
        scene({ AppSlider(value, { value = it }, onValueChangeFinished = { finished++ }) }) {
            touchDown(Offset(16.5f, 16f))
            touchMove(Offset(200f, 16f))
            assertEquals(0.5f, value, 0.01f)
            touchUp(Offset(380f, 16f))
            advance(600)
            assertEquals(0.5f, value, 0.01f)
            assertEquals(0, finished)
            touchDown(Offset(200f, 16f))
            touchMove(Offset(290f, 16f))
            touchUp(Offset(290f, 16f))
            assertEquals(1, finished)
        }
    }
}

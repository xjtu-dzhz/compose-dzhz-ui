package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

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

    @Test fun eachHoldStartsAFreshCountdown() = run({
        PillButton("删除", { done += "删" }, Modifier.fillMaxWidth(), holdToConfirm = true)
    }) {
        val at = Offset(200f, 26f)
        repeat(2) { touchDown(at); advance(550); touchUp(at) }
        assertEquals(emptyList(), done)
        touchDown(at); advance(180); touchMove(Offset(200f, 160f)); advance(950); touchUp(at)
        assertEquals(emptyList(), done)
        touchDown(at); advance(1900); touchUp(at)
        assertEquals(listOf("删"), done)
    }

    @Test fun scrollTakingTheLastMoveCancelsHoldWithoutAnotherEvent() = run({
        Box(Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val change = awaitPointerEvent().changes.first()
                    if (change.previousPressed && change.pressed) change.consume()
                }
            }
        }) {
            PillButton("删除", { done += "删" }, Modifier.fillMaxWidth(), holdToConfirm = true)
        }
    }) {
        val at = Offset(200f, 26f)
        touchDown(at); touchMove(at + Offset(0f, 16f)); advance(1000); touchUp(at)
        assertEquals(emptyList(), done)
    }

    @Test fun disablingOrRemovingTheButtonDoesNotConfirm() {
        var enabled by mutableStateOf(true)
        var present by mutableStateOf(true)
        run({ if (present) PillButton("删除", { done += "删" }, Modifier.fillMaxWidth(), enabled = enabled, holdToConfirm = true) }) {
            val at = Offset(200f, 26f)
            touchDown(at); advance(300)
            enabled = false
            advance(950); touchUp(at)
            enabled = true
            advance(150); touchDown(at); advance(300)
            present = false
            advance(950); touchUp(at)
            assertEquals(emptyList(), done)
        }
    }

    @Test fun initiallyBusyShortTaskStaysQuietThenLongWaitAllowsRetry() {
        var phase by mutableStateOf(ButtonPhase.Busy)
        run({ PillButton("重试", { done += "重试" }, Modifier.fillMaxWidth(), phase = phase, busyText = "提交中") }) {
            val at = Offset(200f, 26f)
            touchDown(at); touchUp(at)
            assertNull(find("提交中"))
            phase = ButtonPhase.Idle
            advance(300)
            assertNull(find("提交中"))
            phase = ButtonPhase.Busy
            advance(340)
            assertNotNull(find("提交中"))
            phase = ButtonPhase.Idle
            advance(100)
            touchDown(at); touchUp(at)
            assertEquals(emptyList(), done)
            advance(400)
            touchDown(at); touchUp(at)
            assertEquals(listOf("重试"), done)
        }
    }
}

package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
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

class HoldKeyGestureTest {
    private val events = mutableListOf<String>()
    private var phase by mutableStateOf(HoldPhase.Idle)
    private var enabled by mutableStateOf(true)
    private var armed = false
    private val at = Offset(21f, 141f)
    private val above = at - Offset(0f, 80f)

    @Composable
    private fun Voice() {
        HoldKey(
            phase, modifier = Modifier.padding(top = 120.dp), enabled = enabled,
            onStart = { events += "开始"; phase = HoldPhase.Listening },
            onEnd = { events += if (armed) "丢弃" else "发送"; phase = HoldPhase.Idle; armed = false },
            onArm = { armed = it; events += if (it) "取消" else "恢复" },
            onTap = { events += "点按" },
        )
    }

    @Test fun releaseAloneCanEnterOrLeaveCancelZone() {
        InputScene.run(InputProfile.Touch, { Voice() }) {
            touchDown(at); advance(800); touchUp(above)
            assertEquals(listOf("开始", "取消", "丢弃"), events)
            events.clear()
            touchDown(at); advance(800); touchMove(above); touchUp(at)
            assertEquals(listOf("开始", "取消", "恢复", "发送"), events)
        }
    }

    @Test fun disablingCancelsBothAPendingAndALiveHold() {
        InputScene.run(InputProfile.Touch, { Voice() }) {
            touchDown(at)
            enabled = false
            advance(800); touchUp(at)
            assertEquals(emptyList(), events)
            enabled = true
            advance(150); touchDown(at); advance(800)
            enabled = false
            advance(150); touchUp(at)
            assertEquals(listOf("开始", "取消", "丢弃"), events)
            enabled = true
            advance(150); touchDown(at); touchUp(at)
            assertEquals("点按", events.last())
        }
    }

    @Test fun consumedReleaseEndsOnceWithoutSending() {
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                        if (change.previousPressed && !change.pressed) change.consume()
                    }
                }
            }) { Voice() }
        }) {
            touchDown(at); advance(800); touchUp(at)
            assertEquals(listOf("开始", "取消", "丢弃"), events)
        }
    }
}

package io.github.dzhz.ui.input

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ForwardWheelTest {
    private val point = Offset(150f, 40f)
    private var first = 0f
    private var second = 0f
    private var target = ScrollableState { first += it; it }

    private fun scene(test: InputScene.() -> Unit) = InputScene.run(InputProfile.Pointer, {
        Box(Modifier.fillMaxSize().forwardWheel { target })
    }, test)

    @Test fun switchingTheScrollTargetDoesNotSendTheNextWheelToThePreviousPage() = scene {
        wheel(point, 3f, ctrl = false)
        val beforeSwitch = first
        assertTrue(beforeSwitch > 0f)
        target = ScrollableState { second += it; it }
        wheel(point, 1f, ctrl = false); advance(700)
        assertEquals(beforeSwitch, first)
        assertEquals(WheelStep.value, second, 1f)
    }

    @Test fun pressingStopsTheRemainingForwardedMovement() = scene {
        wheel(point, 3f, ctrl = false)
        val beforePress = first
        assertTrue(beforePress > 0f)
        touchDown(point); advance(500)
        assertEquals(beforePress, first)
        touchUp(point)
    }

    @Test fun changingPagesAlsoStopsTheTailWithoutAnotherWheelEvent() = scene {
        wheel(point, 3f, ctrl = false)
        val beforeSwitch = first
        assertTrue(beforeSwitch > 0f)
        target = ScrollableState { second += it; it }
        advance(500)
        assertEquals(beforeSwitch, first)
        assertEquals(0f, second)
    }
}

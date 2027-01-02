package io.github.dzhz.ui.overlay

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.LocalContainerTopInset
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DockScrollTest {
    private val state = DockSheetState()
    private val scroll = ScrollState(100)
    private var dismissed = 0

    private fun scene(modifier: Modifier = Modifier, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        DockSheet(state, true, { dismissed++ }, null, { 52f }, modifier, floor = DockDetent.Half) {
            Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Box(Modifier.height(1800.dp))
            }
        }
    }) {
        advance(1200)
        test()
    }

    @Test fun contentStartsBelowTheHandleWithSomeRoom() {
        var top = 0.dp
        InputScene.run(InputProfile.Touch, {
            DockSheet(state, true, {}, null, { 52f }, floor = DockDetent.Half) { bar -> if (!bar) top = LocalContainerTopInset.current }
        }) {
            advance(1200)
            assertEquals(32.dp, top)
        }
    }

    @Test fun listUsesItsRangeBeforeTheSheetAndReversalReturnsTheRemainder() = scene {
        touchDown(Offset(200f, 360f))
        touchMove(Offset(200f, 420f))
        assertTrue(scroll.value in 1..99)
        assertEquals(0f, state.pull.value)
        val remaining = scroll.value
        touchMove(Offset(200f, 520f))
        assertEquals(0, scroll.value)
        assertEquals(100f - remaining, state.pull.value, 1f)
        touchMove(Offset(200f, 420f))
        assertEquals(0f, state.pull.value, 1f)
        assertEquals(remaining.toFloat(), scroll.value.toFloat(), 1f)
        touchUp(Offset(200f, 420f))
        advance(900)
        assertEquals(0, dismissed)
        assertEquals(DockDetent.Half, state.target)
    }

    @Test fun resizingDuringPullReturnsOnlyTheRemainingDistanceToTheSheet() {
        val room = mutableIntStateOf(800)
        scene(Modifier.layout { child, constraints ->
            val placed = child.measure(Constraints.fixed(constraints.maxWidth, room.intValue))
            layout(placed.width, placed.height) { placed.place(0, 0) }
        }) {
            val at = Offset(200f, 340f)
            touchDown(at)
            touchMove(at + Offset(0f, 170f))
            assertEquals(0, scroll.value)
            val pull = state.pull.value
            assertTrue(pull in 1f..70f)
            val initial = state.heights.at(1f)
            room.intValue = 500
            frame()
            assertTrue(state.heights.at(2f) < initial)
            touchMove(at)
            assertEquals(0f, state.pull.value, 1f)
            assertEquals(170f - pull, scroll.value.toFloat(), 1f)
            touchUp(at)
            advance(900)
            assertEquals(0, dismissed)
            assertEquals(DockDetent.Half, state.target)
            assertEquals(1f, state.level.value, 0.001f)
        }
    }

    @Test fun pullPastTheListStartDismissesOnceOnRelease() = scene {
        touchDown(Offset(200f, 340f))
        for (i in 1..15) touchMove(Offset(200f, 340f + 20f * i))
        assertEquals(0, dismissed)
        assertEquals(0, scroll.value)
        assertTrue(state.pull.value > 96f)
        touchUp(Offset(200f, 640f))
        advance(900)
        assertEquals(1, dismissed)
    }

    @Test fun consumedReleaseRestoresTheSheetEvenPastDismissDistance() = scene(Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                if (change.previousPressed && !change.pressed) {
                    change.consume()
                    break
                }
            }
        }
    }) {
        touchDown(Offset(200f, 340f))
        for (i in 1..15) touchMove(Offset(200f, 340f + 20f * i))
        assertTrue(state.pull.value > 96f)
        touchUp(Offset(200f, 640f))
        advance(900)
        assertEquals(0, dismissed)
        assertEquals(0f, state.pull.value, 0.5f)
        assertEquals(DockDetent.Half, state.target)
        touchDown(Offset(200f, 340f))
        for (i in 1..10) touchMove(Offset(200f, 340f + 20f * i))
        touchUp(Offset(200f, 540f))
        advance(900)
        assertEquals(1, dismissed)
    }

    @Test fun reversingToAnInterruptedSpringResumesItsOriginalTarget() = scene {
        val handle = Offset(200f, state.now.top + 10f)
        touchDown(handle); touchUp(handle)
        advance(64)
        assertEquals(DockDetent.Full, state.target)
        assertTrue(state.level.value > 1f && state.level.value < 2f)
        val at = Offset(200f, 340f)
        touchDown(at)
        touchMove(at + Offset(0f, 170f))
        assertEquals(0, scroll.value)
        assertTrue(!state.level.isRunning)
        touchMove(at)
        assertTrue(scroll.value > 0)
        touchUp(at)
        advance(1100)
        assertEquals(0, dismissed)
        assertEquals(DockDetent.Full, state.target)
        assertEquals(2f, state.level.value, 0.001f)
        assertEquals(0f, state.pull.value, 0.5f)
    }

    @Test fun cancellingHandleDragRestoresFullThenSlowReleaseDismisses() = directDrag(handle = true)

    @Test fun cancellingBodyDragRestoresHalfThenSlowReleaseDismisses() = directDrag(handle = false)

    private fun directDrag(handle: Boolean) {
        var cancelNext = false
        val host = Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                    if (cancelNext && change.previousPressed && !change.pressed) {
                        change.consume()
                        cancelNext = false
                    }
                }
            }
        }
        InputScene.run(InputProfile.Touch, {
            // 没有滚动子项，分别走把手和面板本身的 draggable。
            DockSheet(state, true, { dismissed++ }, null, { 52f }, host, floor = DockDetent.Half) {
                Box(Modifier.fillMaxSize())
            }
        }) {
            advance(1200)
            if (handle) {
                val grip = Offset(200f, state.now.top + 12f)
                touchDown(grip); touchUp(grip)
                advance(900)
            }
            val original = if (handle) DockDetent.Full else DockDetent.Half
            assertEquals(original, state.target)
            val at = Offset(200f, state.now.top + if (handle) 12f else 160f)
            fun pullAndStop() {
                touchDown(at)
                for (i in 1..18) touchMove(at + Offset(0f, 20f * i))
                val end = at + Offset(0f, 360f)
                repeat(12) { touchMove(end) }
                assertTrue(state.pull.value > 96f)
                assertEquals(0, dismissed)
                touchUp(end)
                advance(1000)
            }
            cancelNext = true
            pullAndStop()
            assertTrue(!cancelNext)
            assertEquals(0, dismissed)
            assertEquals(original, state.target)
            assertEquals(original.ordinal.toFloat(), state.level.value, 0.001f)
            assertEquals(0f, state.pull.value, 0.5f)
            pullAndStop()
            assertEquals(1, dismissed)
        }
    }
}

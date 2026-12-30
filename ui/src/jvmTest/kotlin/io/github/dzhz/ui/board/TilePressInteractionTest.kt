package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TilePressInteractionTest {
    private val source = MutableInteractionSource()
    private val scroll = ScrollState(0)
    private val enabled = mutableStateOf(true)
    private lateinit var pressed: State<Boolean>
    private var clicks = 0
    private val point = Offset(100f, 160f)

    private fun scene(test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        pressed = source.collectIsPressedAsState()
        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.width(200.dp).height(1600.dp)) {
                if (enabled.value) {
                    Box(
                        Modifier.width(200.dp).height(200.dp)
                            .instantPress(source)
                            .clickable(interactionSource = source, indication = null) { clicks++ },
                    )
                }
            }
        }
    }, test)

    @Test fun scrollingCancelsPressBeforeLiftAndNextTapStillWorks() = scene {
        touchDown(point)
        touchMove(point - Offset(0f, 4f))
        assertTrue(pressed.value)
        val dragged = point - Offset(0f, 56f)
        touchMove(dragged)
        frame()
        assertTrue(scroll.value > 0)
        assertFalse(pressed.value, "列表接管后，未抬手也应撤销按压")
        advance(160)
        touchUp(dragged)
        assertEquals(0, clicks)
        touchDown(dragged)
        touchUp(dragged)
        advance(160)
        assertEquals(1, clicks)
        assertFalse(pressed.value)
    }

    @Test fun leavingTheTileCancelsPressWithoutScrolling() = scene {
        touchDown(point)
        frame()
        assertTrue(pressed.value)
        val outside = Offset(300f, point.y)
        touchMove(outside)
        frame()
        assertEquals(0, scroll.value)
        assertFalse(pressed.value)
        touchUp(outside)
        assertEquals(0, clicks)
    }

    @Test fun removingClickLayerDuringPressDoesNotLeaveTheTilePressed() = scene {
        touchDown(point)
        frame()
        assertTrue(pressed.value)
        enabled.value = false
        advance(80)
        assertFalse(pressed.value)
        touchUp(point)
        assertEquals(0, clicks)
    }
}

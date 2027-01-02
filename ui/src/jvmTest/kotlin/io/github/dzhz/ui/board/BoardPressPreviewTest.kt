@file:OptIn(io.github.dzhz.ui.board.ExperimentalBoardPressPreview::class)

package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.base.PreparationBudget
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardPressPreviewTest {
    private val source = MutableInteractionSource()
    private val scroll = ScrollState(0)
    private val key = mutableStateOf("weather")
    private val mounted = mutableStateOf(true)
    private val events = mutableListOf<String>()
    private val preview = BoardPressPreview { id ->
        events.add(id)
        val finish: (Boolean) -> Unit = { released -> events.add(if (released) "up" else "cancel") }
        finish
    }
    private val down = Offset(80f, 145f)
    private fun scene(
        customPreview: BoardPressPreview? = preview,
        budget: PreparationBudget? = null,
        block: InputScene.() -> Unit,
    ) = InputScene.run(InputProfile.Touch, {
        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.width(200.dp).height(1600.dp)) {
                if (mounted.value) {
                    Box(Modifier.width(200.dp).height(200.dp).instantPress(source, customPreview, key.value, budget))
                }
            }
        }
    }, block)

    @Test fun earlyScrollCancelsWithoutStealingMovement() = scene {
        touchDown(down)
        touchMove(Offset(80f, 65f))
        touchMove(Offset(80f, 40f))
        assertTrue(scroll.value > 0)
        assertEquals(listOf("weather", "cancel"), events)
        touchUp(Offset(80f, 40f))
        assertEquals(2, events.size)
    }

    @Test fun leavingOrChangingCardCancelsExactlyOnce() = scene {
        touchDown(down)
        val outside = Offset(300f, down.y)
        touchMove(outside)
        touchUp(outside)
        touchDown(down)
        key.value = "book"
        frame()
        touchUp(down)
        touchDown(down)
        touchUp(down)
        assertEquals(listOf("weather", "cancel", "weather", "cancel", "book", "up"), events)
    }

    @Test fun secondFingerInvalidatesTheSingleCandidate() = scene {
        val other = Offset(120f, 140f)
        fingers(PointerEventType.Press, down to true)
        fingers(PointerEventType.Press, down to true, other to true)
        fingers(PointerEventType.Release, down to true, other to false)
        fingers(PointerEventType.Release, down to false)
        assertEquals(listOf("weather", "cancel"), events)
    }

    @Test fun disposeDuringPressCancelsAndReleasesBudget() {
        val budget = PreparationBudget({ true })
        scene(budget = budget) {
            touchDown(down)
            assertEquals(listOf("weather"), events)
            assertNull(budget.request(PreparationBudget.Part.Shader))
            mounted.value = false
            frame()
            assertEquals(listOf("weather", "cancel"), events)
            assertNotNull(budget.request(PreparationBudget.Part.Shader)).release()
        }
    }

    @Test fun noPreviewDoesNotOccupyPreparationBudget() {
        val budget = PreparationBudget({ true })
        scene(customPreview = null, budget = budget) {
            touchDown(down)
            val ticket = assertNotNull(budget.request(PreparationBudget.Part.Tab))
            ticket.release()
            touchUp(down)
            assertTrue(events.isEmpty())
        }
    }

    @Test fun occupiedBudgetSkipsPreviewWithoutBlockingPress() {
        val budget = PreparationBudget({ true })
        val held = assertNotNull(budget.request(PreparationBudget.Part.Shader))
        try {
            scene(budget = budget) {
                touchDown(down)
                touchUp(down)
                assertTrue(events.isEmpty())
            }
        } finally {
            held.release()
        }
    }

    @Test fun normalClickBeforeClickableDeliversUp() {
        var clicks = 0
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.width(200.dp).height(200.dp)
                        .instantPress(source, preview, key.value)
                        .clickable(interactionSource = source, indication = null) { clicks++ },
                )
            }
        }) {
            touchDown(down)
            touchUp(down)
            advance(100)
            assertEquals(1, clicks)
            assertEquals(listOf("weather", "up"), events)
        }
    }
}

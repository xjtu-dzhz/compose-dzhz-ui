package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class SeatCellTest {
    /** 有人的座位选不了，但还能长按收藏，等它空出来。 */
    @Test fun aTakenSeatCanStillBeSaved() {
        val events = mutableListOf<String>()
        InputScene.run(InputProfile.Touch, { SeatCell("A1", SeatState.Taken, { events += "选" }, Modifier.width(60.dp), onLongClick = { events += "收藏" }) }) {
            val at = Offset(30f, 24f)
            touchDown(at); touchUp(at); advance(400)
            assertEquals(emptyList(), events)
            touchDown(at); advance(700); touchUp(at); advance(100)
            assertEquals(listOf("收藏"), events)
        }
    }
}

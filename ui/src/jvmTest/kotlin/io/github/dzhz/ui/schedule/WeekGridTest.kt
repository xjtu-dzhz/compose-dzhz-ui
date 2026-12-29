package io.github.dzhz.ui.schedule

import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertNotNull

class WeekGridTest {
    /** 午休里的一件事只跨一段空档，但放开以后有一节半高，地点放得下就要写。 */
    @Test fun anItemInTheBreakShowsItsPlace() = InputScene.run(InputProfile.Touch, {
        WeekGrid(
            List(5) { WeekDay("$it") }, listOf(WeekRow("4", 660, 710), WeekRow("5", 840, 890)),
            listOf(WeekItem("lunch", 1, 730, 810, "午饭", Color.Red, note = "东楼")), {},
        )
    }) {
        advance(800)
        assertNotNull(find("东楼"))
    }
}

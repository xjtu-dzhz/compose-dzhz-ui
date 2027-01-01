package io.github.dzhz.ui.board

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardColumnWidthTest {
    @Test fun matchingFirstMeasurementSkipsRecompositionButWindowAndDensityChangesPropagate() {
        val session = BoardDragSession()
        val estimated = mutableFloatStateOf(984f)
        val density = mutableFloatStateOf(3f)
        val columns = mutableIntStateOf(1)
        val widths = mutableListOf<Float>()
        InputScene.run(InputProfile.Touch, {
            val metrics = Density(density.floatValue).boardMetrics(columns.intValue)
            val width = rememberBoardColumnWidth(session, estimated.floatValue, metrics)()
            SideEffect { widths += width }
        }) {
            assertEquals(984f, widths.last())
            widths.clear()
            session.boardWidth = 984f
            advance(48)
            assertEquals(emptyList(), widths)
            session.boardWidth = 1008f
            advance(48)
            columns.intValue = 2
            advance(48)
            density.floatValue = 2f
            advance(48)
            session.boardWidth = 0f
            advance(48)
            estimated.floatValue = 960f
            advance(48)
            columns.intValue = 1
            advance(48)
            assertEquals(listOf(1008f, 468f, 480f, 468f, 456f, 960f), widths)
        }
    }
}

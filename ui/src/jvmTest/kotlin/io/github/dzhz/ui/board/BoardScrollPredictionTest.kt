package io.github.dzhz.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardScrollPredictionTest {
    @Test
    fun biasesLookaheadInScrollDirectionAndKeepsResidentSeparate() {
        val predictor = BoardScrollPredictor(residentBelowFactor = 2f, maxLookaheadFactor = 3f)
        val vh = 800
        predictor.update(offsetPx = 0, frameNs = 0L, viewportHeightPx = vh)
        predictor.update(offsetPx = 40, frameNs = 16_000_000L, viewportHeightPx = vh)
        val down = predictor.lookahead(vh)
        assertEquals(ScrollDirection.Down, down.direction)
        assertEquals(vh * 2f, down.residentBelowPx)
        assertTrue(down.belowPx > down.residentBelowPx)

        // 向上反向立即清除向下偏置。
        predictor.update(offsetPx = 20, frameNs = 32_000_000L, viewportHeightPx = vh)
        val up = predictor.lookahead(vh)
        assertEquals(ScrollDirection.Up, up.direction)
        assertEquals(vh * 2f, up.belowPx)
        assertTrue(up.abovePx > vh)
    }

    @Test
    fun suddenStopAndResetReturnToIdleLookahead() {
        val predictor = BoardScrollPredictor()
        predictor.update(0, 0L, 800)
        predictor.update(50, 16_000_000L, 800)
        assertEquals(ScrollDirection.Down, predictor.direction)

        predictor.update(50, 32_000_000L, 800)
        assertEquals(ScrollDirection.Idle, predictor.direction)
        assertEquals(0f, predictor.velocityPxPerSec)

        predictor.update(100, 48_000_000L, 800)
        assertTrue(predictor.lookahead(800).belowPx > 1600f)
        predictor.reset()
        assertEquals(ScrollDirection.Idle, predictor.direction)
        assertEquals(0f, predictor.velocityPxPerSec)
        val idle = predictor.lookahead(800)
        assertEquals(1600f, idle.belowPx)
        assertEquals(400f, idle.abovePx)
    }
}

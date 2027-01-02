package io.github.dzhz.ui.glass.base

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GlassPreDrawPlanTest {
    @Test
    fun offReturnsNoPatchesAndSingleReturnsBodyOnly() {
        assertTrue(computeBoardPreDrawPatches("off", 1280, 2832, null, 128f).isEmpty())
        assertTrue(computeBoardPreDrawPatches("single", 0, 2832, null, 128f).isEmpty())
        val single = computeBoardPreDrawPatches("single", 1280, 2832, null, 128f)
        assertEquals(1, single.size)
        assertEquals(BoardPreDrawPatchKind.Body, single[0].kind)
        assertEquals(0.22f, single[0].offsetXRatio)
        assertEquals(0.49f, single[0].offsetYRatio)
        assertEquals(0.99737f, single[0].scale)
    }

    @Test
    fun minimal4UsesLiveCardBoundsAndClampsToSource() {
        val card = Rect(56f, 1100f, 632f, 1650f)
        val patches = computeBoardPreDrawPatches("minimal4", 1280, 2832, card, 96f)
        assertEquals(
            listOf(
                BoardPreDrawPatchKind.Body,
                BoardPreDrawPatchKind.RectEdge,
                BoardPreDrawPatchKind.RRectEdge,
                BoardPreDrawPatchKind.RRectFlat,
            ),
            patches.map { it.kind },
        )
        val expectedX = (632f - 64f * 0.875f) / 1280f
        val expectedY = (1650f - 48f * 0.75f) / 2832f
        assertEquals(expectedX, patches[1].offsetXRatio, 1e-5f)
        assertEquals(expectedY, patches[1].offsetYRatio, 1e-5f)
        assertEquals(96f, patches[2].cornerPx)
        assertEquals(96f, patches[3].cornerPx)

        // 无有效卡片或角半径过小时回退默认值，且越界矩形被钳位在源图层内。
        val fallback = computeBoardPreDrawPatches("minimal4", 1280, 2832, null, 10f)
        assertEquals(BOARD_PRE_DRAW_DEFAULT_EDGE_X, fallback[1].offsetXRatio, 1e-5f)
        assertEquals(BOARD_PRE_DRAW_DEFAULT_EDGE_Y, fallback[1].offsetYRatio, 1e-5f)
        assertEquals(BOARD_PRE_DRAW_DEFAULT_CORNER_PX, fallback[2].cornerPx)

        val clamped = computeBoardPreDrawPatches("minimal4", 1280, 2832, Rect(1200f, 2800f, 1400f, 2900f), 128f)
        val maxX = (1280 - 64).toFloat() / 1280f
        val maxY = (2832 - 48).toFloat() / 2832f
        assertTrue(clamped[1].offsetXRatio in 0f..maxX)
        assertTrue(clamped[1].offsetYRatio in 0f..maxY)
    }

    @Test
    fun planRunsOncePerGenerationAndStopsOnInvalidationOrOverrun() {
        val off = BoardPreDrawPlan(1, 3.5f, "off")
        assertNull(off.beginStep(1, 3.5f))
        assertEquals("off", off.stopReason)

        val plan = BoardPreDrawPlan(7, 3.5f, "minimal4", overrunLimitNs = 2_000_000L)
        assertEquals(0, assertNotNull(plan.beginStep(7, 3.5f)))
        // 在途期间不重入。
        assertNull(plan.beginStep(7, 3.5f))
        // 预算暂时被占用时撤销当前步，不终止整个计划。
        plan.cancelStep()
        assertEquals(0, assertNotNull(plan.beginStep(7, 3.5f)))
        plan.finishStep(finished = true, submitNs = 500_000L)
        assertEquals(1, plan.currentIndex())
        assertEquals(1, assertNotNull(plan.beginStep(7, 3.5f)))
        plan.finishStep(finished = true, submitNs = 2_000_001L)
        assertFalse(plan.hasMore())
        assertEquals("overrun", plan.stopReason)
        assertNull(plan.beginStep(7, 3.5f))
    }

    @Test
    fun generationDensityChangeIncompleteFenceAndInputStopPlan() {
        val genPlan = BoardPreDrawPlan(1, 3.5f, "single")
        assertNull(genPlan.beginStep(2, 3.5f))
        assertEquals("generation", genPlan.stopReason)

        val densityPlan = BoardPreDrawPlan(1, 3.5f, "single")
        assertNull(densityPlan.beginStep(1, 3.0f))
        assertEquals("density", densityPlan.stopReason)

        val incompletePlan = BoardPreDrawPlan(1, 3.5f, "minimal4")
        assertEquals(0, incompletePlan.beginStep(1, 3.5f))
        incompletePlan.finishStep(finished = false, submitNs = 100_000L)
        assertFalse(incompletePlan.hasMore())
        assertEquals("incomplete", incompletePlan.stopReason)

        val inputPlan = BoardPreDrawPlan(1, 3.5f, "minimal4")
        inputPlan.interrupt("input")
        assertFalse(inputPlan.hasMore())
        assertEquals("input", inputPlan.stopReason)
        assertNull(inputPlan.beginStep(1, 3.5f))
    }
}

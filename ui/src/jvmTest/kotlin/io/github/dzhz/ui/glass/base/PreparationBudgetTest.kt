package io.github.dzhz.ui.glass.base

import io.github.dzhz.ui.glass.base.PreparationBudget.Part
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PreparationBudgetTest {
    @Test
    fun exclusiveUntilReleasedAndOldOwnerCannotReleaseNewWork() {
        var foreground = true
        val budget = PreparationBudget(available = { foreground })
        val first = assertNotNull(budget.request(Part.Shader))
        assertTrue(first.valid())
        assertNull(budget.request(Part.Tab))
        foreground = false
        assertFalse(first.valid())
        first.release()
        assertNull(budget.request(Part.Shader))
        foreground = true
        val next = assertNotNull(budget.request(Part.Tab))
        first.release()
        assertTrue(next.valid())
        assertFalse(first.valid())
        assertNull(budget.request(Part.Shader))
        next.release()
    }

    @Test
    fun slowTabPausesBothTasksButWorkerWallTimeDoesNot() {
        var now = 0L
        val budget = PreparationBudget({ true }, { now })
        val worker = assertNotNull(budget.request(Part.Shader))
        now += 200_000_000L
        worker.release()
        val tab = assertNotNull(budget.request(Part.Tab))
        now += 4_000_001L
        tab.release()
        assertNull(budget.request(Part.Tab))
        now += 119_999_999L
        assertNull(budget.request(Part.Shader))
        now++
        assertNotNull(budget.request(Part.Shader)).release()
    }

    @Test
    fun textureByteTiersCapAllPartsAndRejectZeroTier() {
        val off = PreparationBudget({ true }, maxTextureBytes = PreparationBudget.TIER_OFF_BYTES)
        assertNull(off.request(Part.Home, 1024L))
        assertNotNull(off.request(Part.Shader, 0L)).release()

        for (tier in listOf(
            PreparationBudget.TIER_8_MIB_BYTES,
            PreparationBudget.TIER_16_MIB_BYTES,
            PreparationBudget.TIER_32_MIB_BYTES,
        )) {
            val budget = PreparationBudget({ true }, maxTextureBytes = tier)
            assertNull(budget.request(Part.Scroll, tier + 1L))
            val exact = assertNotNull(budget.request(Part.Scroll, tier))
            assertEquals(tier, budget.currentAllocatedBytes)
            exact.release()
            assertEquals(0L, budget.currentAllocatedBytes)
        }
        assertNull(PreparationBudget({ true }).request(Part.Return, -1L))
    }

    @Test
    fun gpuInFlightAndInputPreemptionProtectActiveFrames() {
        var now = 0L
        val budget = PreparationBudget({ true }, { now }, maxGpuInFlight = 1, initialRefreshRate = 120f)
        assertEquals(8_333_333L, budget.frameBudgetNs)

        val home = assertNotNull(budget.request(Part.Home, 12_288L))
        assertTrue(home.beginGpu())
        assertEquals(1, budget.currentGpuInFlight)
        assertFalse(home.beginGpu())

        // 新输入立即抢占非 Press 投机任务并进入让路期。
        budget.onUserInput()
        assertFalse(home.valid())
        home.release()
        assertEquals(0, budget.currentGpuInFlight)
        assertEquals(0L, budget.currentAllocatedBytes)
        assertTrue(budget.isPaused)
        assertNull(budget.request(Part.Scroll, 1024L))

        now += 16_666_666L
        assertFalse(budget.isPaused)
        assertNotNull(budget.request(Part.Return, 4096L)).release()
    }

    @Test
    fun refreshRateUpdateAndOverrunCircuitBreakerPreserveValidState() {
        var now = 0L
        val budget = PreparationBudget({ true }, { now }, initialRefreshRate = 60f)
        budget.updateRefreshRate(120f)
        assertEquals(120f, budget.refreshRateHz)
        assertEquals(8_333_333L, budget.frameBudgetNs)
        budget.updateRefreshRate(Float.NaN)
        assertEquals(60f, budget.refreshRateHz)

        budget.updateRefreshRate(120f)
        budget.recordFrameDuration(15_000_000L, 120f)
        assertTrue(budget.isPaused)
        now += 60_000_000L
        assertFalse(budget.isPaused)

        // 连续两次超预算触发更长熔断。
        budget.recordFrameDuration(15_000_000L, 120f)
        budget.recordFrameDuration(15_000_000L, 120f)
        now += 120_000_000L
        assertTrue(budget.isPaused)
        now += 130_000_000L
        assertFalse(budget.isPaused)
        // 全部六类 Part 均可正常申请与归还。
        for (part in Part.entries) {
            assertNotNull(budget.request(part)).release()
        }
    }
}

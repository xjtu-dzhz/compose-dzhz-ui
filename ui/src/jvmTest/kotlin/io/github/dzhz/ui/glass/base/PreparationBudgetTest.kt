package io.github.dzhz.ui.glass.base

import io.github.dzhz.ui.glass.base.PreparationBudget.Part
import kotlin.test.Test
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
        val budget = PreparationBudget({ true }) { now }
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
}

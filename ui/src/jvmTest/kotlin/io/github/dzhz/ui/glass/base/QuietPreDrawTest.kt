package io.github.dzhz.ui.glass.base

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuietPreDrawTest {
    @Test
    fun noWorkDuringActivityOrInvalidTime() {
        val gate = QuietPreDraw()
        assertFalse(gate.claim(false, 1, 100_000_000, 120f))
        gate.onDraw(5, 1_000_000)
        assertFalse(gate.eligible(false, 5, 1, 60f))
        assertFalse(gate.eligible(false, 5, 49_000_000, Float.NaN))
        assertFalse(gate.eligible(false, 5, 49_000_000, 30f))
        assertTrue(gate.eligible(false, 5, 49_000_000, 60f))
        assertFalse(gate.claim(false, 6, 50_000_000, 120f))
        assertFalse(gate.claim(false, 6, 97_999_999, 120f))
        assertTrue(gate.claim(false, 6, 98_000_000, 120f))
    }

    @Test
    fun oneOutstandingAndAtMostOneJobPerPhase() {
        val gate = QuietPreDraw()
        gate.onDraw(1, 1)
        assertTrue(gate.claim(false, 1, 100_000_000, 60f))
        assertFalse(gate.claim(true, 1, 200_000_000, 60f))
        gate.finish(completed = true, overrun = false)
        assertFalse(gate.claim(false, 1, 200_000_000, 60f))
        assertTrue(gate.claim(true, 1, 200_000_000, 60f))
        gate.finish(completed = true, overrun = false)
        assertFalse(gate.claim(true, 1, 300_000_000, 60f))
    }

    @Test
    fun overrunOrUnknownCompletionStopsTheTrial() {
        for (completed in listOf(false, true)) {
            val gate = QuietPreDraw()
            gate.onDraw(1, 1)
            assertTrue(gate.claim(false, 1, 50_000_000, 120f))
            gate.finish(completed, overrun = completed)
            assertFalse(gate.claim(true, 1, 150_000_000, 120f))
        }
    }
}

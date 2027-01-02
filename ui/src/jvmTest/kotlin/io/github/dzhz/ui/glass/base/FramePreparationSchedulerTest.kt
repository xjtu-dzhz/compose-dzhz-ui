package io.github.dzhz.ui.glass.base

import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FramePreparationSchedulerTest {
    private class FakeClock(var ns: Long = 0L) {
        val read: () -> Long = { ns }
        fun advanceMs(ms: Double) {
            ns += (ms * 1_000_000.0).toLong()
        }
    }

    @Test
    fun offModeSkipsEnqueueAndExecution() {
        val clock = FakeClock()
        val budget = PreparationBudget(available = { true }, clock = clock.read)
        val scheduler = FramePreparationScheduler(budget, FramePreparationScheduler.Mode.Off, clock.read)
        var ran = false
        scheduler.enqueue(FramePreparationScheduler.Task("t1", PreparationBudget.Part.Shader, 1.0f) { ran = true; true })
        assertEquals(0, scheduler.pendingCount)
        assertEquals(0, scheduler.runFrameSlice())
        assertEquals(false, ran)
    }

    @Test
    fun sequentialModeRunsFifoAndDefersBeyondFrameSlice() {
        val clock = FakeClock()
        val budget = PreparationBudget(available = { true }, clock = clock.read, initialRefreshRate = 60f)
        // 60 Hz frameBudget=16.67ms -> maxSlice=4.5ms
        val scheduler = FramePreparationScheduler(budget, FramePreparationScheduler.Mode.Sequential, clock.read)
        val order = mutableListOf<String>()
        scheduler.enqueue(FramePreparationScheduler.Task("a", PreparationBudget.Part.Shader, 2.0f) { order += "a"; clock.advanceMs(2.6); true })
        scheduler.enqueue(FramePreparationScheduler.Task("b", PreparationBudget.Part.Return, 1.0f) { order += "b"; clock.advanceMs(2.2); true })
        scheduler.enqueue(FramePreparationScheduler.Task("c", PreparationBudget.Part.Home, 3.0f) { order += "c"; clock.advanceMs(1.0); true })

        val firstDone = scheduler.runFrameSlice()
        assertEquals(2, firstDone)
        assertEquals(listOf("a", "b"), order)
        assertEquals(1, scheduler.deferredCount)
        assertEquals(1, scheduler.pendingCount)

        val secondDone = scheduler.runFrameSlice()
        assertEquals(1, secondDone)
        assertEquals(listOf("a", "b", "c"), order)
        assertEquals(3, scheduler.completedCount)
    }

    @Test
    fun heavyFirstOrdersByCostDescendingThenFifo() {
        val clock = FakeClock()
        val budget = PreparationBudget(available = { true }, clock = clock.read, initialRefreshRate = 60f)
        val scheduler = FramePreparationScheduler(budget, FramePreparationScheduler.Mode.HeavyFirst, clock.read)
        val order = mutableListOf<String>()
        scheduler.enqueue(FramePreparationScheduler.Task("light", PreparationBudget.Part.Home, 1.0f) { order += "light"; clock.advanceMs(0.5); true })
        scheduler.enqueue(FramePreparationScheduler.Task("heavy1", PreparationBudget.Part.Shader, 5.0f) { order += "heavy1"; clock.advanceMs(0.5); true })
        scheduler.enqueue(FramePreparationScheduler.Task("heavy2", PreparationBudget.Part.Return, 5.0f) { order += "heavy2"; clock.advanceMs(0.5); true })
        scheduler.enqueue(FramePreparationScheduler.Task("mid", PreparationBudget.Part.Scroll, 3.0f) { order += "mid"; clock.advanceMs(0.5); true })

        assertEquals(4, scheduler.runFrameSlice())
        assertEquals(listOf("heavy1", "heavy2", "mid", "light"), order)
    }

    @Test
    fun userInputPreemptsAndRecordsPreemption() {
        val clock = FakeClock()
        val budget = PreparationBudget(available = { true }, clock = clock.read, initialRefreshRate = 60f)
        val scheduler = FramePreparationScheduler(budget, FramePreparationScheduler.Mode.Sequential, clock.read)
        var ran = false
        scheduler.enqueue(FramePreparationScheduler.Task("t1", PreparationBudget.Part.Shader, 1.0f) { ran = true; true })

        budget.onUserInput()
        assertEquals(0, scheduler.runFrameSlice())
        assertEquals(false, ran)
        assertEquals(1, scheduler.preemptedCount)

        clock.advanceMs(40.0)
        assertEquals(1, scheduler.runFrameSlice())
        assertEquals(true, ran)
    }

    @Test
    fun longFrameDurationPausesSpeculativeWork() {
        val clock = FakeClock()
        val budget = PreparationBudget(available = { true }, clock = clock.read, initialRefreshRate = 120f)
        val scheduler = FramePreparationScheduler(budget, FramePreparationScheduler.Mode.Sequential, clock.read)
        var ran = false
        scheduler.enqueue(FramePreparationScheduler.Task("t1", PreparationBudget.Part.Shader, 1.0f) { ran = true; true })

        budget.recordFrameDuration(20_000_000L, hz = 120f)
        assertEquals(0, scheduler.runFrameSlice())
        assertEquals(false, ran)
        assertTrue(budget.isPaused)
        assertEquals(1, scheduler.preemptedCount)

        clock.advanceMs(100.0)
        assertEquals(1, scheduler.runFrameSlice())
        assertEquals(true, ran)
    }

    @Test
    fun textureByteLimitBlocksWhenBudgetIsZeroAndAllowsUnder8MiB() {
        val clock = FakeClock()
        val zeroBudget = PreparationBudget(
            available = { true },
            clock = clock.read,
            maxTextureBytes = PreparationBudget.TIER_OFF_BYTES,
        )
        val zeroSched = FramePreparationScheduler(zeroBudget, FramePreparationScheduler.Mode.Sequential, clock.read)
        var ranZero = false
        zeroSched.enqueue(
            FramePreparationScheduler.Task(
                id = "tex",
                part = PreparationBudget.Part.Home,
                estimatedCostMs = 1.0f,
                estimatedBytes = 4L * 1024 * 1024,
            ) { ranZero = true; true },
        )
        assertEquals(0, zeroSched.runFrameSlice())
        assertEquals(false, ranZero)
        assertEquals(1, zeroSched.preemptedCount)

        val roomBudget = PreparationBudget(
            available = { true },
            clock = clock.read,
            maxTextureBytes = PreparationBudget.TIER_8_MIB_BYTES,
        )
        val roomSched = FramePreparationScheduler(roomBudget, FramePreparationScheduler.Mode.Sequential, clock.read)
        var ranRoom = false
        roomSched.enqueue(
            FramePreparationScheduler.Task(
                id = "tex",
                part = PreparationBudget.Part.Home,
                estimatedCostMs = 1.0f,
                estimatedBytes = 4L * 1024 * 1024,
            ) { ranRoom = true; true },
        )
        assertEquals(1, roomSched.runFrameSlice())
        assertEquals(true, ranRoom)
        assertEquals(0L, roomBudget.currentAllocatedBytes)
    }

    @Test
    fun awaitWorkSuspendsWhenIdleAndResumesOnEnqueue() = runTest {
        val clock = FakeClock()
        val budget = PreparationBudget(available = { true }, clock = clock.read)
        val scheduler = FramePreparationScheduler(budget, FramePreparationScheduler.Mode.Sequential, clock.read)

        val waiter = async { scheduler.awaitWork() }
        testScheduler.advanceUntilIdle()
        assertFalse(waiter.isCompleted, "Expected awaitWork to stay suspended while queue is empty")

        scheduler.enqueue(FramePreparationScheduler.Task("wake", PreparationBudget.Part.Return, 1.0f) { true })
        testScheduler.advanceUntilIdle()
        assertTrue(waiter.isCompleted, "Expected awaitWork to wake up after enqueue")
        assertEquals(1, scheduler.runFrameSlice())
        assertEquals(1, scheduler.completedCount)
    }
}

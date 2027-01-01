package io.github.dzhz.ui.page

import androidx.compose.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TabPreparationTest {
    @Test fun inputDuringGapStopsNextSliceWithoutSamplingRecomposer() = runTest {
        val preparation = TabPreparation()
        val pressing = mutableStateOf(false)
        val remove = preparation.observe { pressing.value }
        val ready = async { awaitTabSlice(flow<Boolean> { error("input already owns this slice") }, preparation::idle) }
        delay(4)
        pressing.value = true
        assertFalse(ready.await())
        assertEquals(8L, currentTime)
        remove()
        assertTrue(preparation.idle())
    }

    @Test fun transitionDuringBusyCheckTakesPriority() = runTest {
        val motion = TabPageMotion(2, 0)
        val busy = flow {
            delay(1)
            motion.drag(0, 1, -0.15f)
            emit(false)
        }
        assertFalse(awaitTabSlice(busy) { !motion.moving })
        assertTrue(motion.moving)
        motion.snapTo(0)
        assertTrue(awaitTabSlice(flowOf(false)) { !motion.moving })
    }

    @Test fun aBusySampleCostsOneGapAndDoesNotStartWork() = runTest {
        var calls = 0
        assertTrue(awaitTabSlice(flow { emit(++calls == 1) }) { true })
        assertEquals(2, calls)
        assertEquals(16L, currentTime)
        assertFalse(awaitTabSlice(flowOf(true)) { true })
        assertEquals(32L, currentTime)
    }

    @Test fun sourcesAreScopedToTheirHostAndUnregisterIndividually() {
        val first = TabPreparation()
        val second = TabPreparation()
        val removeA = first.observe { true }
        val removeB = first.observe { true }
        assertFalse(first.idle())
        assertTrue(second.idle())
        removeA()
        assertFalse(first.idle())
        removeB()
        assertTrue(first.idle())
    }
}

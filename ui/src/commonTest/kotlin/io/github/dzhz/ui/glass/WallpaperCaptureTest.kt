package io.github.dzhz.ui.glass

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class WallpaperCaptureTest {
    private class Source {
        val dirty = Channel<Unit>(Channel.CONFLATED)
        val moving = mutableStateOf(false)
        val captures = mutableListOf<Pair<Long, Int>>()
        var image = 0
        var published: Int? = null

        fun markDirty() { dirty.trySend(Unit) }

        fun transition(active: Boolean) {
            moving.value = active
            Snapshot.sendApplyNotifications()
        }
    }

    private fun TestScope.collect(source: Source) = backgroundScope.launch {
        runWallpaperCaptures(source.dirty, PageSignal { source.moving.value }, { source.published != null }) {
            source.captures += testScheduler.currentTime to source.image
            val changed = source.published != source.image
            source.published = source.image
            changed
        }
    }

    private fun TestScope.advance(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun existingImageWaitsForTheLastTransitionToStopOnEitherSideOfTheDeadline() = runTest {
        val early = Source()
        val late = Source()
        for (source in listOf(early, late)) {
            source.published = 0
            source.transition(true)
            collect(source)
            source.markDirty()
        }
        advance(110)
        early.transition(false)
        advance(20)
        late.transition(false)
        advance(120)
        assertEquals(listOf(230L to 0), early.captures)
        assertEquals(listOf(250L to 0), late.captures)
    }

    @Test
    fun briefTransitionsRestartTheQuietPeriodForBothCaptures() = runTest {
        val source = Source()
        source.published = 0
        collect(source)
        source.markDirty()
        advance(40)
        source.transition(true)
        advance(10)
        source.transition(false)
        advance(50)
        source.transition(true)
        advance(10)
        source.transition(false)
        advance(120)
        assertEquals(listOf(230L to 0), source.captures)

        // 补抓原定于 680 ms。最后 120 ms 内又有两次短转场。
        advance(350)
        source.transition(true)
        advance(10)
        source.transition(false)
        advance(70)
        source.transition(true)
        advance(10)
        source.transition(false)
        advance(120)
        assertEquals(listOf(230L to 0, 790L to 0), source.captures)
    }

    @Test
    fun firstCaptureIsImmediateAfterSettleAndFadeStillGetsFinalCapture() = runTest {
        val source = Source()
        collect(source)
        source.transition(true)
        source.markDirty()
        advance(120)
        assertEquals(listOf(120L to 0), source.captures)
        source.image = 1 // 子图层淡入结束，外层没有重录通知
        advance(600)
        assertEquals(0, source.published)
        source.transition(false)
        advance(120)
        assertEquals(listOf(120L to 0, 840L to 1), source.captures)
    }

    @Test
    fun newTransitionDuringLandingKeepsFollowUpPendingOnlyInThatWindow() = runTest {
        val main = Source()
        val other = Source()
        for (source in listOf(main, other)) {
            collect(source)
            source.markDirty()
        }
        advance(400)
        main.transition(true)
        advance(200)
        assertEquals(listOf(120L to 0, 570L to 0), other.captures)
        main.transition(false)
        advance(60)
        main.transition(true)
        advance(240)
        assertEquals(listOf(120L to 0), main.captures)
        main.transition(false)
        advance(120)
        assertEquals(listOf(120L to 0, 1020L to 0), main.captures)
    }

    @Test
    fun redrawsDuringDeferredFollowUpUseOneFreshCycle() = runTest {
        val source = Source()
        collect(source)
        source.markDirty()
        advance(300)
        source.transition(true)
        advance(300)
        repeat(20) {
            source.image++
            source.markDirty()
        }
        advance(100)
        source.transition(false)
        advance(300)
        assertEquals(listOf(0, 20), source.captures.map { it.second })
        source.image = 21
        advance(500)
        assertEquals(listOf(0, 20, 21), source.captures.map { it.second })
    }

    @Test
    fun resizedSourceStartsFreshAndDisposedSourceDoesNotPublish() = runTest {
        val source = Source()
        val original = collect(source)
        source.markDirty()
        source.transition(true)
        advance(600)
        original.cancel()
        source.published = null
        source.image = 1
        val resized = collect(source)
        source.markDirty()
        advance(120)
        assertEquals(listOf(120L to 0, 720L to 1), source.captures)
        advance(600)
        resized.cancel()
        source.transition(false)
        advance(3_000)
        assertEquals(2, source.captures.size)
    }

    @Test
    fun unchangedBackgroundKeepsItsBackoffAndStillMergesRedraws() = runTest {
        val source = Source()
        source.published = 0
        collect(source)
        source.markDirty()
        advance(600)
        repeat(5) { source.markDirty() }
        advance(239)
        assertEquals(listOf(120L to 0, 570L to 0), source.captures)
        advance(1)
        assertEquals(840L to 0, source.captures.last())
    }

    @Test
    fun pendingRedrawDoesNotPayForTwoDeferrals() = runTest {
        val source = Source()
        collect(source)
        source.markDirty()
        advance(300)
        source.transition(true)
        source.image = 1
        source.markDirty()
        advance(1_900)
        assertEquals(listOf(120L to 0, 2_190L to 1), source.captures)
    }

    @Test
    fun longHeldGestureCannotStarveAnUpdate() = runTest {
        val source = Source()
        source.published = 0
        source.image = 1
        source.transition(true)
        collect(source)
        source.markDirty()
        advance(1_500)
        assertEquals(0, source.published)
        advance(120)
        assertEquals(listOf(1_620L to 1), source.captures)
    }
}

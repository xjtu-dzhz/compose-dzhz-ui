package io.github.dzhz.ui.motion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class TransitionFramesTest {
    @Test
    fun cancellationBeforeFirstFrameReleasesTheInitialVoteOnce() {
        val rates = mutableListOf<Int>()
        val vote = TransitionFrames { _, rate -> rates += rate }
        vote.start()
        vote.start()
        vote.clear()
        vote.clear()
        assertEquals(listOf(120, 0), rates)
    }

    @Test
    fun firstFrameRefreshesAnEarlyVoteOnTheSameToken() {
        val rates = mutableListOf<Int>()
        val owners = mutableListOf<Any>()
        val vote = TransitionFrames { owner, rate -> owners += owner; rates += rate }
        vote.start()
        vote.frame(120_000_000L, true)
        vote.frame(128_000_000L, true)
        vote.frame(160_000_000L, true)
        vote.frame(168_000_000L, false)
        vote.clear()
        assertEquals(listOf(120, 120, 120, 0), rates)
        owners.forEach { assertSame(vote, it) }
    }

    @Test
    fun reverseKeepsVoteAndRestReleasesItOnce() {
        val rates = mutableListOf<Int>()
        val owners = mutableListOf<Any>()
        val vote = TransitionFrames { owner, rate -> owners += owner; rates += rate }
        vote.frame(0, false)
        for (t in listOf(0L, 8L, 16L, 16L, 32L, 41L, 95L)) vote.frame(t * 1_000_000L, true)
        vote.frame(96_000_000L, false)
        vote.frame(97_000_000L, false)
        vote.frame(98_000_000L, true)
        vote.clear()
        vote.clear()
        assertEquals(listOf(120, 120, 120, 0, 120, 0), rates)
        owners.forEach { assertSame(vote, it) }
    }
}

package io.github.dzhz.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

class BoardRestMotionTest {
    @Test fun stationaryGroupNeedsNoFrameButMovingAndReturningStillAnimate() = runTest {
        var frames = 0
        val clock = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R = onFrame(++frames * 16_000_000L)
        }
        val lift = Animatable(0f)
        withContext(clock) {
            lift.animateIfNeeded(0f, BoardEditMotion)
            assertEquals(0, frames)
            lift.animateIfNeeded(1f, BoardGrabMotion)
            val up = frames
            assertTrue(up > 0 && lift.settledAt(1f))
            lift.animateIfNeeded(1f, BoardGrabMotion)
            assertEquals(up, frames)
            lift.animateIfNeeded(0f, BoardEditMotion)
            assertTrue(frames > up && lift.settledAt(0f))
        }
    }

    @Test fun releasingBehindThePageDoesNotRestartThePressOnReturn() {
        val source = MutableInteractionSource()
        val visible = mutableStateOf(true)
        val signal = PageSignal { visible.value }
        val depth = Animatable(0f)
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalPageVisible provides signal) {
                TilePressDepth(source, editing = false, depth = depth)
            }
        }) {
            val hold = PressInteraction.Press(Offset.Zero)
            source.tryEmit(hold)
            advance(64)
            assertTrue(depth.value > 0f)
            visible.value = false
            advance(300)
            assertTrue(depth.settledAt(0f))
            source.tryEmit(PressInteraction.Release(hold))
            advance(32)
            visible.value = true
            repeat(8) {
                frame()
                assertTrue(depth.settledAt(0f))
            }
            val next = PressInteraction.Press(Offset.Zero)
            source.tryEmit(next)
            advance(80)
            assertTrue(depth.value > 0f)
            source.tryEmit(PressInteraction.Release(next))
            advance(1200)
            assertTrue(depth.settledAt(0f))
        }
    }

    @Test fun idleTileDoesNotWatchVisibilityAndFirstPressStillResetsOnCoverAndCancel() {
        val source = MutableInteractionSource()
        val visible = mutableStateOf(true)
        var reads = 0
        val signal = PageSignal { reads++; visible.value }
        val depth = Animatable(0f)
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalPageVisible provides signal) {
                TilePressDepth(source, editing = false, depth = depth)
            }
        }) {
            assertEquals(0, reads)
            val press = PressInteraction.Press(Offset.Zero)
            source.tryEmit(press)
            advance(96)
            assertTrue(depth.value > 0f)
            visible.value = false
            advance(48)
            assertEquals(0f, depth.value)
            visible.value = true
            advance(96)
            assertTrue(depth.value > 0f)
            source.tryEmit(PressInteraction.Cancel(press))
            advance(1200)
            assertTrue(depth.settledAt(0f))
        }
    }
}

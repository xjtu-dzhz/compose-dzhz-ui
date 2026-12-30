package io.github.dzhz.ui.motion

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.MotionDurationScale
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class AmbientFrameRateTest {
    @Test fun zeroDurationScaleStopsVotesAndReducesEffectsUntilReenabled() {
        val clock = StandardTestDispatcher()
        val scale = mutableStateOf(0f)
        val duration = object : MotionDurationScale { override val scaleFactor get() = scale.value }
        val owner = object : LifecycleOwner { override val lifecycle = LifecycleRegistry.createUnsafe(this) }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        var rate = 0
        var reduced = false
        val scene = ImageComposeScene(1, 1, coroutineContext = clock + duration) {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalAnimationFrameRate provides { _, fps -> rate = fps },
            ) {
                DzhzTheme(dark = false) {
                    reduced = LocalReducedEffects.current
                    rememberAmbientSeconds()
                }
            }
        }
        fun checkScale(factor: Float, expected: Int) {
            scale.value = factor
            repeat(6) {
                Snapshot.sendApplyNotifications()
                clock.scheduler.advanceTimeBy(16)
                scene.render(clock.scheduler.currentTime * 1_000_000L).close()
                clock.scheduler.runCurrent()
            }
            assertEquals(factor == 0f, reduced)
            assertEquals(expected, rate)
        }
        try {
            checkScale(0f, 0)
            checkScale(1f, 30)
            checkScale(0f, 0)
            checkScale(1f, 30)
        } finally {
            scene.close()
            clock.scheduler.runCurrent()
            SystemMotion.attach(null)
        }
        assertEquals(0, rate)
    }

    @Test fun eachRunningLoopOwnsOneVoteAndClearsItOnStop() {
        val clock = StandardTestDispatcher()
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        val calm = mutableStateOf(false)
        val votes = mutableMapOf<Any, Int>()
        val report: (Any, Int) -> Unit = { token, fps ->
            if (fps == 0) votes.remove(token) else votes[token] = fps
        }
        val scene = ImageComposeScene(1, 1, coroutineContext = clock) {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalReducedEffects provides calm.value,
                LocalAnimationFrameRate provides report,
            ) {
                rememberAmbientSeconds()
                rememberAmbientSeconds(decorative = false)
            }
        }
        fun advance() {
            repeat(6) {
                Snapshot.sendApplyNotifications()
                clock.scheduler.advanceTimeBy(16)
                scene.render(clock.scheduler.currentTime * 1_000_000L).close()
                clock.scheduler.runCurrent()
            }
        }
        try {
            advance()
            assertEquals(listOf(30, 30), votes.values.toList())
            val both = votes.keys.toSet()
            calm.value = true
            advance()
            assertEquals(1, votes.size)
            assertTrue(votes.keys.single() in both)
            owner.lifecycle.currentState = Lifecycle.State.CREATED
            advance()
            assertTrue(votes.isEmpty())
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            advance()
            assertEquals(listOf(30), votes.values.toList())
        } finally {
            scene.close()
            clock.scheduler.runCurrent()
        }
        assertTrue(votes.isEmpty())
    }
}

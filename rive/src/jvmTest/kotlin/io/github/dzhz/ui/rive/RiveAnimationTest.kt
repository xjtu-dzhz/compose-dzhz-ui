package io.github.dzhz.ui.rive

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.page.LocalPageSettling
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class RiveAnimationTest {
    private val binding = RiveBinding("Progress", mapOf("value" to RiveProperty.NUMBER, "reset" to RiveProperty.TRIGGER))
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }
    private val clock = StandardTestDispatcher()
    private fun scene(content: @Composable () -> Unit): ImageComposeScene {
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        return ImageComposeScene(128, 64, coroutineContext = clock) {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, content = content)
        }
    }

    private fun ImageComposeScene.advance() {
        repeat(6) {
            Snapshot.sendApplyNotifications()
            clock.scheduler.advanceTimeBy(16)
            render(clock.scheduler.currentTime * 1_000_000L).close()
            clock.scheduler.runCurrent()
        }
    }

    private inner class Player(private val moving: Boolean = false) : PixelPlayer {
        override val schema = binding.required
        val messages = mutableListOf<String>()
        val steps = mutableListOf<Float>()
        var frames = 0
        var closed = 0
        override fun number(name: String, value: Float) { messages += "$name=$value" }
        override fun fire(name: String) { messages += name }
        override fun advance(seconds: Float): Boolean {
            steps += seconds
            return moving
        }
        override fun draw(size: IntSize): ImageBitmap {
            frames++
            return ImageBitmap(size.width, size.height)
        }
        override fun close() { closed++ }
    }

    @Test
    fun movingPixelsFollowDisplayChangesAndSkipSuspendedTime() {
        val player = Player(moving = true)
        val source = pixelRiveSource { player }
        val playing = mutableStateOf(true)
        val scene = scene { RiveAnimation(source, binding, Modifier.size(32.dp), playing.value) }
        try {
            scene.advance()
            var time = clock.scheduler.currentTime * 1_000_000L
            fun tick(nanos: Long) {
                time += nanos
                Snapshot.sendApplyNotifications()
                clock.scheduler.advanceTimeBy(time / 1_000_000 - clock.scheduler.currentTime)
                scene.render(time).close()
                clock.scheduler.runCurrent()
            }
            for (hz in listOf(60, 90, 120, 144, 60)) {
                val frames = player.frames
                val period = 1_000_000_000L / hz
                repeat(12) { tick(period) }
                assertEquals(frames + 12, player.frames, "Display rate: $hz Hz")
                player.steps.takeLast(12).forEach { assertEquals(1f / hz, it, 0.000001f) }
            }
            // 浏览器在后台可能直接停止帧时钟，没有来得及送出可见性变化。
            tick(3_000_000_000L)
            assertEquals(0f, player.steps.last())
            tick(8_000_000L)
            assertEquals(0.008f, player.steps.last(), 0.000001f)

            playing.value = false
            repeat(3) { tick(8_000_000L) }
            val paused = player.frames
            tick(2_000_000_000L)
            assertEquals(paused, player.frames)
            playing.value = true
            repeat(4) { tick(8_000_000L) }
            assertTrue(player.frames > paused)
            assertEquals(0f, player.steps[paused])
        } finally {
            scene.close()
        }
    }

    @Test
    fun coveredFrontLayerSleepsWithoutReopeningOrReplayingTriggers() {
        var opens = 0
        val player = Player(moving = true)
        val covered = mutableStateOf(true)
        val source = object : RiveSource by pixelRiveSource({ opens++; player }), RiveVisibility {
            @Composable
            override fun isExposed() = !covered.value
        }
        val sessions = mutableListOf<RiveSession>()
        val scene = scene {
            RiveAnimation(source, binding, Modifier.size(48.dp), onReady = { sessions += it })
        }
        try {
            scene.advance()
            assertEquals(0, opens)
            covered.value = false
            scene.advance()
            val inputs = sessions.single()
            assertTrue(inputs.isPlaying)
            covered.value = true
            scene.advance()
            assertFalse(inputs.isPlaying)
            val paused = player.frames
            inputs.number("value", 1f)
            inputs.fire("reset")
            inputs.number("value", 2f)
            scene.advance()
            assertEquals(paused, player.frames)
            assertTrue(player.messages.isEmpty())
            covered.value = false
            scene.advance()
            assertTrue(inputs.isPlaying)
            assertEquals(listOf("value=2.0"), player.messages)
            assertEquals(1, opens)
            assertEquals(1, sessions.size)
        } finally {
            scene.close()
            clock.scheduler.runCurrent()
        }
        assertEquals(1, player.closed)
    }

    @Test
    fun twoPlayersSleepUntilWrittenAndRespectVisibilityAndMotion() {
        val players = mutableListOf<Player>()
        val source = pixelRiveSource { Player().also(players::add) }
        val sessions = mutableListOf<RiveSession>()
        val visible = mutableStateOf(true)
        val settling = mutableStateOf(false)
        val playing = mutableStateOf(true)
        val reduced = mutableStateOf(false)
        var stills = 0
        val scene = scene {
            CompositionLocalProvider(
                LocalPageVisible provides PageSignal { visible.value },
                LocalPageSettling provides PageSignal { settling.value },
                LocalReducedEffects provides reduced.value,
            ) {
                Row {
                    repeat(2) {
                        RiveAnimation(source, binding, Modifier.size(64.dp), playing.value, onReady = { sessions += it }) {
                            DisposableEffect(Unit) {
                                stills++
                                onDispose { stills-- }
                            }
                        }
                    }
                }
            }
        }
        try {
            scene.advance()
            assertEquals(2, sessions.size)
            assertEquals(0, stills)
            sessions[0].number("value", 1f)
            sessions[0].number("value", 2f)
            sessions[1].fire("reset")
            sessions[1].fire("reset")
            scene.advance()
            assertEquals(listOf("value=2.0"), players[0].messages)
            assertEquals(listOf("reset", "reset"), players[1].messages)
            assertEquals(listOf(2, 2), players.map { it.frames })
            visible.value = false
            scene.advance()
            assertTrue(sessions.none { it.isPlaying })
            visible.value = true
            settling.value = true
            scene.advance()
            assertTrue(sessions.none { it.isPlaying })
            settling.value = false
            owner.lifecycle.currentState = Lifecycle.State.CREATED
            scene.advance()
            assertTrue(sessions.none { it.isPlaying })
            playing.value = false
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            scene.advance()
            assertTrue(sessions.none { it.isPlaying })
            playing.value = true
            scene.advance()
            assertTrue(sessions.all { it.isPlaying })
            assertEquals(2, players.size)
            reduced.value = true
            scene.advance()
            assertEquals(2, stills)
            assertEquals(listOf(1, 1), players.map { it.closed })
            assertTrue(sessions.none { it.isPlaying })
        } finally {
            scene.close()
        }
    }

    @Test
    fun emptyBoundsDelayMountingAndResizingPreservesTheSession() {
        val width = mutableStateOf(0.dp)
        val height = mutableStateOf(32.dp)
        val sessions = mutableListOf<RiveSession>()
        fun trackMounts() = RiveSource { _, _, _, ready, _ ->
            DisposableEffect(Unit) {
                ready(binding.required, Player())
                onDispose { }
            }
        }
        val source = mutableStateOf(trackMounts())
        val scene = scene {
            RiveAnimation(source.value, binding, Modifier.size(width.value, height.value), onReady = { sessions += it })
        }
        try {
            scene.advance()
            assertTrue(sessions.isEmpty())
            width.value = 32.dp
            height.value = 0.dp
            scene.advance()
            assertTrue(sessions.isEmpty())
            height.value = 32.dp
            scene.advance()
            val first = sessions.single()
            assertTrue(first.isPlaying)
            height.value = 0.dp
            scene.advance()
            assertFalse(first.isPlaying)
            height.value = 48.dp
            scene.advance()
            assertTrue(first.isPlaying)
            assertEquals(1, sessions.size)
            // 更换素材时恰好收起，不能用上一个画面的可见性提前挂载新素材。
            height.value = 0.dp
            source.value = trackMounts()
            scene.advance()
            assertEquals(1, sessions.size)
            height.value = 32.dp
            scene.advance()
            assertEquals(2, sessions.size)
            assertFalse(first.isPlaying)
            // 尺寸不变时换图仍应挂载新素材。
            source.value = trackMounts()
            scene.advance()
            assertEquals(3, sessions.size)
            assertTrue(sessions.last().isPlaying)
        } finally {
            scene.close()
        }
    }

    @Test
    fun switchingPixelBindingWaitsForTheNewPlayersOwnFirstFrame() {
        val current = mutableStateOf(binding)
        val players = mutableListOf<Player>()
        val source = pixelRiveSource { Player().also(players::add) }
        var ready = 0
        val scene = scene {
            source.Render(current.value, true, Modifier.size(32.dp), { _, _ -> ready++ }, { error("failed") })
        }
        try {
            scene.advance()
            assertEquals(1, ready)
            current.value = binding.copy(viewModelName = "Other")
            scene.advance()
            assertEquals(listOf(1, 0), players.map { it.closed })
            assertEquals(2, ready)
        } finally {
            scene.close()
            clock.scheduler.runCurrent()
        }
        assertEquals(listOf(1, 1), players.map { it.closed })
    }

    @Test
    fun pixelSourceWaitsForPlayableBoundsBeforeOpening() {
        val width = mutableStateOf(0.dp)
        val playing = mutableStateOf(true)
        var opens = 0
        val source = pixelRiveSource { opens++; Player() }
        val scene = scene {
            source.Render(binding, playing.value, Modifier.size(width.value, 32.dp), { _, _ -> }, { error("failed") })
        }
        try {
            scene.advance()
            assertEquals(0, opens)
            playing.value = false
            width.value = 32.dp
            scene.advance()
            assertEquals(0, opens)
            playing.value = true
            scene.advance()
            assertEquals(1, opens)
        } finally {
            scene.close()
        }
    }

    @Test
    fun scrollingOutOfTheWindowPausesInsteadOfReopening() {
        val player = Player()
        var opens = 0
        val source = pixelRiveSource { opens++; player }
        var session: RiveSession? = null
        val outside = mutableStateOf(true)
        val scene = scene {
            RiveAnimation(
                source, binding, Modifier.offset(y = if (outside.value) 100.dp else 0.dp).size(32.dp),
                onReady = { session = it },
            )
        }
        try {
            scene.advance()
            assertEquals(0, opens)
            outside.value = false
            scene.advance()
            val inputs = checkNotNull(session)
            assertTrue(inputs.isPlaying)
            outside.value = true
            scene.advance()
            assertFalse(inputs.isPlaying)
            inputs.number("value", 6f)
            scene.advance()
            assertTrue(player.messages.isEmpty())
            outside.value = false
            scene.advance()
            assertTrue(inputs.isPlaying)
            assertEquals(listOf("value=6.0"), player.messages)
            assertEquals(1, opens)
        } finally {
            scene.close()
        }
    }

    @Test
    fun lostRendererClosesReadySessionsAndAllowsRemount() {
        val sessions = mutableListOf<RiveSession>()
        val failures = mutableListOf<() -> Unit>()
        val generation = mutableStateOf(0)
        var stills = 0
        var closed = 0
        val source = RiveSource { _, _, _, ready, fail ->
            DisposableEffect(Unit) {
                failures += fail
                ready(binding.required, Player())
                onDispose { closed++ }
            }
        }
        val scene = scene {
            key(generation.value) {
                Row {
                    repeat(2) {
                        RiveAnimation(source, binding, Modifier.size(64.dp), onReady = { sessions += it }) {
                            DisposableEffect(Unit) {
                                stills++
                                onDispose { stills-- }
                            }
                        }
                    }
                }
            }
        }
        try {
            scene.advance()
            assertEquals(2, sessions.size)
            assertTrue(sessions.all { it.isPlaying })
            val lost = failures.toList()
            lost.forEach { it() }
            scene.advance()
            assertEquals(2, closed)
            assertEquals(2, stills)
            assertTrue(sessions.none { it.isPlaying })

            generation.value++
            scene.advance()
            lost.forEach { it() }
            scene.advance()
            assertEquals(4, sessions.size)
            assertTrue(sessions.takeLast(2).all { it.isPlaying })
            assertEquals(2, closed)
            assertEquals(0, stills)
        } finally {
            scene.close()
        }
    }

    @Test
    fun absentRuntimeAndInvalidSchemaUseStillAndIgnoreLateCallbacks() {
        var late: (() -> Unit)? = null
        var failures = 0
        var ready = false
        var still = false
        val source = mutableStateOf<RiveSource?>(null)
        val scene = scene {
            RiveAnimation(source.value, binding, Modifier.size(48.dp), onReady = { ready = true }, onFailed = { failures++ }) {
                SideEffect { still = true }
            }
        }
        try {
            scene.advance()
            assertTrue(still)
            assertEquals(0, failures)
            source.value = RiveSource { _, _, _, report, fail ->
                DisposableEffect(Unit) {
                    late = { report(binding.required, Player()); fail() }
                    onDispose { }
                }
            }
            scene.advance()
            val invalid = Player()
            // 让通知晚于来源切换。
            source.value = RiveSource { _, _, _, report, _ ->
                SideEffect { report(emptyMap(), invalid) }
            }
            scene.advance()
            checkNotNull(late).invoke()
            assertEquals(1, failures)
            assertFalse(ready)
        } finally {
            scene.close()
        }
    }
}

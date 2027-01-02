package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import io.github.dzhz.ui.glass.WallpaperGlassShaderString
import io.github.dzhz.ui.glass.live.GlassCausticShader
import io.github.dzhz.ui.glass.live.SpotlightShader
import io.github.dzhz.ui.glass.live.glassFloatingStandaloneShader
import io.github.dzhz.ui.glass.live.topBarGradientSources
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.impl.use
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShaderPreparationTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun firstWallpaperSurvivesOwnerHandoffButCannotEscapePauseExpiryOrPressure() = runTest {
        val lifecycle = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }.lifecycle
        lifecycle.currentState = Lifecycle.State.RESUMED
        val src = WallpaperGlassShaderString
        val staged = ShaderPreparation(1)
        suspend fun stage(): RuntimeEffect {
            val effect = RuntimeEffect.makeForShader(src)
            staged.withOwner {
                staged.prepare(src, { true }) { effect }
                launch(start = CoroutineStart.UNDISPATCHED) { staged.bridgeFirstWallpaper(lifecycle) }
            }
            return effect
        }
        val claimed = stage()
        staged.prepare(SpotlightShader, { true }) { error("must still occupy a slot") }
        testScheduler.advanceTimeBy(400)
        assertTrue(staged.take(src) === claimed)
        assertFalse(claimed.isClosed)
        claimed.close()

        val expired = stage()
        testScheduler.advanceTimeBy(599)
        assertFalse(expired.isClosed)
        testScheduler.advanceTimeBy(2)
        assertTrue(expired.isClosed)
        val paused = stage()
        lifecycle.currentState = Lifecycle.State.STARTED
        testScheduler.runCurrent()
        assertTrue(paused.isClosed)
        assertTrue(stage().isClosed)
        lifecycle.currentState = Lifecycle.State.RESUMED
        val low = stage()
        staged.clear()
        assertTrue(low.isClosed)
        assertNull(staged.take(src))
        assertEquals(1, staged.hits)
        assertEquals(4, staged.unused)
    }

    @Test
    fun handoffOnlyTakesAlreadyPublishedWallpaperWithoutWaitingForTheBatch() = runBlocking {
        val lifecycle = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }.lifecycle
        lifecycle.currentState = Lifecycle.State.RESUMED
        val staged = ShaderPreparation()
        val src = WallpaperGlassShaderString
        val published = RuntimeEffect.makeForShader(src)
        val other = RuntimeEffect.makeForShader(SpotlightShader)
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val batch = launch(start = CoroutineStart.UNDISPATCHED) {
            staged.withOwner {
                staged.startupBatch(listOf(src, SpotlightShader), { true }) {
                    if (it == src) published else {
                        entered.complete(Unit)
                        runBlocking { release.await() }
                        other
                    }
                }
            }
        }
        entered.await()
        try {
            launch(start = CoroutineStart.UNDISPATCHED) { staged.bridgeFirstWallpaper(lifecycle) }
            batch.cancel()
        } finally {
            release.complete(Unit)
        }
        batch.join()
        assertTrue(other.isClosed)
        assertTrue(staged.take(src) === published)
        published.close()
    }

    @Test
    fun startupPrioritizesFirstDrawAndReusesOnlyVacantSlotsForGradients() = runBlocking {
        val staged = ShaderPreparation()
        val first = startupGlassSources()
        assertEquals(listOf(SpotlightShader, glassFloatingStandaloneShader(), GlassCausticShader, WallpaperGlassShaderString), first)
        val exact = topBarGradientSources(3f)
        val ui = Thread.currentThread()
        val compiled = mutableListOf<String>()
        val compiler = { source: String ->
            assertTrue(Thread.currentThread() !== ui)
            compiled += source
            RuntimeEffect.makeForShader(source)
        }
        staged.withOwner {
            staged.startupBatch(first + first, { true }, compiler)
            staged.startupBatch(exact, { true }, compiler)
            assertEquals(first, compiled)
            for (source in first.take(3)) checkNotNull(staged.take(source)).close()
            staged.startupBatch(exact + exact, { true }, compiler)
            assertEquals((first + exact).distinct(), compiled)
            for (source in compiled.drop(3)) {
                checkNotNull(staged.take(source)).use { assertFalse(it.isClosed) }
                assertNull(staged.take(source))
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
    @Test
    fun refreshRateChangesKeepUnclaimedProgramsUntilDemandPauseOrMemoryPressure() = runTest {
        val owner = object : LifecycleOwner { override val lifecycle = LifecycleRegistry.createUnsafe(this) }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        val clock = StandardTestDispatcher(testScheduler)
        val rate = mutableFloatStateOf(60f)
        val available = { true }
        var starts = 0
        Dispatchers.setMain(clock)
        try {
            val scene = ImageComposeScene(1, 1, coroutineContext = clock) {
                val preparation = rememberBoardPreparation(owner.lifecycle, 3f, rate.floatValue, available)
                LaunchedEffect(preparation) {
                    starts++
                    preparation { false }
                }
            }
            fun frames() {
                repeat(4) {
                    Snapshot.sendApplyNotifications()
                    testScheduler.advanceTimeBy(16)
                    scene.render(testScheduler.currentTime * 1_000_000L).close()
                    testScheduler.runCurrent()
                }
            }
            try {
                frames()
                val src = WallpaperGlassShaderString
                val wall = RuntimeEffect.makeForShader(src)
                idlePrograms.withOwner { idlePrograms.startupBatch(listOf(src), { true }) { wall } }
                for (hz in listOf(90f, 72f, 60f, 120f)) {
                    rate.floatValue = hz
                    frames()
                    assertEquals(1, starts)
                    assertFalse(wall.isClosed)
                }
                val before = idlePrograms.hits
                sharedShader(src).asSkikoRuntimeShader().close()
                assertTrue(wall.isClosed)
                assertEquals(before + 1, idlePrograms.hits)

                val paused = RuntimeEffect.makeForShader(src)
                idlePrograms.prepare(src, { true }) { paused }
                owner.lifecycle.currentState = Lifecycle.State.STARTED
                frames()
                assertTrue(paused.isClosed)
                owner.lifecycle.currentState = Lifecycle.State.RESUMED
                frames()
                val low = RuntimeEffect.makeForShader(src)
                idlePrograms.prepare(src, { true }) { low }
                idlePrograms.clear()
                assertTrue(low.isClosed)
                assertNull(idlePrograms.take(src))
            } finally {
                scene.close()
                testScheduler.runCurrent()
                idlePrograms.clear()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun startupCanBeClaimedBeforeWorkerReturnsAndLateResultsAreReleased() = runBlocking {
        val staged = ShaderPreparation()
        val sources = List(3) { "half4 main(float2 p) { return half4(0.$it); }" }
        val late = RuntimeEffect.makeForShader(sources[1])
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val worker = launch(start = CoroutineStart.UNDISPATCHED) {
            staged.startupBatch(sources, { true }) { source ->
                when (source) {
                    sources[0] -> RuntimeEffect.makeForShader(source)
                    sources[1] -> {
                        entered.complete(Unit)
                        runBlocking { release.await() }
                        late
                    }
                    else -> error("cleared ticket must not compile")
                }
            }
        }
        entered.await()
        try {
            staged.startupBatch(sources, { true }) { error("duplicate") }
            checkNotNull(staged.take(sources[0])).close()
            assertNull(staged.take(sources[1]))
            staged.clear()
        } finally {
            release.complete(Unit)
        }
        worker.join()
        assertTrue(late.isClosed)
        assertEquals(1, staged.hits)
        assertEquals(1, staged.late)
    }

    @Test
    fun waitWhenAnIdleFrameWasMissedAtTheCurrentRefreshRate() {
        assertTrue(missedWarmupFrame(16_666_667L, 120f))
        assertFalse(missedWarmupFrame(8_333_333L, 120f))
        assertFalse(missedWarmupFrame(16_666_667L, 60f))
        assertTrue(missedWarmupFrame(33_333_333L, Float.NaN))
    }

    @Test
    fun onlyWarmRelatedProgramsAndKeepBounded() = runBlocking {
        assertTrue(glassPreparationOrder(3f) { false }.isEmpty())
        val planned = glassPreparationOrder(3f) { it == GlassCausticShader }
        assertEquals(topBarGradientSources(3f), planned)
        assertTrue(planned.size <= 2)
        assertTrue(topBarGradientSources(2.5f).size <= 1)
        assertTrue(topBarGradientSources(30f).size <= 1)
        val programs = List(3) { "half4 main(float2 p) { return half4(0.$it); }" }
        val staged = ShaderPreparation()
        try {
            for (key in programs) staged.prepare(key, { true })
            staged.prepare(programs.first(), { true }) { error("duplicate") }
            assertNull(staged.take(programs.last()))
            for (key in programs.take(2)) {
                checkNotNull(staged.take(key)).use { assertFalse(it.isClosed) }
                assertNull(staged.take(key))
            }
        } finally {
            staged.clear()
        }
    }

    @Test
    fun lostRaceAndMemoryPressureCannotPublish() = runBlocking {
        val staged = ShaderPreparation()
        val src = "half4 main(float2 p) { return half4(0.5); }"
        var needed = true
        val lost = RuntimeEffect.makeForShader(src)
        staged.prepare(src, { needed }) { needed = false; lost }
        assertTrue(lost.isClosed)
        val expired = RuntimeEffect.makeForShader(src)
        staged.prepare(src, { true }) { staged.clear(); expired }
        assertTrue(expired.isClosed)
        assertNull(staged.take(src))
        staged.prepare(src, { true })
        staged.clear()
        assertNull(staged.take(src))
    }

    @Test
    fun releaseUnusedOnlyAfterLastOwnerStops() = runBlocking {
        val staged = ShaderPreparation()
        val src = "half4 main(float2 p) { return half4(0.5); }"
        val program = RuntimeEffect.makeForShader(src)
        staged.withOwner {
            staged.withOwner { staged.prepare(src, { true }) { program } }
            assertFalse(program.isClosed)
        }
        assertTrue(program.isClosed)
        assertNull(staged.take(src))
    }

    @Test
    fun resumeCanCompileBeforeAbandonedWorkerReturns() = runBlocking {
        val staged = ShaderPreparation(1)
        val src = "half4 main(float2 p) { return half4(0.25); }"
        val old = RuntimeEffect.makeForShader(src)
        val fresh = RuntimeEffect.makeForShader(src)
        val resumed = CompletableDeferred<Unit>()
        val completed = CompletableDeferred<Unit>()
        val first = launch(start = CoroutineStart.UNDISPATCHED) {
            staged.prepare(src, { true }) { resumed.await(); old }
        }
        staged.clear()
        val second = launch(start = CoroutineStart.UNDISPATCHED) {
            staged.prepare(src, { true }) { completed.await(); fresh }
        }
        resumed.complete(Unit)
        first.join()
        assertTrue(old.isClosed)
        staged.prepare(src, { true }) { error("old completion freed the replacement ticket") }
        completed.complete(Unit)
        second.join()
        assertTrue(staged.take(src) === fresh)
        fresh.close()
        assertEquals(1, staged.hits)
    }

    @Test
    fun demandDuringPreparationReleasesCapacityAndDiscardsLateProgram() = runBlocking {
        val staged = ShaderPreparation(1)
        val src = "half4 main(float2 p) { return half4(0.5); }"
        val late = RuntimeEffect.makeForShader(src)
        staged.prepare(src, { true }) {
            assertNull(staged.take(src))
            staged.prepare(src + " ", { true })
            late
        }
        assertTrue(late.isClosed)
        assertNull(staged.take(src))
        assertEquals(1, staged.late)
        staged.clear()
        assertEquals(1, staged.unused)
    }

    @Test
    fun actualConsumerUsesProgramAndBuildersAreIndependent() = runBlocking {
        val src = "uniform float alpha; half4 main(float2 p) { return half4(alpha); }"
        val prepared = RuntimeEffect.makeForShader(src)
        val hits = idlePrograms.hits
        idlePrograms.prepare(src, { true }) { prepared }
        RuntimeShader(src).asSkikoRuntimeShader().use { direct ->
            assertFalse(prepared.isClosed)
            assertEquals(hits, idlePrograms.hits)
            val shader = sharedShader(src)
            shader.asSkikoRuntimeShader().use { shared ->
                assertTrue(prepared.isClosed)
                assertEquals(hits + 1, idlePrograms.hits)
                assertTrue(shared !== direct)
                shader.setFloatUniform("alpha", 0.5f)
                shared.makeShader().close()
            }
        }
    }
}

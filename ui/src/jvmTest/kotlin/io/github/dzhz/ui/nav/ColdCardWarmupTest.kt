@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)

package io.github.dzhz.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

class ColdCardWarmupTest {
    private fun runScene(
        fastWarm: Boolean = false,
        block: (activeSetter: (Boolean) -> Unit, advanceFrame: () -> Unit, state: WarmupState) -> Unit,
    ) = SwingUtilities.invokeAndWait {
        val scheduler = StandardTestDispatcher()
        var active by mutableStateOf(false)
        val state = WarmupState()
        val scene = ImageComposeScene(1080, 2400, Density(3f), coroutineContext = scheduler) {
            ColdCardWarmupOverlay(
                active = active,
                screenCornerPx = 96f,
                fastWarm = fastWarm,
                onBehindBlurChanged = { state.blurs += it },
                onStepDrawn = { state.steps++ },
                onFinished = { state.finishes++ },
            ) {
                DisposableEffect(Unit) {
                    state.detailMounted = true
                    onDispose { state.detailMounted = false }
                }
                Box(Modifier.fillMaxSize())
            }
        }
        var nowNs = 0L
        fun advanceFrame() {
            nowNs += 16_000_000L
            scheduler.scheduler.advanceTimeBy(16L)
            scene.render(nowNs).close()
            scheduler.scheduler.runCurrent()
        }
        try {
            scene.render(0L).close()
            scheduler.scheduler.runCurrent()
            block({ active = it }, ::advanceFrame, state)
        } finally {
            scene.close()
            ExpandOrigins.clear()
        }
    }

    private class WarmupState {
        var steps = 0
        var finishes = 0
        var detailMounted = false
        val blurs = mutableListOf<Dp>()
    }

    @Test
    fun inactiveRendersNothingAndEmitsNoCallbacks() = runScene { _, advanceFrame, state ->
        repeat(4) { advanceFrame() }
        assertFalse(state.detailMounted)
        assertEquals(0, state.steps)
        assertEquals(0, state.finishes)
        assertTrue(state.blurs.isEmpty())
        assertNull(ExpandOrigins.contentTransition.value)
    }

    @Test
    fun activeFullRunsSevenStagesCoveringAllBlurBucketsAndResetsToZero() = runScene(fastWarm = false) { setActive, advanceFrame, state ->
        setActive(true)
        // 第 1 帧触发 LaunchedEffect 切入 OpeningModulate，第 2 帧完成挂载
        advanceFrame()
        advanceFrame()
        assertTrue(state.detailMounted)
        // 推进剩余绘制阶段 + 2 个清理帧（留余量验证幂等）
        repeat(14) { advanceFrame() }
        assertEquals(7, state.steps)
        assertFalse(state.detailMounted)
        assertEquals(1, state.finishes)
        assertTrue(state.blurs.containsAll(Recede.BLUR_BUCKETS), "Expected all blur buckets, saw=${state.blurs}")
        assertEquals(0.dp, state.blurs.last())
        assertNull(ExpandOrigins.contentTransition.value)
    }

    @Test
    fun activeFastWarmRunsThreeStagesUnmountsDetailAndResetsToZero() = runScene(fastWarm = true) { setActive, advanceFrame, state ->
        setActive(true)
        // 第 1 帧触发 LaunchedEffect 切入 OpeningModulate，第 2 帧完成挂载
        advanceFrame()
        advanceFrame()
        assertTrue(state.detailMounted)
        // 推进剩余快速绘制阶段 + 1 个清理帧（留余量验证幂等）
        repeat(8) { advanceFrame() }
        assertEquals(3, state.steps)
        assertFalse(state.detailMounted)
        assertEquals(1, state.finishes)
        assertEquals(listOf(4.dp, 14.dp, 24.dp), state.blurs.filter { it > 0.dp })
        assertEquals(0.dp, state.blurs.last())
        assertNull(ExpandOrigins.contentTransition.value)
    }

    @Test
    fun cancellingMidwayUnmountsDetailResetsBlurAndFinishesOnce() = runScene { setActive, advanceFrame, state ->
        setActive(true)
        advanceFrame()
        advanceFrame()
        assertTrue(state.detailMounted)
        assertTrue(state.steps in 1..6)

        setActive(false)
        advanceFrame()
        assertFalse(state.detailMounted)
        assertEquals(1, state.finishes)
        assertEquals(0.dp, state.blurs.last())
        val stepsAfterCancel = state.steps
        repeat(4) { advanceFrame() }
        assertEquals(stepsAfterCancel, state.steps)
        assertEquals(1, state.finishes)
    }

    @Test
    fun warmupCardRegistryRegistersTriggersAndUnregistersCleanly() {
        val registry = WarmupCardRegistry()
        assertFalse(registry.trigger("weather"))
        var calls = 0
        val first: () -> Boolean = { calls++; true }
        val second: () -> Boolean = { calls += 10; true }
        registry.register("weather", first)
        assertTrue(registry.trigger("weather"))
        assertEquals(1, calls)
        // 注册新回调后，旧回调注销不能误删新回调
        registry.register("weather", second)
        registry.unregister("weather", first)
        assertTrue(registry.trigger("weather"))
        assertEquals(11, calls)
        registry.unregister("weather", second)
        assertFalse(registry.trigger("weather"))
    }
}

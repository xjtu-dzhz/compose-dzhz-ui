package io.github.dzhz.ui.demo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.demo.app.PrepareDemoCatalog
import io.github.dzhz.ui.page.LocalPageSettling
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import javax.swing.SwingUtilities
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertSame

@OptIn(ExperimentalComposeUiApi::class)
class DemoCatalogTest {
    @Test fun directAndBackgroundReadersShareTheSameOrderedCatalog() = runBlocking {
        val prepared = async(Dispatchers.Default) {
            prepareDemoCatalog()
            AllDemos
        }
        val direct = AllDemos
        assertSame(direct, prepared.await())
        val expected = listOf(Showcase) + PartDemos + LastDemos + NewDemos + ControlDemos + IconDemos +
            FieldDemos + FeedbackDemos + ListDemos + OverlayDemos + PageDemos + GlassDemos +
            BoardDemos + MotionDemos + MediaDemos + MapDemos
        assertEquals(expected, direct)
        assertEquals(direct.size, direct.distinctBy { it.id }.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun preparationWaitsForAnIdleVisiblePageAndUsesTheWorker() = SwingUtilities.invokeAndWait {
        val ui = StandardTestDispatcher()
        val worker = StandardTestDispatcher(ui.scheduler)
        val visible = mutableStateOf(false)
        val settling = mutableStateOf(false)
        val busy = mutableStateOf(false)
        var y: Float? = null
        var passes = 0
        var interrupted = false
        val scene = ImageComposeScene(32, 32, Density(1f), coroutineContext = ui) {
            CompositionLocalProvider(
                LocalPageVisible provides PageSignal { visible.value },
                LocalPageSettling provides PageSignal { settling.value },
            ) {
                PrepareDemoCatalog(busy = { busy.value }, headerY = { y }, worker = worker) {
                    assertSame(worker, currentCoroutineContext()[ContinuationInterceptor])
                    if (++passes == 1) {
                        try {
                            awaitCancellation()
                        } finally {
                            interrupted = true
                        }
                    }
                }
            }
        }
        fun frame(ms: Long = 16) {
            ui.scheduler.advanceTimeBy(ms)
            scene.render(ui.scheduler.currentTime * 1_000_000).close()
            ui.scheduler.runCurrent()
        }
        try {
            repeat(5) { frame() }
            frame(240)
            frame(240)
            assertEquals(0, passes)
            settling.value = true
            visible.value = true
            frame()
            frame(240)
            assertEquals(0, passes)
            busy.value = true
            settling.value = false
            frame()
            frame(240)
            assertEquals(0, passes)
            busy.value = false
            frame()
            // 松手后滚动标志已清掉。头部未定位或仍在回弹时，不能开始加载。
            frame(120)
            assertEquals(0, passes)
            for (position in listOf(-2014f, -1710f, -1601f)) {
                y = position
                frame(90)
                assertEquals(0, passes)
            }
            frame(90)
            assertEquals(1, passes)
            assertFalse(interrupted)
            busy.value = true
            frame()
            assertTrue(interrupted)
            busy.value = false
            frame()
            // 两个调度器共用时钟，走完后台任务和回到 UI 写入 ready 的续体再发下一次手势。
            frame(240)
            assertEquals(2, passes)
            busy.value = true
            frame()
            busy.value = false
            frame()
            frame(240)
            assertEquals(2, passes)
        } finally {
            scene.close()
            ui.scheduler.runCurrent()
        }
    }
}

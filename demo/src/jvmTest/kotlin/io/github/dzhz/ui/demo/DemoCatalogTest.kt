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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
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

    @Test fun preparationWaitsForAnIdleVisiblePageAndRunsOffTheUiThread() = runBlocking {
        val visible = mutableStateOf(false)
        val settling = mutableStateOf(false)
        val busy = mutableStateOf(false)
        val preparedBy = CompletableDeferred<Thread>()
        val passes = AtomicInteger()
        val interrupted = CompletableDeferred<Unit>()
        val begun = CompletableDeferred<Unit>()
        val scene = ImageComposeScene(32, 32, Density(1f), coroutineContext = coroutineContext) {
            CompositionLocalProvider(
                LocalPageVisible provides PageSignal { visible.value },
                LocalPageSettling provides PageSignal { settling.value },
            ) {
                PrepareDemoCatalog(busy = { busy.value }) {
                    if (passes.incrementAndGet() == 1) {
                        begun.complete(Unit)
                        try {
                            awaitCancellation()
                        } finally {
                            interrupted.complete(Unit)
                        }
                    }
                    preparedBy.complete(Thread.currentThread())
                }
            }
        }
        fun frame() = scene.render(System.nanoTime()).close()
        suspend fun stillWaiting() {
            frame()
            delay(240)
            frame()
            assertFalse(begun.isCompleted)
        }
        suspend fun until(event: CompletableDeferred<*>) = withTimeout(5_000) {
            while (!event.isCompleted) {
                frame()
                delay(16)
            }
        }
        try {
            repeat(5) {
                frame()
                delay(16)
            }
            stillWaiting()
            settling.value = true
            visible.value = true
            stillWaiting()
            busy.value = true
            settling.value = false
            stillWaiting()
            busy.value = false
            until(begun)
            busy.value = true
            until(interrupted)
            assertFalse(preparedBy.isCompleted)
            busy.value = false
            until(preparedBy)
            assertNotSame(Thread.currentThread(), preparedBy.await())
            busy.value = true
            frame()
            busy.value = false
            frame()
            delay(220)
            frame()
            assertEquals(2, passes.get())
        } finally {
            scene.close()
        }
    }
}

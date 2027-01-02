@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)

package io.github.dzhz.ui.demo

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.demo.app.FacePage
import io.github.dzhz.ui.demo.app.ShowRoute
import io.github.dzhz.ui.demo.app.WithDetailStaged
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.PageHost
import io.github.dzhz.ui.nav.pageStackOf
import io.github.dzhz.ui.nav.rootPage
import io.github.dzhz.ui.theme.DzhzTheme
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

class DetailStagedTest {
    private fun collectTexts(scene: ImageComposeScene): Set<String> {
        val out = mutableSetOf<String>()
        fun walk(node: SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { out += it.text }
            node.children.forEach(::walk)
        }
        scene.semanticsOwners.forEach { walk(it.unmergedRootSemanticsNode) }
        return out
    }

    private fun runCase(staged: Boolean, block: (collect: () -> Set<String>, advanceFrame: () -> Unit) -> Unit) =
        SwingUtilities.invokeAndWait {
            val scheduler = StandardTestDispatcher()
            val stack = pageStackOf(ShowRoute.Root)
            val scene = ImageComposeScene(1080, 2400, Density(3f), coroutineContext = scheduler) {
                DzhzTheme(dark = false) {
                    DemoLocale(english = false) {
                        GlassWindow(false) {
                            WithDetailStaged(enabled = staged) {
                                PageHost(stack, {}) {
                                    rootPage<ShowRoute.Root>(stack) {
                                        FacePage("weather", onBack = {})
                                    }
                                }
                            }
                        }
                    }
                }
            }
            var nowNs = 0L
            fun advanceFrame() {
                nowNs += 8_333_333L
                scheduler.scheduler.advanceTimeBy(9L)
                scene.render(nowNs).close()
                scheduler.scheduler.runCurrent()
            }
            try {
                scene.render(0L).close()
                scheduler.scheduler.runCurrent()
                block({ collectTexts(scene) }, ::advanceFrame)
            } finally {
                scene.close()
                ExpandOrigins.clear()
            }
        }

    @Test
    fun disabledRendersChartOnFirstFrame() = runCase(staged = false) { texts, _ ->
        val first = texts()
        assertTrue(first.any { it.contains("这周气温") }, "Expected chart immediately when staged=off, got: $first")
    }

    @Test
    fun enabledDefersChartPastFlush3AndRendersAfterFiveFrames() = runCase(staged = true) { texts, advanceFrame ->
        val first = texts()
        assertFalse(first.any { it.contains("这周气温") }, "Expected chart deferred on frame 0, got: $first")
        repeat(2) { advanceFrame() }
        val mid = texts()
        assertFalse(mid.any { it.contains("这周气温") }, "Expected chart still deferred past Flush 3 (frame 2), got: $mid")
        repeat(5) { advanceFrame() }
        val later = texts()
        assertTrue(later.any { it.contains("这周气温") }, "Expected chart ready after 5 frames, got: $later")
    }
}

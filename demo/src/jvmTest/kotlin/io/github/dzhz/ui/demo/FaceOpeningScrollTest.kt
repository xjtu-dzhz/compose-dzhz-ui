@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)

package io.github.dzhz.ui.demo

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.board.BoardGroup
import io.github.dzhz.ui.board.BoardLayout
import io.github.dzhz.ui.board.BoardLook
import io.github.dzhz.ui.board.BoardScaffold
import io.github.dzhz.ui.board.BoardTile
import io.github.dzhz.ui.board.rememberBoard
import io.github.dzhz.ui.demo.app.FacePage
import io.github.dzhz.ui.demo.app.ShowRoute
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.PageHost
import io.github.dzhz.ui.nav.page
import io.github.dzhz.ui.nav.pageStackOf
import io.github.dzhz.ui.nav.rootPage
import io.github.dzhz.ui.theme.DzhzTheme
import javax.swing.SwingUtilities
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

/** 矮窗口让真实天气详情有滚动余量。摘要起手滚动，天气图起手不抢滚动。 */
class FaceOpeningScrollTest {
    @Test fun weatherHeaderWithSolidBar() = checkWeather(glass = false)
    @Test fun weatherHeaderWithGlassBar() = checkWeather(glass = true)

    private fun checkWeather(glass: Boolean) = SwingUtilities.invokeAndWait {
        val scheduler = StandardTestDispatcher()
        val stack = pageStackOf(ShowRoute.Root)
        val tile = BoardTile("one", "weather", 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("home", tiles = listOf(tile))))
        val height = 360
        val scene = ImageComposeScene(400, height, Density(1f), coroutineContext = scheduler) {
            DzhzTheme(dark = false, inputProfile = InputProfile.Touch) {
                GlassWindow(glass) {
                    PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                        rootPage<ShowRoute.Root>(stack) {
                            val face = lifeFace("weather", onOpen = {
                                val route = ShowRoute.Face(it)
                                ExpandOrigins.onPush(route, aboveRoot = true)
                                stack.add(route)
                            })
                            BoardScaffold(rememberBoard(layout, {}), mapOf(face.key to face), BoardLook())
                        }
                        page<ShowRoute.Face>(expand(ShowRoute.Face::class)) {
                            FacePage(it.key) { stack.removeAt(stack.lastIndex) }
                        }
                    }
                }
            }
        }
        var now = 0L
        fun frame(ms: Long = 16) {
            now += ms
            scheduler.scheduler.advanceTimeBy(ms)
            scene.render(now * 1_000_000L).close()
            scheduler.scheduler.runCurrent()
        }
        fun touch(type: PointerEventType, p: Offset) {
            scene.sendPointerEvent(type, p, timeMillis = now, type = PointerType.Touch,
                buttons = PointerButtons(isPrimaryPressed = type != PointerEventType.Release))
            frame()
        }
        fun open() {
            touch(PointerEventType.Press, Offset(100f, 90f))
            touch(PointerEventType.Release, Offset(100f, 90f))
            repeat(140) {
                val live = ExpandOrigins.contentTransition.value
                if (live != null && live.overlayReady && !live.ending) {
                    val w = live.window
                    val gap = maxOf(abs(w.left), abs(w.top), abs(w.right - 400), abs(w.bottom - height))
                    if (gap > 0f && gap < .45f) return
                }
                frame(if (live != null && live.grown > .9f) 4 else 16)
            }
            error("未观察到天气卡临近落稳")
        }
        fun listRange(node: SemanticsNode): ScrollAxisRange? {
            val axis = node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
            if (axis != null && axis.maxValue() > 0f) return axis
            return node.children.firstNotNullOfOrNull(::listRange)
        }
        fun drag(y: Float, early: Boolean): Float {
            open()
            if (!early) repeat(40) { frame() }
            val axis = checkNotNull(scene.semanticsOwners.firstNotNullOfOrNull { listRange(it.rootSemanticsNode) })
            val initial = axis.value()
            touch(PointerEventType.Press, Offset(180f, y))
            repeat(5) { touch(PointerEventType.Move, Offset(180f, y - (it + 1) * 24)) }
            val moved = axis.value() - initial
            repeat(8) { frame() }
            touch(PointerEventType.Release, Offset(180f, y - 120f))
            repeat(35) { frame() }
            assertEquals(2, stack.size)
            stack.removeAt(stack.lastIndex)
            repeat(52) { frame() }
            return moved
        }
        try {
            repeat(58) { frame() }
            val early = drag(165f, true)
            val chart = drag(295f, true)
            val normal = drag(165f, false)
            assertTrue(normal > 0f)
            assertEquals(normal, early)
            assertEquals(0f, chart)
        } finally {
            scene.close()
            ExpandOrigins.clear()
        }
    }
}

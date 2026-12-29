package io.github.dzhz.ui.page

import io.github.dzhz.ui.controls.Text
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import io.github.dzhz.ui.overlay.RoundSheet
import io.github.dzhz.ui.overlay.OverlayHost
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.focusable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking

/** 画面 400×800：第 0 页空白，第 1 页顶上是顶栏、往下是切换条和能横滑的内页，第 2 页空白。 */
class TabPageHostTest {
    private var at by mutableIntStateOf(0)
    private var inner by mutableIntStateOf(0)
    private var tapped = 0

    @Test fun immediateFirstSettleDoesNotBlockHomeInput() {
        val immediate = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) = block.run()
        }
        val motion = TabPageMotion(4, 0)
        runBlocking(immediate) { motion.settle(0) }
        assertFalse(motion.moving)
    }

    @Test fun hiddenDestinationCannotTakeATap() {
        val motion = TabPageMotion(2, 0)
        InputScene.run(InputProfile.Touch, {
            TabPageHost(2, at, { at = it }, motion = motion) { index ->
                Box(Modifier.fillMaxSize().clickable { tapped += index + 1 })
            }
        }) {
            val center = Offset(200f, 400f)
            at = 1
            repeat(3) { frame() }
            assertEquals(0f, depthAlpha(motion.shown(1)))
            touchDown(center); touchUp(center)
            assertEquals(0, tapped)
            advance(1000)
            touchDown(center); touchUp(center)
            assertEquals(2, tapped)
        }
    }

    @Test fun reverseSwipeContinuesFromTheVisibleFrame() {
        val motion = TabPageMotion(2, 0)
        var slop = 0f
        InputScene.run(InputProfile.Touch, {
            slop = LocalViewConfiguration.current.touchSlop
            TabPageHost(2, at, { at = it }, motion = motion) { Box(Modifier.fillMaxSize()) }
        }) {
            at = 1
            repeat(4) { frame() }
            val down = Offset(40f, 400f)
            touchDown(down)
            val first = motion.shown(0)
            val second = motion.shown(1)
            // 首次移动就跨过触摸阈值，最远处仍有一部分第二页，接管时跳回零也能检出。
            assertTrue(slop < 30f)
            assertTrue(second > 40f / 400f && second < 0.5f)
            for (x in listOf(70f, 80f, 60f)) {
                touchMove(Offset(x, down.y))
                val delta = (x - down.x - slop).coerceAtLeast(0f) / 400f
                assertEquals(first + delta, motion.shown(0), 0.001f, "第 0 页，x=$x")
                assertEquals(second - delta, motion.shown(1), 0.001f, "第 1 页，x=$x")
            }
            touchUp(Offset(60f, 400f)); advance(1000)
            assertEquals(0, at)
            assertEquals(1f, motion.shown(0))
        }
    }

    @Test fun fastSwipeIncludesTheFirstSamplesAndPullingBackDoesNotFlipDirection() {
        at = 1
        InputScene.run(InputProfile.Touch, {
            TabPageHost(3, at, { at = it }) { Box(Modifier.fillMaxSize()) }
        }) {
            for (start in listOf(308f, 352f)) for (returning in listOf(false, true)) {
                at = 1
                advance(900)
                touchDown(Offset(start, 450f))
                for (i in 1..3) touchMove(Offset(start - i * 128f / 3, 450f), if (i == 3 && !returning) 6 else 16)
                if (returning) for (i in 1..4) {
                    touchMove(Offset(start - 128f + 27.2f * i, 450f), if (i == 4) 6 else 16)
                }
                touchUp(Offset(start - if (returning) 19.2f else 128f, 450f))
                advance(900)
                assertEquals(if (returning) 1 else 2, at, "起点 $start，回拉 $returning")
            }
        }
    }

    @Test fun blankPageSwipesEitherWay() = scene(1 to 0) {
        at = 0; advance(600)
        swipe(300f, 60f, 600f)
        assertEquals(1, at)
    }

    @Test fun shortSlowSwipeComesBack() = scene(0 to 0) {
        swipe(300f, 200f, 600f, steps = 60)
        assertEquals(0, at)
    }

    @Test fun noPageBeyondTheEnds() = scene(0 to 0) {
        swipe(100f, 380f, 600f)
        assertEquals(0, at)
    }

    @Test fun innerPagerWinsInTheMiddle() = scene(1 to 0) {
        swipe(300f, 90f, 600f)
        assertEquals(1 to 1, at to inner)
    }

    @Test fun edgeBeatsInnerPager() = scene(1 to 0) {
        swipe(380f, 100f, 600f)
        assertEquals(2 to 0, at to inner)
    }

    @Test fun topBarBeatsEverything() = scene(1 to 0) {
        swipe(250f, 30f, 25f)
        assertEquals(2 to 0, at to inner)
    }

    @Test fun ownedAreaIsNeverTaken() = scene(1 to 0) {
        swipe(380f, 100f, 75f)
        assertEquals(1, at)
    }

    /** 去过第 1 页以后回到第 0 页：它的切换条藏在下面，既不挡滑动，也不吃点击。 */
    @Test fun hiddenPageDoesNotInterfere() = scene(1 to 0) {
        at = 0; advance(600)
        touchDown(Offset(200f, 75f)); touchUp(Offset(200f, 75f)); advance(300)
        assertEquals(0, tapped)
        swipe(300f, 60f, 75f)
        assertEquals(1, at)
    }

    @Test fun verticalDragDoesNotSwitch() = scene(1 to 0) {
        touchDown(Offset(20f, 600f))
        for (i in 1..20) touchMove(Offset(20f + i * 2f, 600f - i * 15f))
        touchUp(Offset(60f, 300f)); advance(600)
        assertEquals(1, at)
    }

    /** 按住超过长按时间再拖，是拿起来排序，不换页；靠边也一样。 */
    @Test fun longPressDragIsNotASwipe() = scene(1 to 0) {
        touchDown(Offset(20f, 600f))
        repeat(50) { touchMove(Offset(20f, 600f)) }
        for (i in 1..12) touchMove(Offset(20f + i * 25f, 600f))
        touchUp(Offset(320f, 600f)); advance(800)
        assertEquals(1, at)
    }

    private fun InputScene.swipe(from: Float, to: Float, y: Float, steps: Int = 12) {
        touchDown(Offset(from, y))
        for (i in 1..steps) touchMove(Offset(from + (to - from) * i / steps, y))
        repeat(8) { touchMove(Offset(to, y)) }
        touchUp(Offset(to, y))
        advance(800)
    }

    private fun scene(start: Pair<Int, Int>, test: InputScene.() -> Unit) {
        at = start.first
        inner = start.second
        InputScene.run(InputProfile.Touch, {
            TabPageHost(3, at, { at = it }) { page ->
                if (page == 1) Column(Modifier.fillMaxSize()) {
                    Box(Modifier.tabSwipeZone().fillMaxWidth().height(50.dp))
                    Box(Modifier.ownsHorizontalDrag().fillMaxWidth().height(50.dp).clickable { tapped++ })
                    AppTabPager(3, inner, { inner = it }, Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
                } else Box(Modifier.fillMaxSize())
            }
        }, test)
    }

    /** 切走以后：那一页算看不见，开着的面板跟着消失、切回来还在，输入框不再占着焦点。 */
    @Test fun leavingAPageHidesItsSheetAndFocus() {
        var focused = false
        at = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                TabPageHost(2, at, { at = it }) { index ->
                    Box(Modifier.fillMaxSize()) {
                        if (index == 0) {
                            val focus = remember { FocusRequester() }
                            Box(Modifier.size(40.dp).focusRequester(focus).onFocusChanged { focused = it.isFocused }.focusable())
                            LaunchedEffect(Unit) { focus.requestFocus() }
                            RoundSheet(true, {}, "面板") { Text("面板里") }
                        } else Text("第二页")
                    }
                }
            }
        }) {
            advance(1500)
            assertNotNull(find("面板里"))
            at = 1
            advance(1200)
            assertNull(find("面板里"))
            assertNotNull(find("第二页"))
            assertFalse(focused)
            at = 0
            advance(1200)
            assertNotNull(find("面板里"))
        }
    }
}

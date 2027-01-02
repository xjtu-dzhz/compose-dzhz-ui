package io.github.dzhz.ui.overlay

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 消息条：底下的撤销和倒计时，顶上的提示。 */
class BannerUndoTest {
    private val done = mutableListOf<String>()

    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

    @Test fun undoBarWaitsWhileHeldAndFlicksAway() {
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.undoable("已删除") { done += "撤" }
            advance(700)
            val at = assertNotNull(find("已删除"))
            touchDown(at); advance(6000)
            assertNotNull(find("已删除"))
            for (i in 1..5) touchMove(at + Offset(0f, 12f * i))
            touchUp(at + Offset(0f, 60f)); advance(800)
            assertNull(find("已删除"))
            assertEquals(emptyList(), done)
        }
    }

    /** 连着删几条并成一条，撤销按倒着的顺序全部恢复，且只恢复一次；已经收走的不会再被带回来。 */
    @Test fun undoBarRestoresEverythingItCovers() {
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.undoable("已删除") { done += "过期" }
            advance(6500)
            assertNull(find("已删除"))
            for (name in listOf("一", "二")) { state.undoable("已删除") { done += name }; advance(500) }
            val undo = assertNotNull(find("撤销"))
            repeat(2) { touchDown(undo); touchUp(undo) }
            advance(800)
            assertEquals(listOf("二", "一"), done)
        }
    }

    /** 失败的比普通的多停一会儿；字多的停得久，有上限。 */
    @Test fun failuresAndLongMessagesStayLonger() {
        assertEquals(2200L, readingMillis("已保存"))
        assertEquals(5000L, readingMillis("长".repeat(200)))
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.show("已保存"); advance(3000)
            assertNull(find("已保存"))
            state.fail("保存失败"); advance(3000)
            assertNotNull(find("保存失败"))
            advance(1500)
            assertNull(find("保存失败"))
        }
    }

    /** 倒计时那条没有按钮，从顶上来，到点就收；底下还能反悔的那条不受影响。 */
    @Test fun countdownHasNoButtonAndEndsOnTime() {
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.undoable("已删除") { done += "撤" }
            advance(500)
            state.countdown("再按一次退出", 2000); advance(1500)
            val top = assertNotNull(find("再按一次退出"))
            val undo = assertNotNull(find("撤销"))
            assertTrue(top.y < undo.y)
            advance(1500)
            assertNull(find("再按一次退出"))
            touchDown(undo); touchUp(undo); advance(300)
            assertEquals(listOf("撤"), done)
        }
    }

    /** 窗口失去焦点（退到桌面）时，限时的那条马上没了，能反悔的那条还在。 */
    @Test fun countdownLeavesWithTheWindow() {
        val state = BannerState()
        val window = object : WindowInfo {
            override var isWindowFocused by mutableStateOf(true)
        }
        run({ CompositionLocalProvider(LocalWindowInfo provides window) { BannerHost(state) } }) {
            state.undoable("已删除") {}
            state.countdown("再按一次退出", 2000); advance(700)
            assertNotNull(find("再按一次退出"))
            window.isWindowFocused = false; advance(50)
            assertNull(find("再按一次退出"))
            assertNotNull(find("已删除"))
        }
    }

    /** 撤销还在时来的邀请先等着，不顶掉能反悔的那条。 */
    @Test fun offerWaitsForTheUndo() {
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.undoable("已删除") { done += "撤" }
            advance(500)
            state.offer("剪贴板里有链接", "打开") { done += "开" }
            advance(500)
            assertNull(find("剪贴板里有链接"))
            val undo = assertNotNull(find("撤销"))
            touchDown(undo); touchUp(undo); advance(1500)
            val open = assertNotNull(find("打开"))
            touchDown(open); touchUp(open); advance(300)
            assertEquals(listOf("撤", "开"), done)
        }
    }

    @Test fun replacingAnOfferWhilePressedRequiresANewTap() {
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.offer("打开甲", "打开") { done += "甲" }
            advance(700)
            val at = assertNotNull(find("打开"))
            touchDown(at)
            state.offer("打开乙", "打开") { done += "乙" }
            advance(100)
            touchUp(at)
            advance(700)
            assertEquals(emptyList(), done)
            val next = assertNotNull(find("打开"))
            touchDown(next)
            touchBurst(listOf(next), lift = true)
            advance(500)
            assertEquals(listOf("乙"), done)
        }
    }

    @Test fun latestOfferReplacesTheOneWaitingWhenUndoCloses() {
        val state = BannerState()
        run({ BannerHost(state) }) {
            state.undoable("已删除") { done += "撤" }
            state.offer("过期邀请", "打开") { done += "旧" }
            advance(700)
            val undo = assertNotNull(find("撤销"))
            touchDown(undo); touchUp(undo)
            state.offer("新邀请", "打开") { done += "新" }
            advance(700)
            val open = assertNotNull(find("打开"))
            touchDown(open); touchUp(open)
            advance(700)
            assertNull(find("过期邀请"))
            assertEquals(listOf("撤", "新"), done)
        }
    }

    /** 很快地横着一划，没划多远也算甩走；同样远慢慢划，松手弹回来。 */
    @Test fun quickSidewaysFlickDismisses() {
        val state = BannerState()
        val text = "已删除三张照片和两段很长的视频"
        run({ BannerHost(state) }) {
            fun swipe(steps: Int) {
                val at = assertNotNull(find(text))
                touchDown(at)
                for (i in 1..steps) touchMove(at + Offset(60f * i / steps, 0f))
                touchUp(at + Offset(60f, 0f)); advance(600)
            }
            state.undoable(text) {}
            advance(700)
            swipe(30)
            assertNotNull(find(text), "慢慢划一点不该收走")
            swipe(3)
            assertNull(find(text))
        }
    }
}

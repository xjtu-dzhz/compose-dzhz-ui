package io.github.dzhz.ui.page

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.GlassSideBar
import io.github.dzhz.ui.glass.GlassSideBarWidth
import io.github.dzhz.ui.glass.GlassTab
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 竖向玻璃导航：点、拖、换边、让位、避开折痕、退出去再回来。 */
class SideDockTest {
    private val names = listOf("首页", "消息", "工具", "我的")
    private var selected by mutableIntStateOf(0)
    private var right by mutableStateOf(false)
    private var away by mutableStateOf(false)
    private var fold by mutableStateOf<Rect?>(null)
    private val dock = DockState()
    private var built = 0

    private fun scene(count: Int = 4, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        Box(Modifier.fillMaxSize().padding(sideDockInsets(right, GlassSideBarWidth, fold = fold))) {
            val page = remember { "页面${++built}" }
            Text(page, Modifier.align(if (right) Alignment.CenterEnd else Alignment.CenterStart))
        }
        SideDock(away, right, state = dock, fold = fold, perch = { Box(Modifier.align(Alignment.Center).size(20.dp)) }) {
            GlassSideBar(List(count) { i -> GlassTab(i) { Text(names.getOrElse(i) { "第$i" }) } }, selected, { selected = it })
        }
    }, { advance(1200); test() })

    private fun InputScene.drag(from: Offset, to: Offset) {
        touchDown(from)
        for (i in 1..12) touchMove(from + (to - from) * (i / 12f))
        touchUp(to)
        advance(600)
    }

    @Test fun tapAndDragBothSelect() = scene {
        val third = assertNotNull(find("工具"))
        touchDown(third); touchUp(third); advance(600)
        assertEquals(2, selected)
        drag(assertNotNull(find("工具")), assertNotNull(find("首页")))
        assertEquals(0, selected)
    }

    @Test fun switchingSidesKeepsThePage() = scene {
        val left = assertNotNull(dock.restBounds)
        assertEquals(12f, left.left, 1f)
        assertTrue(assertNotNull(find("页面1")).x > left.right)
        right = true
        advance(400)
        val now = assertNotNull(dock.restBounds)
        assertTrue(now.left > left.right)
        assertTrue(assertNotNull(find("页面1")).x < now.left)
        assertEquals(1, built)
    }

    @Test fun leavesSidewaysAndRemembersWhereItWas() = scene {
        val rest = assertNotNull(dock.restBounds)
        away = true
        advance(1500)
        assertNull(find("首页"))
        assertEquals(1f, dock.sunk)
        assertEquals(rest, dock.restBounds)
        away = false
        advance(2500)
        assertNotNull(find("首页"))
        assertEquals(rest, dock.restBounds)
    }

    /** 窗口太矮：格子跟着变矮，每一格都还在、都点得到。 */
    @Test fun shrinksWhenItDoesNotFit() = scene(count = 24) {
        val last = assertNotNull(find("第23"))
        assertTrue(assertNotNull(dock.restBounds).top >= 0f, "伸出了窗口 ${dock.restBounds}")
        touchDown(last); touchUp(last); advance(600)
        assertEquals(23, selected)
    }

    @Test fun staysOnOneSideOfTheFold() {
        val safe = Rect(16f, 24f, 784f, 576f)
        fun pane(fold: Rect?, onRight: Boolean = true) = sideDockPane(safe, fold, 228f, 92f, onRight)
        assertEquals(safe, pane(null))
        assertEquals(safe.copy(left = 408f), pane(Rect(392f, 0f, 408f, 600f)))
        assertEquals(safe.copy(right = 392f), pane(Rect(392f, 0f, 408f, 600f), onRight = false))
        assertEquals(safe.copy(right = 652f), pane(Rect(652f, 0f, 666f, 600f)))
        assertEquals(safe.copy(top = 310f), pane(Rect(0f, 290f, 800f, 310f)))
        assertEquals(safe.copy(bottom = 520f), pane(Rect(0f, 520f, 800f, 540f)))
    }

    /** 栏退出去的时候换了边：回来途中报的已经是新的一边，站在栏边的东西不从屏幕外跳过来。 */
    @Test fun changingSidesWhileAwayIsKnownBeforeItSettles() = scene {
        away = true
        advance(1500)
        right = true
        away = false
        advance(150)
        assertTrue(assertNotNull(dock.restBounds).left > 200f, "还是旧的位置 ${dock.restBounds}")
        advance(2500)
        assertTrue(assertNotNull(dock.restBounds).left > 200f)
    }
}

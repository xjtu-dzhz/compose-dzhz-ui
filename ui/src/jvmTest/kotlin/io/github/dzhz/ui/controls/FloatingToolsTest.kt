package io.github.dzhz.ui.controls

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FloatingToolsTest {
    private val done = mutableListOf<String>()

    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

    private fun InputScene.drag(from: Offset, to: Offset, steps: Int = 15, rest: Int = 8) {
        touchDown(from)
        for (i in 1..steps) touchMove(from + (to - from) * (i / steps.toFloat()))
        repeat(rest) { touchMove(to) }
        touchUp(to)
        advance(700)
    }

    /** 按住滑到另一个再松手选的是后一个，滑出去松手不选，正在做和不能用的点不动。 */
    @Test fun toolsPickWhereTheFingerLifts() = run({
        FloatingTools(
            listOf(
                FloatingTool(SoftIcons.Check.outline, "一") { done += "一" },
                FloatingTool(SoftIcons.Check.outline, "二") { done += "二" },
                FloatingTool(SoftIcons.Check.outline, "三", enabled = false) { done += "三" },
            ),
        )
    }) {
        advance(400)
        val first = Offset(24f, 22f)
        val second = Offset(64f, 22f)
        touchDown(first); touchUp(first); advance(200)
        drag(first, second)
        drag(first, Offset(24f, 300f))
        val third = Offset(104f, 22f)
        touchDown(third); touchUp(third); advance(200)
        assertEquals(listOf("一", "二"), done)
    }

    /** 一条放不下时一起让窄，最后一个仍然看得见、点得到。 */
    @Test fun toolsShareANarrowBar() = run({
        Box(Modifier.width(200.dp)) { FloatingTools(List(8) { i -> FloatingTool(SoftIcons.Check.outline, "$i") { done += "$i" } }) }
    }) {
        advance(400)
        val first = assertNotNull(findNode("0")).boundsInRoot
        val last = assertNotNull(findNode("7")).boundsInRoot
        assertEquals(first.width, last.width, 1.5f)
        touchDown(last.center); touchUp(last.center); advance(200)
        assertEquals(listOf("7"), done)
    }

    /** 放在能横着滚的容器里长度不限，工具照原来的大小排。 */
    @Test fun toolsKeepTheirSizeInAScroller() = run({
        Box(Modifier.width(200.dp).horizontalScroll(rememberScrollState())) { FloatingTools(List(8) { i -> FloatingTool(SoftIcons.Check.outline, "$i") {} }) }
    }) {
        advance(400)
        assertEquals(40f, assertNotNull(findNode("0")).size.width.toFloat(), 0.5f)
    }

    /** Tab 逐个走，回车和空格触发；不能用的跳过。 */
    @Test fun toolsWorkFromTheKeyboard() = run({
        FloatingTools(
            listOf(
                FloatingTool(SoftIcons.Check.outline, "一") { done += "一" },
                FloatingTool(SoftIcons.Check.outline, "二", enabled = false) { done += "二" },
                FloatingTool(SoftIcons.Check.outline, "三") { done += "三" },
            ),
        )
    }) {
        advance(400)
        press(Key.Tab); press(Key.Enter)
        press(Key.Tab); press(Key.Spacebar)
        assertEquals(listOf("一", "三"), done)
    }
}

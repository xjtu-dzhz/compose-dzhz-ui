package io.github.dzhz.ui.controls

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals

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
                FloatingTool(Icons.Default.Check, "一") { done += "一" },
                FloatingTool(Icons.Default.Check, "二") { done += "二" },
                FloatingTool(Icons.Default.Check, "三", enabled = false) { done += "三" },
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
}

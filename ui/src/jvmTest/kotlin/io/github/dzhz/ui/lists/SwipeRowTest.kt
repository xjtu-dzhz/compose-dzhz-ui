package io.github.dzhz.ui.lists

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** 左滑操作：露出按钮、滑到底执行、右滑不管。 */
class SwipeRowTest {
    private val done = mutableListOf<String>()

    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

    private fun InputScene.drag(from: Offset, to: Offset, steps: Int = 15, rest: Int = 8) {
        touchDown(from)
        for (i in 1..steps) touchMove(from + (to - from) * (i / steps.toFloat()))
        repeat(rest) { touchMove(to) }
        touchUp(to)
        advance(700)
    }

    private fun swipe(test: InputScene.() -> Unit) = run({
        val state = rememberSwipeRowsState()
        Column(Modifier.fillMaxWidth()) {
            for (name in listOf("甲", "乙")) SwipeRow(
                listOf(SwipeAction("删除$name", Icons.Default.Delete, danger = true) { done += "删$name" }, SwipeAction("推迟$name", Icons.Default.Schedule) { done += "推$name" }),
                state,
            ) { Box(Modifier.fillMaxWidth().height(80.dp)) { Text(name) } }
        }
    }, test)

    @Test fun shortSwipeShowsButtonsAndOnlyOneRowStaysOpen() = swipe {
        drag(Offset(300f, 40f), Offset(170f, 40f))
        assertNotNull(find("推迟甲"))
        assertEquals(emptyList(), done)
        drag(Offset(300f, 120f), Offset(170f, 120f))
        assertNull(find("推迟甲"))
        val at = assertNotNull(find("推迟乙"))
        touchDown(at); touchUp(at); advance(600)
        assertEquals(listOf("推乙"), done)
        assertNull(find("推迟乙"))
    }

    @Test fun fullSwipeRunsTheFirstAction() = swipe {
        drag(Offset(390f, 40f), Offset(20f, 40f))
        assertEquals(listOf("删甲"), done)
    }

    @Test fun rightSwipeIsLeftAlone() = swipe {
        drag(Offset(60f, 40f), Offset(300f, 40f))
        assertNull(find("推迟甲"))
        assertEquals(emptyList(), done)
    }
}

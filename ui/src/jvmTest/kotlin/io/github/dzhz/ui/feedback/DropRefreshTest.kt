package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class DropRefreshTest {
    private val done = mutableListOf<String>()

    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

    private fun refresh(test: InputScene.() -> Unit) {
        var busy by mutableStateOf(false)
        run({
            DropRefresh(busy, { done += "刷"; busy = true }) { LazyColumn(Modifier.fillMaxSize()) { items(30) { Text("行 $it", Modifier.fillMaxWidth().height(60.dp)) } } }
        }) {
            test()
            busy = false
            advance(1500)
            assertEquals(30f, assertNotNull(find("行 0")).y, 1f)
        }
    }

    @Test fun pullFarEnoughRefreshesOnRelease() = refresh {
        touchDown(Offset(200f, 100f))
        for (i in 1..30) touchMove(Offset(200f, 100f + 10f * i))
        assertEquals(emptyList(), done)
        touchUp(Offset(200f, 400f)); advance(500)
        assertEquals(listOf("刷"), done)
    }

    @Test fun pushingBackCancelsTheRefresh() = refresh {
        touchDown(Offset(200f, 100f))
        for (i in 1..30) touchMove(Offset(200f, 100f + 10f * i))
        for (i in 1..27) touchMove(Offset(200f, 400f - 10f * i))
        touchUp(Offset(200f, 130f)); advance(800)
        assertEquals(emptyList(), done)
    }

    @Test fun pullingAgainAfterBackingOffRefreshesOnceOnRelease() = refresh {
        touchDown(Offset(200f, 100f))
        for (i in 1..30) touchMove(Offset(200f, 100f + 10f * i))
        for (i in 1..27) touchMove(Offset(200f, 400f - 10f * i))
        for (i in 1..27) touchMove(Offset(200f, 130f + 10f * i))
        assertEquals(emptyList(), done)
        touchUp(Offset(200f, 400f))
        advance(500)
        assertEquals(listOf("刷"), done)
    }

    /** 松手了，应用却没真的开始刷新（没网、正忙）：圆钮要收走，还能再拉。 */
    @Test fun letsGoWhenNothingStarts() = run({
        DropRefresh(false, { done += "刷" }) { LazyColumn(Modifier.fillMaxSize()) { items(30) { Text("行 $it", Modifier.fillMaxWidth().height(60.dp)) } } }
    }) {
        repeat(2) {
            touchDown(Offset(200f, 100f))
            for (i in 1..30) touchMove(Offset(200f, 100f + 10f * i))
            touchUp(Offset(200f, 400f)); advance(2500)
            assertEquals(30f, assertNotNull(find("行 0")).y, 1f)
        }
        assertEquals(listOf("刷", "刷"), done)
    }
}

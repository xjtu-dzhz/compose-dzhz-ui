package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class FollowLatestTest {
    private val list = LazyListState()
    private var tall by mutableIntStateOf(300)

    private fun play(test: Stage.() -> Unit) {
        val scene = ImageComposeScene(200, 400, Density(1f)) {
            val follow = rememberFollowLatest(list)
            LazyColumn(Modifier.fillMaxSize(), list) {
                items(9) { Spacer(Modifier.fillMaxWidth().height(100.dp)) }
                item { Spacer(Modifier.fillMaxWidth().height(tall.dp)) }
            }
            tall
            follow.Stick(10)
        }
        try { Stage(scene).test() } finally { scene.close() }
    }

    private inner class Stage(val scene: ImageComposeScene) {
        private var time = 0L
        fun frame(count: Int = 1) = repeat(count) { scene.render(time).close(); time += 16_000_000 }
        fun drag(from: Float, to: Float) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(100f, from), type = PointerType.Touch)
            for (i in 1..10) { scene.sendPointerEvent(PointerEventType.Move, Offset(100f, from + (to - from) * i / 10), type = PointerType.Touch); frame() }
            // 停一下再松手，不带惯性
            repeat(8) { scene.sendPointerEvent(PointerEventType.Move, Offset(100f, to), timeMillis = time / 1_000_000, type = PointerType.Touch); frame() }
            scene.sendPointerEvent(PointerEventType.Release, Offset(100f, to), type = PointerType.Touch)
            frame(40)
        }
    }

    /** 第一帧就在最底下；最后一条变高时，同一帧里跟着。 */
    @Test fun opensAtTheEndAndStaysThere() = play {
        frame()
        assertFalse(list.canScrollForward, "打开时不在最底下")
        repeat(20) { tall += 37; frame(); assertFalse(list.canScrollForward, "长高到 $tall 时没跟上") }
    }

    @Test fun readingAboveIsNotDisturbed() = play {
        frame(3)
        drag(100f, 350f)
        assertTrue(list.canScrollForward)
        val at = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        repeat(10) { tall += 50; frame() }
        assertEquals(at, list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset, "往上看的时候被拽走了")
        repeat(6) { drag(380f, 20f) }
        tall += 80; frame(2)
        assertFalse(list.canScrollForward, "翻回底下没有接着跟")
    }
}

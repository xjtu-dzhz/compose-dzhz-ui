package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.ProvideColors
import io.github.dzhz.ui.controls.Text
import kotlin.test.assertNotNull
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.input.InputProfile
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

/**
 * 刷新期间列表要能滑：数据一直不拉完，先把圆钮推上去，接着就滚列表。
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class DropRefreshScrollTest {
    @Test
    fun pulledRefreshHandsScrollBackWhileStillLoading() = withList(showLoading = true) {
        swipe(fromY = 200f, toY = 700f)
        assertEquals(1, refreshCalls.intValue, "下拉过阈值要发起一次刷新")
        loading.value = true
        advance(1_600)
        swipe(fromY = 700f, toY = 200f)
        assertTrue(loading.value)
        assertTrue(list.firstVisibleItemIndex > 0, "数据还在拉，列表应能上滑")
    }

    @Test
    fun backgroundLoadLeavesScrollFree() = withList(showLoading = true) {
        loading.value = true
        advance(1_600)
        swipe(fromY = 700f, toY = 200f)
        assertTrue(list.firstVisibleItemIndex > 0, "后台加载露出圆钮时也要能滑")
    }

    @Test
    fun backgroundLoadWithoutIndicatorNeverBlocksScroll() = withList(showLoading = false) {
        loading.value = true
        advance(100)
        swipe(fromY = 700f, toY = 200f)
        assertTrue(list.firstVisibleItemIndex > 0, "不露圆钮的后台加载不该拦滑动")
    }

    @Test
    fun pullDuringBackgroundLoadJoinsIt() = withList(showLoading = false) {
        loading.value = true
        advance(100)
        swipe(fromY = 200f, toY = 700f)
        assertEquals(0, refreshCalls.intValue, "已经在拉时下拉不再重复发请求")
    }

    /** 顶栏接着显示时圆钮先收起，数据还在拉。 */
    @Test
    fun tucksAwayWhenTheBarTakesOver() {
        val state = RefreshState(true).apply { shownInBar = true }
        InputScene.run(InputProfile.Touch, { DropRefresh(state, Modifier.fillMaxSize()) { Text("内容") } }) {
            advance(300)
            val pushed = assertNotNull(find("内容")).y
            advance(2_000)
            assertTrue(assertNotNull(find("内容")).y < pushed - 40f, "停一下就该收起")
        }
    }

    private class Fixture(
        val scene: ImageComposeScene,
        val clock: kotlinx.coroutines.test.TestDispatcher,
        val list: LazyListState,
        val loading: androidx.compose.runtime.MutableState<Boolean>,
        val refreshCalls: androidx.compose.runtime.MutableIntState,
    ) {
        private var now = 0L

        fun frame(ms: Long = 16) {
            clock.scheduler.advanceTimeBy(ms)
            now += ms
            scene.render(now * 1_000_000)
            clock.scheduler.runCurrent()
        }

        fun advance(ms: Long) = repeat((ms / 16).toInt()) { frame() }

        fun swipe(fromY: Float, toY: Float) {
            val x = 200f
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, fromY), timeMillis = now, type = PointerType.Touch)
            for (step in 1..20) {
                frame()
                val y = fromY + (toY - fromY) * step / 20
                scene.sendPointerEvent(PointerEventType.Move, Offset(x, y), timeMillis = now, type = PointerType.Touch)
            }
            frame()
            scene.sendPointerEvent(PointerEventType.Release, Offset(x, toY), timeMillis = now, type = PointerType.Touch)
            advance(800)
        }
    }

    private fun withList(showLoading: Boolean, block: Fixture.() -> Unit) {
        val clock = StandardTestDispatcher()
        val list = LazyListState()
        val loading = mutableStateOf(false)
        val refreshCalls = mutableIntStateOf(0)
        val scene = ImageComposeScene(400, 800, Density(1f), coroutineContext = clock) {
            ProvideColors(DzhzColors.Light) {
                DropRefresh(
                    refreshing = loading.value,
                    onRefresh = { refreshCalls.intValue++ },
                    modifier = Modifier.fillMaxSize(),
                    showLoading = showLoading,
                ) {
                    LazyColumn(Modifier.fillMaxSize(), state = list) {
                        items(100) { Text("第 $it 行", Modifier.fillMaxWidth().height(60.dp)) }
                    }
                }
            }
        }
        try {
            Fixture(scene, clock, list, loading, refreshCalls).apply {
                frame()
                block()
            }
        } finally {
            scene.close()
        }
    }
}

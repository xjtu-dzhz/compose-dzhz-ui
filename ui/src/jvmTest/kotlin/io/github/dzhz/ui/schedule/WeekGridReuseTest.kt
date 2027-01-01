package io.github.dzhz.ui.schedule

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

/** 换一周时左栏的空档打开、收起，同一份控件接着用。 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class WeekGridReuseTest {
    private val rows = listOf(480, 540, 610, 670, 840, 900, 970, 1030, 1150, 1210).mapIndexed { i, from -> WeekRow("${i + 1}", from, from + 50) }
    private val days = List(7) { WeekDay("$it") }
    private fun item(key: String, day: Int, from: Int, to: Int) = WeekItem(key, day, from, to, key, Color.Red)

    // 傍晚一直有事，午间从空着变成有事
    private val before = listOf(item("课", 5, 480, 590), item("傍晚", 1, 1090, 1130))
    private val after = before + item("午间", 0, 750, 780)

    @Composable
    private fun Week(items: List<WeekItem>) = WeekGrid(days, rows, items, {}, Modifier.fillMaxSize())

    private fun run(change: () -> Unit, content: @Composable () -> Unit) = SwingUtilities.invokeAndWait {
        var failure: Throwable? = null
        val clock = StandardTestDispatcher()
        val scene = ImageComposeScene(300, 200, Density(1f), coroutineContext = clock + CoroutineExceptionHandler { _, e -> failure = failure ?: e }, content = content)
        var now = 0L
        repeat(8) {
            if (it == 2) change()
            now += 200
            clock.scheduler.advanceTimeBy(200)
            scene.render(now * 1_000_000).close()
            clock.scheduler.runCurrent()
            failure?.let { e -> throw e }
        }
        scene.close()
    }

    @Test
    fun `同一张周表换一周，空档打开时不崩`() {
        var items by mutableStateOf(before)
        run({ items = after }) { Week(items) }
    }

    @Test
    fun `翻页器接着用翻走的那一页，空档打开时不崩`() {
        val weeks = listOf(before, before, after, before, after)
        var page by mutableIntStateOf(0)
        run({ page = 2 }) {
            val pager = rememberPagerState { weeks.size }
            LaunchedEffect(page) { for (p in 0..page) pager.scrollToPage(p) }
            HorizontalPager(pager, Modifier.fillMaxSize()) { Week(weeks[it]) }
        }
    }
}

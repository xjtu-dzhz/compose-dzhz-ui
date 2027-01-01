package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.page.TabPageHost
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TouchChartTest {
    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

    @Test fun focusFadesWithoutRecheckingTheDataOnEveryFrame() {
        val values = List(5) { ChartPoint("点$it", it + 1f) }
        var hashes = 0
        // 入场动画按数据的哈希值区分；焦点动画只改变颜色，不应重新检查入场动画的键。
        val points = object : List<ChartPoint> by values {
            override fun hashCode(): Int {
                hashes++
                return values.hashCode()
            }
        }
        run({ TouchChart("标题", "概要", points, { it.toString() }) }) {
            advance(800)
            val at = Offset(200f, 100f)
            touchDown(at)
            advance(360)
            assertTrue(hashes > 0)
            val first = framePixels()
            hashes = 0
            advance(120)
            assertTrue(!first.contentEquals(framePixels()))
            assertEquals(0, hashes)
            touchUp(at)
        }
    }

    @Test fun curveRebuildsAfterDataSizeColorAndChartTypeChanges() {
        val initial = listOf(ChartPoint("A", 4f), ChartPoint("B", 1f), ChartPoint("C", 8f))
        var data by mutableStateOf(initial)
        var narrow by mutableStateOf(false)
        var bars by mutableStateOf(false)
        run({
            TouchChart("标题", "概要", data, { it.toString() }, Modifier.width(if (narrow) 192.dp else 320.dp),
                bars = bars, color = if (narrow) Color.Red else Color.Blue)
        }) {
            advance(1000)
            val start = framePixels()
            data = listOf(ChartPoint("D", 2f))
            narrow = true
            advance(1000)
            assertTrue(!start.contentEquals(framePixels()))
            bars = true
            advance(100)
            assertNotNull(find("D"))
            data = initial
            bars = false
            narrow = false
            advance(1000)
            assertTrue(start.contentEquals(framePixels()))
        }
    }

    @Test fun chartReadsUnderTheFingerAndLetsGo() = run({
        TouchChart("标题", "概要", List(5) { ChartPoint("点$it", it + 1f) }, { it.toInt().toString() }, Modifier.fillMaxWidth())
    }) {
        val y = 110f
        touchDown(Offset(200f, y))
        advance(500)
        assertNotNull(find("点2"))
        for (i in 1..10) touchMove(Offset(200f + 8f * i, y))
        advance(500)
        assertNotNull(find("点3"))
        touchUp(Offset(280f, y)); advance(600)
        assertNotNull(find("标题"))
        assertNull(find("点3"))
    }

    /** 曲线的头尾两个点贴着两边，按离手指最近的算，不按等分的格子算。 */
    @Test fun curvePicksTheNearestPoint() = run({
        TouchChart("标题", "概要", List(3) { ChartPoint("点$it", it + 1f) }, { it.toInt().toString() }, Modifier.fillMaxWidth())
    }) {
        touchDown(Offset(120f, 110f)); advance(500)
        assertNotNull(find("点1"))
        touchUp(Offset(120f, 110f))
    }

    @Test fun readingTheChartDoesNotTurnThePage() {
        var page by mutableIntStateOf(1)
        run({
            TabPageHost(3, page, { page = it }) {
                TouchChart("标题", "概要", List(5) { i -> ChartPoint("点$i", i + 1f) }, { it.toInt().toString() }, Modifier.fillMaxWidth())
            }
        }) {
            advance(500)
            touchDown(Offset(320f, 110f))
            for (i in 1..20) touchMove(Offset(320f - 14f * i, 110f))
            touchUp(Offset(40f, 110f)); advance(1200)
            assertEquals(1, page)
        }
    }
}

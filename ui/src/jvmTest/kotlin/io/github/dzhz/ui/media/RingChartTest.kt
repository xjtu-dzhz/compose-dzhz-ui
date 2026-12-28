package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RingChartTest {
    /** 划到哪段都会让外面重画、重新给一份数据：手势不能因此断掉，也不能跳回最初按下的那段。 */
    @Test fun `按着划一圈，经过的每一段都轮到`() {
        val seen = mutableStateListOf<Int>()
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                var look by remember { mutableIntStateOf(-1) }
                RingChart(List(4) { RingPart(1f, Color.Red, "$it") }, "四段", size = 200.dp, onPick = {}, onLook = { look = it; seen += it })
                Text("$look")
            }
        }) {
            advance(1300)
            fun at(degrees: Int) = Offset(200f + 88f * cos((degrees - 90) * PI / 180).toFloat(), 400f + 88f * sin((degrees - 90) * PI / 180).toFloat())
            touchDown(at(40))
            for (d in 50..350 step 6) touchMove(at(d))
            touchUp(at(350))
            assertEquals(listOf(0, 1, 2, 3, -1), seen.toList())
        }
    }

    /** 小段两头的圆角不能伸到旁边那一段里去。 */
    @Test fun `很小的一段不压住旁边的段`() = InputScene.run(InputProfile.Touch, {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            RingChart(listOf(RingPart(49f, Color.Red), RingPart(2f, Color.Blue), RingPart(49f, Color.Red)), "三段", size = 300.dp)
        }
    }) {
        advance(1300)
        val pixels = framePixels()
        // 环心线半径 133；蓝色那段占 7.2 度，在正下方
        val blue = (0 until 3600).filter {
            val a = (it / 10.0 - 90) * PI / 180
            val at = ((400 + 133 * sin(a)).toInt() * 400 + (200 + 133 * cos(a)).toInt()) * 4
            (pixels[at].toInt() and 255) > 200 && (pixels[at + 2].toInt() and 255) < 60
        }
        assertTrue(blue.isNotEmpty(), "看不见小段")
        assertTrue(blue.first() >= 1760 && blue.last() <= 1840, "小段从 ${blue.first() / 10.0} 画到了 ${blue.last() / 10.0} 度")
    }

    @Test fun `给了总数时中间写的是各段之和`() = InputScene.run(InputProfile.Touch, {
        Box(Modifier.fillMaxSize(), Alignment.Center) { RingChart(listOf(RingPart(72f, Color.Red)), "进度", total = 100f, format = { "${it.toInt()}" }) }
    }) {
        advance(1300)
        assertNotNull(find("72"))
        assertNull(find("100"))
    }
}

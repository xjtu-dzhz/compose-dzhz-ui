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
}

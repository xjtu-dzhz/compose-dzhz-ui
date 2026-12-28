package io.github.dzhz.ui.media

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertTrue

class MiniBarsTest {
    /** 矮的一排里，0、小数和大数也要一眼分得出高低。 */
    @Test fun barsGrowWithTheirValue() = InputScene.run(InputProfile.Touch, {
        MiniBars(listOf(0f, 5f, 39f, 90f).map { MiniBar(listOf(it to Color.Red)) }, 100f, height = 36.dp)
    }) {
        advance(1200)
        val pixels = framePixels()
        // 四根各占 100 宽，数正中那一列里红的有几个；0 是灰底，一个也没有
        val tall = (0..3).map { bar -> (0 until 36).count { y -> ((y * 400 + bar * 100 + 50) * 4).let { (pixels[it + 2].toInt() and 255) - (pixels[it + 1].toInt() and 255) > 60 } } }
        assertTrue(tall[0] == 0 && tall.zipWithNext().all { (a, b) -> a < b }, "$tall")
    }
}

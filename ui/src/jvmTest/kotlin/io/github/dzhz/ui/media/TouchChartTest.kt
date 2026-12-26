package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TouchChartTest {
    private fun run(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, content, test)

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
}

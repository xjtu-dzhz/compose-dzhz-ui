package io.github.dzhz.ui.surface

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** 一万多像素高的卡片和气泡，滚到最底下仍要点得中里面的按钮。 */
class TallShapeInputTest {
    private fun tapsAtBottom(shape: androidx.compose.ui.graphics.Shape): Int {
        var taps = 0
        val scroll = ScrollState(20_000)
        InputScene.run(InputProfile.Touch, {
            Column(Modifier.verticalScroll(scroll)) {
                Column(Modifier.clip(shape)) {
                    Spacer(Modifier.height(12_000.dp))
                    Box(Modifier.size(200.dp, 60.dp).semantics { contentDescription = "底部按钮" }.clickable { taps++ })
                    Spacer(Modifier.height(100.dp))
                }
            }
        }) {
            val at = assertNotNull(find("底部按钮"))
            touchDown(at)
            touchUp(at)
            advance(200)
        }
        return taps
    }

    @Test fun cardTakesTouchesAtTheBottom() = assertEquals(1, tapsAtBottom(ContinuousRoundedShape(24.dp)))

    @Test fun bubbleTakesTouchesAtTheBottom() = assertEquals(1, tapsAtBottom(BubbleShape(20.dp, BubbleTail.TopStart)))
}

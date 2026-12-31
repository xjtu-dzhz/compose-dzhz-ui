package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HoverTipTest {
    @Test fun pressingBeforeTheDelayCancelsTheTipUntilReentry() = InputScene.run(InputProfile.Pointer, {
        HoverTip("说明") { Box(Modifier.size(80.dp)) }
    }) {
        val button = Offset(40f, 40f)
        hover(button)
        assertNull(find("说明"))
        click(button); advance(700)
        assertNull(find("说明"))
        hover(Offset(250f, 200f)); hover(button); advance(400)
        assertNotNull(find("说明"))
        touchDown(button); touchUp(button); advance(700)
        assertNull(find("说明"))
    }
}

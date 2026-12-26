package io.github.dzhz.ui.fields

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.controls.hsvComponents
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ColorFieldTest {
    /** 纯黑没有色相。拖到最底下再拖回来，得还是原来那种颜色；外面把颜色原样传回来也不能冲掉。 */
    @Test fun hueSurvivesDraggingThroughBlack() {
        var color by mutableStateOf(Color(0xFF3482FF))
        val hue = color.hsvComponents().first
        InputScene.run(InputProfile.Touch, { ColorField(color, { color = it }, Modifier.fillMaxWidth(), swatches = emptyList()) }) {
            advance(100)
            // 圆点 26 + 间隔 16 = 42 起是方块，高 176
            touchDown(Offset(390f, 60f))
            touchMove(Offset(390f, 400f))
            advance(50)
            assertEquals(0f, color.hsvComponents().third, "拖出底边就是纯黑")
            touchMove(Offset(400f, 42f))
            touchUp(Offset(400f, 42f))
            advance(100)
            val (h, s, v) = color.hsvComponents()
            assertEquals(hue, h, 1.5f)
            assertTrue(s > 0.97f && v > 0.97f)
            assertEquals(1f, color.alpha)
        }
    }
}

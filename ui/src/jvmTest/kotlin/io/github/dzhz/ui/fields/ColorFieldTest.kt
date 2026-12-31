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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ColorFieldTest {
    /** 纯黑没有色相。拖到最底下再拖回来，得还是原来那种颜色；外面把颜色原样传回来也不能冲掉。 */
    @Test fun hueSurvivesDraggingThroughBlack() {
        var color by mutableStateOf(Color(0xFF3482FF))
        val hue = color.hsvComponents().first
        InputScene.run(InputProfile.Touch, { ColorField(color, { color = it }, Modifier.fillMaxWidth(), swatches = emptyList(), hex = false) }) {
            advance(100)
            // 最上面就是方块，高 176
            touchDown(Offset(390f, 18f))
            touchMove(Offset(390f, 400f))
            advance(50)
            assertEquals(0f, color.hsvComponents().third, "拖出底边就是纯黑")
            touchMove(Offset(400f, 0f))
            touchUp(Offset(400f, 0f))
            advance(100)
            val (h, s, v) = color.hsvComponents()
            assertEquals(hue, h, 1.5f)
            assertTrue(s > 0.97f && v > 0.97f)
            assertEquals(1f, color.alpha)
        }
    }

    /** 输到一半认不出来时颜色不动、字也不动；打全了才换，换成的就是打的那个；没打完就离开，写回现在的颜色。 */
    @Test fun unfinishedHexKeepsTheLastColor() {
        val before = Color(0xFF3482FF)
        var color by mutableStateOf(before)
        InputScene.run(InputProfile.Touch, { ColorField(color, { color = it }, Modifier.fillMaxWidth()) }) {
            assertEquals("#3482FF", fieldText)
            type("#1565")
            assertEquals(before, color)
            assertEquals("#1565", fieldText)
            type("1565c0")
            assertEquals(Color(0xFF1565C0), color)
            assertEquals("1565c0", fieldText)
            type("#15")
            imeDone()
            assertEquals(Color(0xFF1565C0), color)
            assertEquals("#1565C0", fieldText)
        }
    }

    /** 六位色值打到三位时正好像 `#RGB`，这时换了颜色，停在半路点确定就会存进一个没选过的颜色。三位的等输入完成才认。 */
    @Test fun shortHexWaitsUntilTypingEnds() {
        val before = Color(0xFF3482FF)
        var color by mutableStateOf(before)
        InputScene.run(InputProfile.Touch, { ColorField(color, { color = it }, Modifier.fillMaxWidth()) }) {
            type("#15A")
            assertEquals(before, color)
            type("#15A3F")
            assertEquals(before, color)
            imeDone()
            assertEquals(before, color)
            assertEquals("#3482FF", fieldText)
            type("#abc")
            imeDone()
            assertEquals(Color(0xFFAABBCC), color)
            assertEquals("#AABBCC", fieldText)
        }
    }

    /** 正在打字时外面换了颜色（切到另一档、点了恢复默认），框里跟着换。 */
    @Test fun colorFromOutsideReplacesUnfinishedHex() {
        var color by mutableStateOf(Color(0xFF3482FF))
        InputScene.run(InputProfile.Touch, { ColorField(color, { color = it }, Modifier.fillMaxWidth()) }) {
            type("#15")
            color = Color(0xFFF0484B)
            advance(100)
            assertEquals("#F0484B", fieldText)
        }
    }

    @Test fun hexIsReadStrictly() {
        for (good in listOf("#AABBCC", "aabbcc", " #abc ")) assertEquals(Color(0xFFAABBCC), colorOf(good), good)
        for (bad in listOf("", "#", "#12345", "#1234567", "#GGGGGG", "+abcde", "-12345")) assertNull(colorOf(bad), bad)
    }
}

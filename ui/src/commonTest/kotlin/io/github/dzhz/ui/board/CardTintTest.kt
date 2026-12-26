package io.github.dzhz.ui.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.DzhzColors
import kotlin.test.Test
import kotlin.test.assertTrue

/** 卡面底色加深以后，说明文字在最浓的一角也要看得清。 */
class CardTintTest {
    @Test
    fun notesStayReadableOnTheDeepestCorner() {
        val colors = DzhzColors.Light
        for (hue in Brights.all) {
            val ground = hue.copy(alpha = cardTintSpec(dark = false, glass = false).tintBottomAlpha).compositeOver(colors.card)
            val text = colors.muted.compositeOver(ground)
            assertTrue(contrast(text, ground) >= 4.5f, "$hue 上的说明只有 ${contrast(text, ground)}")
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}

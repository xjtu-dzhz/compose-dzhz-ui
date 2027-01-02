package io.github.dzhz.ui.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.contrast
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardTintTest {
    @Test fun lightFacesKeepSmallTextReadable() = checkFaces(DzhzColors.Light, dark = false)

    @Test fun darkFacesKeepSmallTextReadable() = checkFaces(DzhzColors.Dark, dark = true)

    /** 字压在整条渐变上都读得清，压着淡图标也一样。 */
    private fun checkFaces(colors: DzhzColors, dark: Boolean) {
        val base = cardFill(dark).compositeOver(colors.page)
        val toward = if (dark) Color.White else Color.Black
        for (hue in Brights.all + listOf(Color.Black, Color.White)) {
            val face = CardColors.of(hue)
            val tint = face.tint(dark)
            val spec = cardTintSpec(tint, dark, glass = false)
            val deepest = cardGround(base, tint, dark)
            val label = readableCardText(face.label(dark), deepest, fillAlpha = EntryBadgeAlpha, toward = toward)
            val ink = readableCardText(colors.ink, deepest, fillAlpha = DetailFillAlpha, toward = toward)
            val muted = readableCardText(colors.muted, ink.copy(alpha = DetailFillAlpha).compositeOver(deepest), toward = toward)
            for (step in 0..10) {
                val alpha = spec.tintTopAlpha + (spec.tintBottomAlpha - spec.tintTopAlpha) * step / 10f
                val ground = tint.copy(alpha = alpha).compositeOver(base)
                for (bg in listOf(ground, tint.copy(alpha = QuietMarkAlpha).compositeOver(ground))) {
                    checkText(ink, bg)
                    checkText(muted, bg)
                    val detail = ink.copy(alpha = DetailFillAlpha).compositeOver(bg)
                    checkText(ink, detail)
                    checkText(muted, detail)
                    checkText(label, bg)
                    checkText(label, label.copy(alpha = EntryBadgeAlpha).compositeOver(bg))
                    checkText(readableCardText(tint, deepest, toward = toward), bg)
                    checkText(readableCardText(colors.danger, deepest, toward = toward), bg)
                }
            }
        }
    }

    @Test fun detailInkAccountsForItsOwnFillAtTheContrastThreshold() {
        val ground = Color(235, 235, 235)
        val original = Color(105, 105, 105)
        fun detail(ink: Color) = ink.copy(alpha = DetailFillAlpha).compositeOver(ground)
        assertTrue(contrast(original, ground) >= 4.55f)
        assertTrue(contrast(original, detail(original)) < 4.5f)

        val ink = readableCardText(original, ground, fillAlpha = DetailFillAlpha)
        assertTrue(contrast(ink, ground) >= 4.55f)
        assertTrue(contrast(ink, detail(ink)) >= 4.55f)
        val safe = Color(102, 102, 102)
        assertEquals(safe, readableCardText(safe, ground, fillAlpha = DetailFillAlpha))
    }

    private fun checkText(text: Color, background: Color) {
        val ratio = contrast(text.compositeOver(background), background)
        assertTrue(ratio >= 4.5f, "$text on $background: $ratio")
    }
}

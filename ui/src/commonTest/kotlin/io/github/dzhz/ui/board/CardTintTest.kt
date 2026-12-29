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
    @Test fun lightFacesKeepSmallTextReadableAcrossTheGradient() {
        val colors = DzhzColors.Light
        val spec = cardTintSpec(dark = false, glass = false)
        val base = LightCardFill.compositeOver(colors.page)
        for (hue in Brights.all + listOf(Color.Black, Color.White)) {
            val face = CardColors.of(hue)
            val deepest = lightCardGround(colors.page, hue)
            val label = readableCardText(face.label, deepest, fillAlpha = EntryBadgeAlpha)
            val ink = readableCardText(colors.ink, deepest, fillAlpha = DetailFillAlpha)
            val muted = readableCardText(colors.muted, ink.copy(alpha = DetailFillAlpha).compositeOver(deepest))
            for (step in 0..10) {
                val alpha = spec.tintTopAlpha + (spec.tintBottomAlpha - spec.tintTopAlpha) * step / 10f
                val ground = hue.copy(alpha = alpha).compositeOver(base)
                for (bg in listOf(ground, hue.copy(alpha = spec.watermarkAlpha).compositeOver(ground))) {
                    checkText(ink, bg)
                    checkText(muted, bg)
                    val detail = ink.copy(alpha = DetailFillAlpha).compositeOver(bg)
                    checkText(ink, detail)
                    checkText(muted, detail)
                    checkText(label, bg)
                    checkText(label, label.copy(alpha = EntryBadgeAlpha).compositeOver(bg))
                    checkText(readableCardText(face.light, deepest), bg)
                    checkText(readableCardText(colors.danger, deepest), bg)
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

    @Test fun onlyLightSolidFacesGetTheStrongerTint() {
        val light = cardTintSpec(false, false)
        assertTrue(light.tintTopAlpha > 0.14f && light.tintBottomAlpha > 0.28f)
        assertEquals(CardTintSpec(0.08f, 0.18f, 0.40f), cardTintSpec(true, false))
        assertEquals(CardTintSpec(0.14f, 0.38f, 0.46f, true), cardTintSpec(false, true))
        assertEquals(CardTintSpec(0.09f, 0.20f, 0.42f), cardTintSpec(true, true))
    }
}

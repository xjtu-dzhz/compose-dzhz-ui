package io.github.dzhz.ui.controls

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.contrast
import kotlin.test.Test
import kotlin.test.assertTrue

class TagTintTest {
    /** 淡底标签放在页面上、卡片上，深浅两套主题里字都要看得清。 */
    @Test fun tintedTextStaysReadableOnPageAndCard() {
        for (dark in listOf(false, true)) {
            val scheme = DzhzColors.of(dark)
            for (hue in Brights.all + listOf(scheme.accent, scheme.danger, Color.Black, Color.White)) {
                val ink = tagTint(hue, scheme, dark)
                for (ground in listOf(scheme.page, scheme.card)) {
                    val ratio = contrast(ink, ink.copy(alpha = TagTintAlpha).compositeOver(ground))
                    assertTrue(ratio >= 4.5f, "$hue 深色=$dark：$ratio")
                }
            }
        }
    }
}

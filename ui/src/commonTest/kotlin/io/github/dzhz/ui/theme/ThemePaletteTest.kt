package io.github.dzhz.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemePaletteTest {
    /** 灰块放在页面底上要看得出来：和页面底、白卡片都差出一级，上面的字也够清楚。 */
    @Test
    fun lightGraysStandOutFromThePage() {
        val colors = DzhzColors.Light
        for (gray in listOf(colors.fill, colors.fillStrong)) {
            for (ground in listOf(colors.page, colors.card)) {
                assertTrue((ground.green - gray.green) * 255f >= 11f, "$gray 在 $ground 上看不出来")
            }
        }
        assertContrast(colors.ink, colors.fill)
    }

    /** 从壁纸或自选色推出来的整套也要看得清，自选的颜色一个数都不能变。 */
    @Test
    fun seededColorsStayReadable() {
        for (seed in listOf(Color(0xFF8B0000), Color.Black, Color(0xFFFFE066), Color(0xFF3E9B4F))) for (dark in listOf(false, true)) {
            val colors = DzhzColors.fromSeed(seed, dark)
            for (ground in listOf(colors.page, colors.card, colors.sheet)) {
                assertContrast(colors.ink, ground)
                assertContrast(colors.muted, ground)
            }
            assertContrast(colors.onAccent, colors.accent)
            val own = colors.withAccent(seed, dark)
            assertEquals(seed, own.accent)
            assertContrast(own.onAccent, own.accent)
        }
    }

    @Test
    fun semanticForegroundsHaveReadableContrastOnPagesAndBadges() {
        for (dark in listOf(false, true)) {
            val colors = SemanticColors.forTheme(dark)
            for (role in listOf(colors.success, colors.warning, colors.danger, colors.info)) {
                assertContrast(role.foreground, role.container)
                for (surface in surfaces(dark)) assertContrast(role.foreground, surface)
            }
        }
    }

    private fun surfaces(dark: Boolean): List<Color> =
        if (dark) listOf(Color(0xFF121212), Color(0xFF1C1C1E), Color(0xFF242424))
        else listOf(Color(0xFFF0F1F2), Color.White)

    private fun assertContrast(foreground: Color, background: Color) {
        val fg = foreground.luminance()
        val bg = background.luminance()
        val ratio = (maxOf(fg, bg) + 0.05f) / (minOf(fg, bg) + 0.05f)
        assertTrue(ratio >= 4.5f, "Contrast $ratio for $foreground on $background")
    }
}

package io.github.dzhz.ui.surface

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 卡片和面板底、按钮和卡片、可点可填的一格和它所在的底，深浅都要差出看得见的一级。 */
@OptIn(ExperimentalComposeUiApi::class)
class OnSheetTest {
    private class Seen(val sheet: Color, val card: Color, val button: Color)

    private fun colors(mode: String, nested: Boolean = false): Seen {
        var seen: Seen? = null
        val read: @androidx.compose.runtime.Composable () -> Unit = {
            seen = Seen(LayerColors.sheet, LayerColors.card, LayerColors.button)
        }
        ImageComposeScene(100, 100, Density(1f)) {
            DzhzTheme(dark = mode == "dark") { OnSheet { if (nested) OnSheet(read) else read() } }
        }.apply { render(0L); close() }
        return seen!!
    }

    private fun apart(a: Color, b: Color) = abs(a.green - b.green) * 255f

    @Test fun layersStayApart() {
        for (mode in listOf("light", "dark")) {
            val c = colors(mode)
            assertTrue(apart(c.card, c.sheet) >= 11f, "$mode 卡片和面板底分不开：${c.card} ${c.sheet}")
            assertTrue(apart(c.button, c.sheet) >= 11f, "$mode 按钮和面板底分不开")
            assertTrue(apart(c.button, c.card) >= 11f, "$mode 按钮和卡片分不开")
        }
    }

    /** 输入框、选项条放在哪里都要看得出边界。 */
    @Test fun cellsStandOutWhereverTheyArePlaced() {
        for (mode in listOf("light", "dark")) {
            val seen = mutableMapOf<String, Pair<Color, Color>>()
            ImageComposeScene(100, 100, Density(1f)) {
                DzhzTheme(dark = mode == "dark") {
                    val page = DzhzTheme.colors.page
                    seen["页面"] = LayerColors.cell to page
                    SolidCard { seen["卡片"] = LayerColors.cell to LayerColors.card }
                    SolidCard(color = page) { seen["页面色的卡片"] = LayerColors.cell to page }
                    SolidCard {
                        OnSheet {
                            seen["从卡片里弹出的面板"] = LayerColors.cell to LayerColors.sheet
                            SolidCard { seen["面板里的卡片"] = LayerColors.cell to LayerColors.card }
                        }
                    }
                }
            }.apply { render(0L); close() }
            assertEquals(5, seen.size)
            seen.forEach { (where, colors) -> assertTrue(apart(colors.first, colors.second) >= 11f, "$mode 放在$where：${colors.first} ${colors.second}") }
        }
    }

    @Test fun nestedDialogIsNotLiftedTwice() = assertEquals(colors("dark").card, colors("dark", nested = true).card)
}

package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.window.PopupProperties
import io.github.dzhz.ui.controls.LocalTextDecorator
import io.github.dzhz.ui.controls.PendingDecorator
import io.github.dzhz.ui.controls.TextDecorator
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.overlay.OverlayHost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GlassSubMenuWidthTest {
    @Test fun firstOpenMeasuresChildrenAndReopenUsesCurrentLabelsAndFontScale() {
        var open by mutableStateOf(false)
        var label by mutableStateOf("x")
        var fontScale by mutableStateOf(1f)
        var reads = 0
        var width = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                val text = label
                // 直接进二级菜单，跳过外层 Menu 对条目层数的校验，只数面板对二级项的读取。
                val children = object : AbstractList<GlassMenuItem<Int>>() {
                    override val size = 12
                    override fun get(index: Int): GlassMenuItem<Int> {
                        reads++
                        return GlassMenuItem(index, text)
                    }
                }
                CompositionLocalProvider(
                    LocalGlassMenuStyle provides GlassMenuDefaults.style(),
                    LocalDensity provides Density(1f, fontScale),
                ) {
                    GlassMenuWithSubMenu(
                        expanded = open, onDismissRequest = { open = false },
                        items = listOf(GlassMenuItem(0, "More", children = children)), onItemClick = {},
                        modifier = Modifier.onSizeChanged { width = it.width }, offset = DpOffset.Zero,
                        properties = PopupProperties(), anchor = null, headerText = null,
                        headerTextAlign = TextAlign.Center, themeTintEnabled = false,
                    )
                }
            }
        }) {
            assertEquals(0, reads)
            open = true
            advance(800)
            assertTrue(reads >= 12)
            val narrow = width
            assertTrue(narrow > 0)
            open = false
            advance(1000)
            label = "WWWWWWWWW"
            frame()
            open = true
            advance(800)
            val wide = width
            assertTrue(wide > narrow, "内容变长后宽度 $narrow → $wide")
            fontScale = 1.5f
            advance(200)
            assertTrue(width > wide, "放大字号后宽度 $wide → $width")
        }
    }

    @Test fun widthIncludesTextDecoration() {
        var decorator by mutableStateOf<TextDecorator?>(null)
        var width = 0
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                OverlayHost {
                    CompositionLocalProvider(LocalGlassMenuStyle provides GlassMenuDefaults.style()) {
                        GlassMenuWithSubMenu(
                            expanded = true, onDismissRequest = {},
                            items = listOf(GlassMenuItem(0, "More", children = listOf(GlassMenuItem(1, "Sort(?)")))), onItemClick = {},
                            modifier = Modifier.onSizeChanged { width = it.width }, offset = DpOffset.Zero,
                            properties = PopupProperties(), anchor = null, headerText = null,
                            headerTextAlign = TextAlign.Center, themeTintEnabled = false,
                        )
                    }
                }
            }
        }) {
            advance(800)
            val plain = width
            decorator = PendingDecorator()
            advance(800)
            assertTrue(width > plain, "加上装饰后宽度 $plain → $width")
        }
    }
}

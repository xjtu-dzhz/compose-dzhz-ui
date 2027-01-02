package io.github.dzhz.ui.overlay

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

/** 面板的底从元素那块底的颜色接过来。 */
class PanelColorTest {
    @Test fun startsFromASolidContainer() {
        assertEquals(Color.Red, panelColor(Color.Red, Color.White, cover = 1f, blend = 0f))
        assertEquals(Color.White, panelColor(Color.Red, Color.White, cover = 1f, blend = 1f))
    }

    @Test fun fadesOverATransparentContainer() {
        assertEquals(0f, panelColor(Color.Transparent, Color.White, cover = 1f, blend = 0f).alpha)
        // 半途仍是面板自己的颜色，不发灰
        assertEquals(Color.White.copy(alpha = 0.5f), panelColor(Color.Transparent, Color.White, cover = 1f, blend = 0.5f))
    }

    @Test fun usesItsOwnColorWhenTheContainerIsUnknown() {
        assertEquals(Color.White, panelColor(Color.Unspecified, Color.White, cover = 1f, blend = 0f))
    }
}

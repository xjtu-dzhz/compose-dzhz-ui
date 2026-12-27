package io.github.dzhz.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class FillIconTest {
    /** 白底上画一个图标，取 24 见方画布上这几个点的颜色。 */
    private fun colorsAt(icon: SoftIcon, on: Boolean, vararg at: Pair<Float, Float>): List<Color> {
        val scene = ImageComposeScene(240, 240, Density(10f)) {
            DzhzTheme(dark = false) { Box(Modifier.fillMaxSize().background(Color.White)) { FillIcon(icon, on, null, tint = Color.Red) } }
        }
        try {
            val pixels = scene.render(0).use { it.toComposeImageBitmap().toPixelMap() }
            return at.map { (x, y) -> pixels[(x * 10).toInt(), (y * 10).toInt()] }
        } finally { scene.close() }
    }

    /** 说明：圆里填满，中间的 i 镂空，露出的是页面的底色。 */
    @Test fun linesInsideTheBodyAreCutOut() {
        assertEquals(listOf(Color.Red, Color.White), colorsAt(SoftIcons.Info, true, 7f to 12f, 12f to 13.5f))
        assertEquals(Color.White, colorsAt(SoftIcons.Info, false, 7f to 12f).single())
        // 洗衣机里的水是另外一块，也要镂空
        assertEquals(Color.White, colorsAt(SoftIcons.Washer, true, 12f to 15.2f).single())
    }

    /** 杯子上的热气在身子外面，选中了还在。 */
    @Test fun linesOutsideTheBodyStay() = assertEquals(Color.Red, colorsAt(SoftIcons.Cup, true, 8.4f to 5.1f).single())

    /** 锁梁搭在锁身上，相接的地方不留缺口。 */
    @Test fun noNotchWhereALineMeetsTheBody() = assertEquals(Color.Red, colorsAt(SoftIcons.Lock, true, 8f to 10.9f).single())

    /** 加号没有身子可填，选中时变粗。 */
    @Test fun lineOnlyIconsGetBolder() {
        val beside = 8f to 13.1f
        assertEquals(Color.White, colorsAt(SoftIcons.Add, false, beside).single())
        assertEquals(Color.Red, colorsAt(SoftIcons.Add, true, beside).single())
    }

    /** 没选中时那颗藏在碗里，只露出碗沿以上的一半。 */
    @Test fun whatIsBehindStaysHidden() = assertEquals(listOf(Color.Red, Color.White), colorsAt(SoftIcons.Meal, false, 9f to 10.5f, 9f to 13.85f))

    /** 靠背和坐垫填满后中间留一条缝，不糊成一块。 */
    @Test fun stackedPartsKeepAGap() = assertEquals(listOf(Color.Red, Color.White, Color.Red), colorsAt(SoftIcons.Seat, true, 12f to 8f, 12f to 12f, 12f to 16f))
}

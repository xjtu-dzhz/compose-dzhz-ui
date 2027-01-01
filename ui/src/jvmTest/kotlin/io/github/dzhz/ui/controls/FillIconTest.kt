package io.github.dzhz.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

@OptIn(ExperimentalComposeUiApi::class)
class FillIconTest {
    @Test fun staticVariantsShareOnlyTheMatchingPathData() {
        val body = "M4 4H20V20H4Z"
        val line = "M8 12H16"
        fun path(icon: ImageVector, index: Int): VectorPath {
            var part = icon.root
            while (part[0] is VectorGroup) part = part[0] as VectorGroup
            return part[index] as VectorPath
        }
        val icon = SoftIcon("sample", body, line)
        val outline = path(icon.outline, 0).pathData
        assertSame(outline, path(icon.duo, 0).pathData)
        assertSame(outline, path(icon.duo, 1).pathData)
        assertSame(outline, path(icon.solid, 0).pathData)
        assertSame(path(icon.outline, 1).pathData, path(icon.duo, 2).pathData)
        assertEquals(0.24f, path(icon.duo, 0).fillAlpha)
        assertEquals(1f, path(icon.solid, 0).fillAlpha)

        val split = SoftIcon("sample", listOf(IconPart(body, line, fill = "M6 6H18V18H6Z")))
        assertNotSame(path(split.duo, 0).pathData, path(split.duo, 1).pathData)
        assertSame(path(split.duo, 0).pathData, path(split.solid, 0).pathData)
    }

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

    /** 支架搭在白板底边上，相接的地方不留缺口。 */
    @Test fun noNotchWhereALineMeetsTheBody() = assertEquals(Color.Red, colorsAt(SoftIcons.Board, true, 8.8f to 15f).single())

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

    /** 点一下以后把动作做完，停下来和一开始就选中的一模一样；转、翻、穿出去、重描、压扁都算上。 */
    @Test fun everyMoveEndsAtTheSelectedPicture() {
        for (icon in listOf(SoftIcons.Ball, SoftIcons.Coin, SoftIcons.Send, SoftIcons.Check, SoftIcons.Eye, SoftIcons.Battery, SoftIcons.Route, SoftIcons.Phone)) {
            var on by mutableStateOf(false)
            val scene = ImageComposeScene(96, 96, Density(4f)) {
                DzhzTheme(dark = false) { Box(Modifier.fillMaxSize().background(Color.White)) { FillIcon(icon, on, null, tint = Color.Red) } }
            }
            val still = ImageComposeScene(96, 96, Density(4f)) {
                DzhzTheme(dark = false) { Box(Modifier.fillMaxSize().background(Color.White)) { FillIcon(icon, true, null, tint = Color.Red) } }
            }
            try {
                scene.render(0).close()
                on = true
                for (frame in 1..90) scene.render(frame * 16_000_000L).close()
                val ended = scene.render(91 * 16_000_000L).use { it.toComposeImageBitmap().toPixelMap() }
                val selected = still.render(0).use { it.toComposeImageBitmap().toPixelMap() }
                for (x in 0 until 96) for (y in 0 until 96) assertEquals(selected[x, y], ended[x, y], "$x, $y")
            } finally {
                scene.close()
                still.close()
            }
        }
    }
}

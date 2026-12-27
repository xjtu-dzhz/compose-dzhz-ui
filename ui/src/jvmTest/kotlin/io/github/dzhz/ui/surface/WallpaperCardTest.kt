package io.github.dzhz.ui.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.background.LocalPageWallpaper
import io.github.dzhz.ui.background.LocalWallpaperFrost
import io.github.dzhz.ui.background.PageWallpaper
import io.github.dzhz.ui.glass.base.recordGlass
import io.github.dzhz.ui.glass.base.rememberGlassLayer
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.skin.SkinWallpaper
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.contrast
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class WallpaperCardTest {
    private val own = PageWallpaper("test", 0)
    private val system = own.copy(system = true)
    private val skin = own.copy(skin = SkinWallpaper(listOf(Color.White, Color.Black)))

    /** 中间那个像素的底色，和卡片里次要文字的颜色。 */
    private fun draw(wallpaper: PageWallpaper?, behind: Color, dark: Boolean, reduced: Boolean = false, hue: Color = Color.Unspecified): Pair<Color, Color> {
        var ink = Color.Unspecified
        val scene = ImageComposeScene(200, 100, Density(1f)) {
            DzhzTheme(dark = dark) {
                CompositionLocalProvider(LocalPageWallpaper provides wallpaper, LocalReducedEffects provides reduced) {
                    Box(Modifier.fillMaxSize().background(behind)) { WallpaperCard(Modifier.fillMaxSize(), hue) { ink = DzhzTheme.colors.muted } }
                }
            }
        }
        try {
            return scene.render(0).use { it.toComposeImageBitmap().toPixelMap()[100, 50] } to ink
        } finally { scene.close() }
    }

    /** 没有壁纸、或背景是主题自带的，就是一张实底卡，后面是什么都不影响。 */
    @Test fun solidWithoutAUserWallpaper() {
        for (wallpaper in listOf(null, skin)) assertEquals(draw(wallpaper, Color.Black, false).first, draw(wallpaper, Color.White, false).first)
    }

    /** 垫着壁纸时要透出来：同一张卡，后面的图换了颜色，卡片也跟着变。 */
    @Test fun showsTheWallpaperBehind() {
        fun draw(picture: Color): Color {
            val scene = ImageComposeScene(200, 100, Density(1f)) {
                DzhzTheme(dark = false) {
                    val layer = rememberGlassLayer()
                    Box(Modifier.fillMaxSize().recordGlass(layer).background(picture))
                    CompositionLocalProvider(LocalPageWallpaper provides own, LocalWallpaperFrost provides layer) { WallpaperCard(Modifier.fillMaxSize(), Color.Gray) {} }
                }
            }
            try {
                scene.render(0).close()
                return scene.render(16_000_000).use { it.toComposeImageBitmap().toPixelMap()[100, 50] }
            } finally { scene.close() }
        }
        val red = draw(Color.Red)
        val blue = draw(Color.Blue)
        assertTrue(red.red - blue.red > 0.15f && blue.blue - red.blue > 0.15f, "没有透出壁纸：$red / $blue")
    }

    /** 采不到样时，压在最不利的图上字也要看得清。 */
    @Test fun textStaysReadableWhenNothingCanBeSampled() {
        for (dark in listOf(false, true)) for (wallpaper in listOf(own, system)) for (reduced in listOf(false, true)) {
            // 系统壁纸加简化光效是不透明的实底，和壁纸无关
            if (wallpaper.system && reduced) continue
            val worst = if (dark) Color.White else Color.Black
            val (fill, ink) = draw(wallpaper, worst, dark, reduced, hue = worst)
            val ratio = contrast(ink.compositeOver(fill), fill)
            assertTrue(ratio >= 4.5f, "dark=$dark system=${wallpaper.system} reduced=$reduced：$ratio")
        }
    }
}

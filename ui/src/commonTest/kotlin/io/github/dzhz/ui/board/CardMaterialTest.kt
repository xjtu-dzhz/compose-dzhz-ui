package io.github.dzhz.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals

class CardMaterialTest {

    @Test
    fun defaultBackgroundUsesSolidWhite() {
        assertEquals(CardMaterial.Solid, cardMaterial(hasWallpaper = false, wallpaperHasDetail = false, refraction = true))
        assertEquals(CardMaterial.Solid, cardMaterial(hasWallpaper = false, wallpaperHasDetail = false, refraction = false))
    }

    @Test
    fun wallpaperWithDetailRefractsWhenEnabled() {
        assertEquals(CardMaterial.Refraction, cardMaterial(hasWallpaper = true, wallpaperHasDetail = true, refraction = true))
        assertEquals(CardMaterial.FrostedGlass, cardMaterial(hasWallpaper = true, wallpaperHasDetail = true, refraction = false))
    }

    @Test
    fun blurredOutWallpaperSkipsSampling() {
        assertEquals(CardMaterial.ClearGlass, cardMaterial(hasWallpaper = true, wallpaperHasDetail = false, refraction = true))
        assertEquals(CardMaterial.ClearGlass, cardMaterial(hasWallpaper = true, wallpaperHasDetail = false, refraction = false))
    }
}

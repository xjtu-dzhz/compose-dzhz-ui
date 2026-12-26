package io.github.dzhz.ui.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import io.github.dzhz.ui.background.LocalPageWallpaper
import io.github.dzhz.ui.background.LocalWallpaperFrost
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.glass.liquidGlass
import io.github.dzhz.ui.glass.rememberWallpaperGlassLight
import io.github.dzhz.ui.glass.softGlass
import io.github.dzhz.ui.glass.wallpaperGlassFill
import io.github.dzhz.ui.glass.wallpaperGlassRimAlpha
import io.github.dzhz.ui.glass.wallpaperGlassSupported
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.surface.frostedCardFinish
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 页面垫着壁纸时，一块东西底下的玻璃；没有壁纸或主题自带背景时是 null。系统壁纸采不到样，只铺 [fill]、画柔光。 */
@Composable
internal fun wallpaperGlass(corner: Dp, fill: Color): Modifier? {
    val wallpaper = LocalPageWallpaper.current?.takeIf { it.skin == null } ?: return null
    val dark = LocalIsDarkTheme.current
    val reduced = LocalReducedEffects.current
    val light = rememberWallpaperGlassLight(dark)
    if (wallpaper.system) return if (reduced) null else Modifier.frostedCardFinish(corner, fill, light, dark)
    val frost = LocalWallpaperFrost.current
    val glass = LocalWallpaperGlass.current
    val under = if (frost != null) wallpaperGlassFill(dark) else Color.Transparent
    return if (wallpaper.cardRefraction && !reduced && frost != null && glass != null && glass.ready && wallpaperGlassSupported) {
        Modifier.liquidGlass(glass, corner, under, wallpaperGlassRimAlpha(dark))
    } else Modifier.softGlass(frost, corner, under, light, dark, reduced)
}

/**
 * 页面顶上那种横条的底：平时是一块淡色；页面垫着壁纸时透出壁纸，淡色压在玻璃上。和周表的格子是同一份玻璃。
 *
 * @param color 压在上面的淡色，要紧的事给它颜色；不给就只有底
 */
@Composable
fun WallpaperPanel(modifier: Modifier = Modifier, color: Color = Color.Transparent, corner: Dp = Corners.Menu, content: @Composable BoxScope.() -> Unit) {
    val card = LayerColors.card
    val glass = wallpaperGlass(corner, card.copy(alpha = 0.68f))
    // 玻璃自己裁圆角、自己画边，单独一层：滚动时只重画它，字不用跟着重画
    Box(modifier) {
        if (glass != null) Spacer(Modifier.matchParentSize().graphicsLayer().then(glass))
        Box(Modifier.clip(ContinuousRoundedShape(corner)).background(if (glass == null) color.compositeOver(card) else color), propagateMinConstraints = true, content = content)
    }
}

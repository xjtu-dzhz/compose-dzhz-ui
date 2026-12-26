package io.github.dzhz.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.dzhz.ui.glass.GlassFront
import io.github.dzhz.ui.glass.WallpaperGlass
import io.github.dzhz.ui.glass.WallpaperGlassBlur
import io.github.dzhz.ui.glass.base.GlassLayer
import io.github.dzhz.ui.glass.base.recordGlass
import io.github.dzhz.ui.glass.base.rememberGlassLayer
import io.github.dzhz.ui.glass.cardFrostRadius
import io.github.dzhz.ui.glass.rememberWallpaperGlass
import io.github.dzhz.ui.theme.Corners

/** 整板卡片用什么材质、多圆的角。没有壁纸时直接 `BoardLook()`；有壁纸用 [rememberBoardLook]。 */
@Immutable
class BoardLook internal constructor(
    val material: CardMaterial,
    /** 卡片圆角；实际不超过短边的一半，拖到顶就是圆饼。 */
    val corner: Dp,
    /** 糊好的背景层，卡片贴它；没有可糊的细节时为 null，卡片只铺薄色。 */
    internal val backdrop: GlassLayer?,
    /** 背景的清晰、模糊两张快照，折射要用。 */
    internal val glass: WallpaperGlass?,
    /** 挂在背景那一层上，卡片从它取样。 */
    val capture: Modifier,
) {
    constructor(corner: Dp = Corners.Card) : this(CardMaterial.Solid, corner, null, null, Modifier)

    internal val liquid get() = material != CardMaterial.Solid
    internal val refraction get() = material == CardMaterial.Refraction
}

/**
 * 背景是图片时的材质。[BoardLook.capture] 要挂在画背景的那一层上，且那一层自带 `graphicsLayer()`。
 *
 * 背景不随滚动变：预先糊好一份给所有卡片共用，另抓清晰、模糊两张快照给折射用，滚动时卡片只是平移着贴它，
 * 不再每帧每张卡各跑一遍模糊。
 *
 * @param detail 图上还看不看得出细节；已经被用户糊平了就不用再采，卡片退成透明玻璃
 */
@Composable
fun rememberBoardLook(wallpaper: Boolean, detail: Boolean, refraction: Boolean, corner: Dp = Corners.Card): BoardLook {
    val material = cardMaterial(wallpaper, detail, refraction)
    val sampling = material == CardMaterial.FrostedGlass || material == CardMaterial.Refraction
    val radius = with(LocalDensity.current) { WallpaperGlassBlur.toPx() }
    val frostLayer = rememberGraphicsLayer()
    remember(frostLayer, radius) { frostLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp) }
    val frost = rememberGlassLayer(frostLayer, onDraw = FrostOnDraw)
    val clearLayer = rememberGraphicsLayer()
    val glass = rememberWallpaperGlass(clearLayer, enabled = sampling, frostRadius = cardFrostRadius(material == CardMaterial.Refraction))
    val clear = rememberGlassLayer(clearLayer, onDraw = glass.recordBackground).also { it.onRecorded = glass::markDirty }
    // 快照就绪后卡片直接贴快照，卸掉带模糊的那一层
    val ready = glass.ready
    return remember(material, corner, frost, clear, glass, ready) {
        if (!sampling) BoardLook(material, corner, null, null, Modifier)
        else BoardLook(
            material, corner, frost, glass,
            (if (ready) Modifier else Modifier.recordGlass(frost)).recordGlass(clear).onGloballyPositioned { glass.coordinates = it },
        )
    }
}

/** 采样副本的录制方式：与默认那份不是同一个对象，`recordGlass` 才会照常把清晰的背景画上屏，只把副本拿去糊。 */
private val FrostOnDraw: ContentDrawScope.() -> Unit = { drawContent() }

/** 压在头图上的那一组（每列第一组）：标题用 [ink]。玻璃卡片从 [front] 透出头图；实色卡片铺成不透明的，头图不从里面透出来。 */
internal class HeadOverlap(val ink: Color, val front: GlassFront?)

internal val LocalHeadOverlap = staticCompositionLocalOf<HeadOverlap?> { null }

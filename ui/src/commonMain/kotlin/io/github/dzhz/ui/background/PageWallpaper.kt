package io.github.dzhz.ui.background

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.glass.base.GlassLayer
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import io.github.dzhz.ui.glass.GlassPageBackdrop
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.glass.WallpaperGlassBlur
import io.github.dzhz.ui.glass.base.recordGlass
import io.github.dzhz.ui.glass.base.rememberGlassLayer
import io.github.dzhz.ui.glass.cardFrostRadius
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.glass.rememberWallpaperGlass
import io.github.dzhz.ui.glass.wallpaperGlassHasDetail
import io.github.dzhz.ui.skin.SkinWallpaper
import io.github.dzhz.ui.skin.SkinWallpaperPicture
import io.github.dzhz.ui.theme.LocalIsDarkTheme

@Immutable
data class PageWallpaper(
    val image: String,
    val blur: Int,
    val system: Boolean = false,
    val cardRefraction: Boolean = false,
    val imageOpacity: Int = 100,
    /** 这一页在第几层（0 = 主页和底栏页）：每深一层壁纸再淡一档、再糊一档，见 [depthCover] / [depthBlur]。 */
    val depth: Int = 0,
    /** 主题自带的整屏背景；有它时不看 [image]，卡片保持实底、不采样。 */
    val skin: SkinWallpaper? = null,
)

/** 第 [depth] 层在本来的遮罩 [cover] 上再盖多少：每深一层，壁纸露出来的部分再收掉 [DEPTH_FADE]。 */
fun depthCover(cover: Float, depth: Int): Float {
    var shown = 1f - cover
    repeat(depth.coerceIn(0, 3)) { shown *= 1f - DEPTH_FADE }
    return 1f - shown
}

/** 第 [depth] 层的壁纸在用户设的模糊之上再糊多少（dp）。 */
fun depthBlur(blur: Int, depth: Int): Int = blur + DEPTH_BLUR * depth.coerceIn(0, 3)

private const val DEPTH_FADE = 0.22f
private const val DEPTH_BLUR = 7

/** 这个窗口此刻是否真的透出系统壁纸（由宿主窗口写，绘制时读）。 */
val LocalSystemWallpaperShowing = compositionLocalOf<State<Boolean>?> { null }

val LocalWallpaperBackdrop = compositionLocalOf<GlassPageBackdrop?> { null }

/** 壁纸糊好的那一层：快照（`LocalWallpaperGlass`）没到之前，卡片先贴它。没有壁纸、或壁纸已经糊平时为 null。 */
val LocalWallpaperFrost = compositionLocalOf<GlassLayer?> { null }

val LocalPageWallpaper = compositionLocalOf<PageWallpaper?> { null }

/** 页面垫着用户自己的图或系统壁纸。主题自带的背景不算，它的字和卡片由主题配好。 */
val hasUserWallpaper: Boolean
    @Composable get() = LocalPageWallpaper.current?.let { it.skin == null } == true

/** 直接写在页面上的次要文字：数量、日期、说明。垫着壁纸时用最深的字，灰字压在图上看不清；卡片里的仍用 `muted`。 */
val pageMutedColor: Color
    @Composable get() = when {
        !hasUserWallpaper -> DzhzTheme.colors.muted
        LocalIsDarkTheme.current -> Color.White
        else -> Color.Black
    }

/** 只供页面底层使用，卡片和弹窗仍从主题取自己的颜色。 */
val pageBackgroundColor: Color
    @Composable get() = if (LocalPageWallpaper.current == null) DzhzTheme.colors.page else Color.Transparent

@Composable
fun PageWallpaperHost(
    wallpaper: PageWallpaper?,
    modifier: Modifier = Modifier,
    frostCards: Boolean = false,
    backdrop: GlassPageBackdrop? = rememberWallpaperBackdrop(wallpaper),
    content: @Composable () -> Unit,
) {
    // 卡片玻璃与主页同一套规则：按背景实际糊到多少（用户设的 + 层级加的）判断还采不采样
    val sampleCards = frostCards && wallpaper != null && !wallpaper.system && wallpaper.skin == null &&
        wallpaperGlassHasDetail(depthBlur(wallpaper.blur, wallpaper.depth))
    val frost = if (sampleCards) {
        val radius = with(LocalDensity.current) { WallpaperGlassBlur.toPx() }
        key(wallpaper?.image, wallpaper?.blur, wallpaper?.imageOpacity) {
            val layer = rememberGraphicsLayer()
            SideEffect { layer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp) }
            rememberGlassLayer(layer, onDraw = RecordWallpaperCopy)
        }
    } else null
    val clearLayer = if (sampleCards) {
        key(wallpaper?.image, wallpaper?.blur, wallpaper?.imageOpacity) { rememberGraphicsLayer() }
    } else null
    val glass = if (clearLayer != null) key(wallpaper?.image, wallpaper?.blur, wallpaper?.imageOpacity) {
        // 抓取失败时，只允许复用同一组壁纸参数的旧快照。
        rememberWallpaperGlass(clearLayer, enabled = true, frostRadius = cardFrostRadius(wallpaper?.cardRefraction == true))
    } else null
    val clear = if (glass != null && clearLayer != null) rememberGlassLayer(clearLayer, onDraw = glass.recordBackground).also { it.onRecorded = glass::markDirty } else null
    val surface = DzhzTheme.colors.page
    // 壁纸上盖主题底色，盖到正文看得清为止（见 WallpaperCover）；字一律照主题走
    val cover = if (wallpaper != null && !wallpaper.system && wallpaper.skin == null) rememberWallpaperCover(wallpaper.image, wallpaper.imageOpacity) else null
    CompositionLocalProvider(
        LocalPageWallpaper provides wallpaper,
        LocalWallpaperBackdrop provides backdrop,
        LocalWallpaperGlass provides glass,
        LocalWallpaperFrost provides frost,
    ) {
        Box(modifier.then(if (wallpaper != null) Modifier.clipToBounds().background(if (wallpaper.system) Color.Transparent else surface) else Modifier)) {
            if (wallpaper?.system == true) {
                Box(Modifier.matchParentSize().then(backdrop?.recordInto(Modifier) ?: Modifier).background(surface.copy(alpha = 0.80f)))
            } else if (wallpaper != null) {
                val liveFrost = frost != null && (glass == null || !glass.ready)
                Box(
                    Modifier.matchParentSize()
                        .then(if (clear != null) Modifier.graphicsLayer() else Modifier)
                        .then(backdrop?.recordInto(Modifier) ?: Modifier)
                        // 壁纸快照就绪后卡片直接贴位图快照，卸掉带 BlurEffect 的整屏离屏层
                        .then(if (liveFrost) Modifier.recordGlass(frost) else Modifier)
                        .then(if (clear != null && glass != null) {
                            Modifier.recordGlass(clear).onGloballyPositioned { glass.coordinates = it }
                        } else Modifier)
                        .background(surface),
                ) {
                    if (wallpaper.skin != null) {
                        SkinWallpaperPicture(wallpaper.skin, Modifier.matchParentSize())
                        val depth = wallpaper.depth
                        if (depth > 0) Spacer(Modifier.matchParentSize().drawBehind { drawRect(surface, alpha = depthCover(0f, depth)) })
                    } else HeroCustomBackground(wallpaper.image, Modifier.matchParentSize(), blur = depthBlur(wallpaper.blur, wallpaper.depth))
                    if (cover != null) {
                        val depth = wallpaper.depth
                        Spacer(Modifier.matchParentSize().drawBehind { drawRect(surface, alpha = depthCover(cover(), depth)) })
                    }
                }
            }
            content()
        }
    }
}

/** 盖在壁纸页上面的不透明整页（比如聊天里打开的设置）：这里面当作没有壁纸，页面铺实底盖住下面。 */
@Composable
fun OpaquePageOverWallpaper(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPageWallpaper provides null, content = content)
}

@Composable
fun rememberWallpaperBackdrop(wallpaper: PageWallpaper?): GlassPageBackdrop? =
    if (wallpaper != null) rememberGlassPageBackdrop()?.also { it.setStaticSnapshot(true) } else null

// 保留清晰的上屏内容，模糊只应用到采样副本。
private val RecordWallpaperCopy: ContentDrawScope.() -> Unit = { drawContent() }

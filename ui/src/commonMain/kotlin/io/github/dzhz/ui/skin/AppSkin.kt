package io.github.dzhz.ui.skin

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 一套主题。只有数据，没有代码：动作、排版归应用，长相归作者。
 * 除了两档颜色，哪一项没给就用库默认的样子，半成品也能跑。
 */
@Immutable
class AppSkin(
    val id: String,
    val name: String,
    val light: SkinSeed,
    val dark: SkinSeed,
    val hero: SkinHero? = null,
    /** 铺在每一页底下的整屏背景；用户自己选了壁纸时让位。 */
    val wallpaper: SkinWallpaper? = null,
    /** 功能与底栏图标，键由应用定，一般用页面的 id。 */
    val icons: Map<String, ImageVector> = emptyMap(),
    /** 卡片上图标的颜色，按应用分的五类取。 */
    val tiles: SkinTiles? = null,
    /** 每张功能卡的画面，键同 [icons]；没画到的卡用细边白卡加图标。 */
    val scenes: Map<String, SkinScene> = emptyMap(),
    val card: SkinCard = SkinCard(),
    /** 长在选中的底栏格子、正在输入的搜索框上沿的小东西（猫耳朵）。底边贴着上沿。 */
    val perch: SkinArt? = null,
    /** 一块地方没有内容时的四种画面，画在哪、多大归应用（见 `StateComponents.kt`）。加载。 */
    val loader: SkinLoader? = null,
    /** 是空的。 */
    val empty: SkinArt? = null,
    /** 出错了；没画就用红色感叹号。 */
    val error: SkinArt? = null,
    /** 还没开放；没画就用 [empty] 那张。 */
    val closed: SkinArt? = null,
    /** 进度条走到哪儿，它就站在哪儿。 */
    val progressTip: SkinArt? = null,
    val switchThumb: SkinThumb? = null,
    /** 加载时那句话；没写用库自带的。 */
    val loadingText: String? = null,
) {
    fun tone(dark: Boolean, accent: Color? = null): SkinTone {
        val seed = if (dark) this.dark else light
        return deriveSkinTone(accent ?: seed.accent, seed.background, dark)
    }
}

/** 作者给的两个颜色，明暗各一对。 */
@Immutable
class SkinSeed(val accent: Color, val background: Color)

/** 主题里的一张位图，存成 Base64：和用户自选的头图、壁纸走同一套解码、缓存和压暗。 */
@Immutable
class SkinImage(val data: String)

/**
 * 头图：渐变底加平铺小图案，或者一张铺满的图（[image]，有它就不看渐变和图案）；再加一个主体。
 * 主体站在大卡上沿、问好右边那块空位里（那里没有字），[sink] 是它埋进大卡后面多深；不想要主体就不写。
 */
@Immutable
class SkinHero(
    val sky: List<Color>,
    val skyDark: List<Color> = sky,
    val subject: SkinArt? = null,
    val subjectDark: SkinArt? = subject,
    val subjectWidth: Dp = 78.dp,
    /** 主体中线离大卡右边多远。 */
    val subjectEnd: Dp = 76.dp,
    val sink: Dp = 0.dp,
    val pattern: SkinPattern? = null,
    val patternDark: SkinPattern? = pattern,
    val image: SkinImage? = null,
    val imageDark: SkinImage? = image,
    /** 图偏暗、上面配白字：另外盖一层承字的暗色罩。不写就用主题的正文色，图要画得淡。 */
    val lightText: Boolean = false,
)

/**
 * 整屏背景：从上到下的渐变，一层散开的小图案，再加贴着屏幕上下沿的景；或者一张铺满的图（[image]，有它就只画图）。
 * 钉在屏幕上，不跟着内容滚。正文直接压在它上面：自己画的要画得淡，图片由应用盖主题底色，盖到正文看得清为止。
 * [layers] 里 [LayerEdge.FLOOR] 贴屏幕底、[LayerEdge.TOP] 贴屏幕顶，白天的云、夜里的月亮用 [SkinLayer.night] 分。
 * 深色档由应用往底色里收，不用另画。
 */
@Immutable
class SkinWallpaper(
    val sky: List<Color>,
    val skyDark: List<Color> = sky,
    val pattern: SkinPattern? = null,
    val patternDark: SkinPattern? = pattern,
    val layers: List<SkinLayer> = emptyList(),
    val image: SkinImage? = null,
    val imageDark: SkinImage? = image,
)

/** 错开排列的小图案。 */
@Immutable
class SkinPattern(val art: SkinArt, val size: Dp, val gapX: Dp, val gapY: Dp)

/** 卡片：实底、细边、完整露出的图标，不铺渐变水印。 */
@Immutable
class SkinTiles(val light: List<Color>, val dark: List<Color>)

@Immutable
class SkinCard(val outlineWidth: Dp = 0.dp, val chipRadius: Dp = 16.dp)

/** 加载动画：一张不动的图，加一张绕 [center]（图内坐标）滚动的图。 */
@Immutable
class SkinLoader(val still: SkinArt, val spin: SkinArt, val center: Offset, val spinWidth: Float, val travel: Float)

/** 开关滑块上的图案，开和关各一张；开关状态本身靠轨道颜色分。 */
@Immutable
class SkinThumb(val on: SkinArt, val off: SkinArt)

/** 此刻用着的那一套主题，由 `DzhzTheme` 的 `skin` 给；null 是库自己的样子。 */
val LocalAppSkin = staticCompositionLocalOf<AppSkin?> { null }

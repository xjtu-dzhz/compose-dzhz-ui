package io.github.dzhz.ui.head

import androidx.compose.foundation.layout.BoxScope
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.dzhz.ui.background.HeroCustomBackground
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.skin.SkinHero
import io.github.dzhz.ui.skin.SkinHeroBackground
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 页面顶上那张图。 */
@Immutable
sealed interface HeadImage {
    /** 不要头图，整页背景直接露到顶。 */
    data object None : HeadImage

    data class Solid(val color: Color) : HeadImage

    /** 自己挑的一张；[data] 是 Base64，[blur] 是模糊半径（dp），[brightness] 是百分比。 */
    data class Photo(val data: String, val blur: Int = 0, val brightness: Int = 100) : HeadImage

    /**
     * 自己画的一张，铺满给的地方。[id] 说明是哪一张：同一张图换了内容要跟着变，否则不会重画。
     *
     * @param moving 一直在动的。大卡从它取样时每帧重录，不动的只录一次
     * @param shade 图上那层承字的暗罩有多浓，1 适合明暗杂的图；底本来就深的可以轻一点，0 是不要
     */
    @Immutable
    class Drawn(val id: Any, val moving: Boolean = false, val shade: Float = 1f, val picture: @Composable BoxScope.(animated: Boolean) -> Unit) : HeadImage {
        override fun equals(other: Any?) = other is Drawn && other.id == id && other.moving == moving && other.shade == shade
        override fun hashCode() = id.hashCode()
    }

    /** 主题自带的；站在大卡上的主体跟着大卡走，不在图里。 */
    data class Skin(val hero: SkinHero) : HeadImage
}

/** 图上的字色：主题自带的图和「无」照主题走，纯色看底有多亮，其余一律白字（图上另盖一层承字的暗罩）。 */
@Composable
fun headInk(image: HeadImage): Color = when (image) {
    is HeadImage.Skin -> if (image.hero.lightText) Color.White else LocalSkinTone.current?.ink ?: Color.White
    is HeadImage.Solid -> if (image.color.luminance() > BLACK_TEXT_MIN_LUMINANCE) Color.Black else Color.White
    HeadImage.None -> DzhzTheme.colors.ink
    else -> Color.White
}

/** 底色亮过它就改黑字；比 WCAG 4.5:1 更保守一点，浅色底上不会白字糊成一片。 */
private const val BLACK_TEXT_MIN_LUMINANCE = 0.179f

/** 图本身，连同承字的暗罩。主页和设置里的预览都用它，两处始终同款。 */
@Composable
fun HeadPainting(image: HeadImage, modifier: Modifier = Modifier, animated: Boolean = true) = Box(modifier) {
    val fill = Modifier.matchParentSize()
    val scrim = when (image) {
        HeadImage.None -> return@Box
        is HeadImage.Solid -> {
            Box(fill.background(image.color))
            return@Box
        }
        is HeadImage.Skin -> {
            SkinHeroBackground(image.hero, LocalIsDarkTheme.current, fill)
            if (!image.hero.lightText) return@Box
            PhotoScrim
        }
        is HeadImage.Photo -> {
            // 头部高矮随内容变：矮的时候少掉的是本来就淡没了的底部
            HeroCustomBackground(image.data, fill, blur = image.blur, brightness = image.brightness, alignment = Alignment.TopCenter)
            PhotoScrim
        }
        is HeadImage.Drawn -> {
            Box(fill, propagateMinConstraints = true) { image.picture(this, animated) }
            if (image.shade <= 0f) return@Box
            scrim(top = 0.30f * image.shade, middle = 0.18f * image.shade, title = 0.30f * image.shade)
        }
    }
    Box(fill.background(scrim))
}

/**
 * 承托白字的暗罩：[top] 压住状态栏和问好，[middle] 是大卡背后（大卡自己有玻璃），[title] 压住第一组的标题。
 * 再往下图自己在淡出，罩子跟着收掉，不然浅色页面上会留一片灰。
 */
private fun scrim(top: Float, middle: Float, title: Float): Brush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = top),
    0.4f to Color.Black.copy(alpha = middle),
    0.6f to Color.Black.copy(alpha = title),
    0.72f to Color.Black.copy(alpha = title),
    0.92f to Color.Transparent,
)

private val PhotoScrim = scrim(top = 0.30f, middle = 0.18f, title = 0.26f)

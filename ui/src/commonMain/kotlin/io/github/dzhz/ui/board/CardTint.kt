package io.github.dzhz.ui.board

import io.github.dzhz.ui.overlay.SmoothRoundedShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import io.github.dzhz.ui.theme.contrast
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.skin.LocalAppSkin

/** 卡片的轻着色与水印图标参数。 */
internal data class CardTintSpec(
    /** 整卡左上角着色透明度。 */
    val tintTopAlpha: Float,
    /** 整卡右下角着色透明度。 */
    val tintBottomAlpha: Float,
    /** 右下角水印图标透明度。 */
    val watermarkAlpha: Float,
    /**
     * 着色按正片叠底画（有色玻璃：只吸收光，背景的明暗细节原样透出来），不是往上盖一层半透明颜色。
     * 盖色越浓越像不透明的塑料片，淡了又发灰；染色可以把颜色给足而不糊住背景。
     */
    val multiply: Boolean = false,
)

/** 实底与壁纸玻璃都铺一层同色渐变；浅色玻璃上按染色画，颜色给足。 */
internal fun cardTintSpec(dark: Boolean, glass: Boolean): CardTintSpec = when {
    glass && !dark -> CardTintSpec(tintTopAlpha = 0.14f, tintBottomAlpha = 0.38f, watermarkAlpha = 0.46f, multiply = true)
    glass -> CardTintSpec(tintTopAlpha = 0.09f, tintBottomAlpha = 0.20f, watermarkAlpha = 0.42f)
    dark -> CardTintSpec(tintTopAlpha = 0.08f, tintBottomAlpha = 0.18f, watermarkAlpha = 0.40f)
    // 浅色实底把更多颜色留给整张卡，减弱与小字重叠的水印。
    else -> CardTintSpec(tintTopAlpha = 0.23f, tintBottomAlpha = 0.34f, watermarkAlpha = 0.14f)
}

internal val LightCardFill = Color.White.copy(alpha = 0.72f)
internal const val DetailFillAlpha = 0.04f
internal const val EntryBadgeAlpha = 0.14f

/** 按最浓一角叠加水印后的底色核对小字，徽章另算自身的半透明底。 */
internal fun lightCardGround(page: Color, tint: Color): Color {
    val spec = cardTintSpec(dark = false, glass = false)
    val base = LightCardFill.compositeOver(page)
    val bottom = tint.copy(alpha = spec.tintBottomAlpha).compositeOver(base)
    return tint.copy(alpha = spec.watermarkAlpha).compositeOver(bottom)
}

/** 明细、徽章、标签用字色自身铺底。每次调整字色时一起更新底色，确保两处都能读清；深色底上 [toward] 给白。 */
internal fun readableCardText(color: Color, ground: Color, fillAlpha: Float = 0f, toward: Color = Color.Black): Color {
    fun passes(candidate: Color, base: Color): Boolean {
        val text = if (candidate.alpha == 1f) candidate else candidate.compositeOver(base)
        return contrast(text, base) >= 4.55f
    }
    fun readable(candidate: Color): Boolean {
        if (!passes(candidate, ground)) return false
        return fillAlpha == 0f || passes(candidate, candidate.copy(alpha = fillAlpha).compositeOver(ground))
    }
    if (readable(color)) return color
    // 向黑（白）收敛，尽量保留原来的分类色。
    var low = 0f
    var high = 1f
    repeat(7) {
        val mid = (low + high) / 2f
        if (readable(lerp(color, toward, mid))) high = mid else low = mid
    }
    return lerp(color, toward, high)
}

/** 实底卡片的描边：统一中性色，不随功能变色。 */
fun cardHairline(ink: Color, dark: Boolean): Color = ink.copy(alpha = if (dark) 0.10f else 0.07f)

/** 水印图标边长（dp）：短边的一半，经典分类卡约 30dp，1×1 约 38dp，大卡封顶 64dp。 */
internal fun cardWatermarkSizeDp(widthDp: Float, heightDp: Float): Float {
    val minSide = minOf(widthDp, heightDp)
    if (minSide <= 0f) return 36f
    return (minSide * 0.5f).coerceIn(30f, 64f)
}

/**
 * 卡片基底之上、文字之下的一层：淡同色渐变 + 右下角水印图标（略微探出边缘被裁掉）。
 * 单趟 `drawBehind`，不用 BoxWithConstraints：经典分类卡在 `IntrinsicSize.Min` 的 Row 里，子组合会崩。
 */
@Composable
fun CardTintOverlay(
    icon: ImageVector,
    color: Color,
    dark: Boolean,
    glass: Boolean,
    cornerRadius: Dp,
    useSquircle: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val spec = cardTintSpec(dark = dark, glass = glass)
    val painter = rememberVectorPainter(icon)
    // 主题的图标是完整的线条画：整枚露出来、不铺同色渐变
    val skinned = LocalAppSkin.current?.tiles != null
    val clipModifier = if (useSquircle) Modifier.clip(SmoothRoundedShape(cornerRadius)) else Modifier.clip(RoundedCornerShape(cornerRadius))
    Spacer(
        modifier = modifier
            .then(clipModifier)
            .drawBehind {
                if (skinned) {
                    val side = (cardWatermarkSizeDp(size.width / density, size.height / density) * 0.8f).coerceIn(24f, 46f).dp.toPx()
                    val edge = 9.dp.toPx()
                    translate(left = size.width - side - edge, top = size.height - side - edge) {
                        with(painter) { draw(size = Size(side, side), alpha = 0.92f, colorFilter = ColorFilter.tint(color)) }
                    }
                    return@drawBehind
                }
                if (spec.tintBottomAlpha > 0f) {
                    val top = if (spec.multiply) lerp(Color.White, color, spec.tintTopAlpha) else color.copy(alpha = spec.tintTopAlpha)
                    val bottom = if (spec.multiply) lerp(Color.White, color, spec.tintBottomAlpha) else color.copy(alpha = spec.tintBottomAlpha)
                    drawRect(
                        brush = Brush.linearGradient(0f to top, 1f to bottom, start = Offset.Zero, end = Offset(size.width, size.height)),
                        blendMode = if (spec.multiply) BlendMode.Multiply else BlendMode.SrcOver,
                    )
                    // 染色只会吸光：压在深色背景上的卡再薄薄盖一层同色，颜色才立得住
                    if (spec.multiply) {
                        drawRect(
                            brush = Brush.linearGradient(
                                0f to color.copy(alpha = spec.tintTopAlpha * 0.25f),
                                1f to color.copy(alpha = spec.tintBottomAlpha * 0.25f),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            ),
                        )
                    }
                }
                val wm = cardWatermarkSizeDp(size.width / density, size.height / density).dp.toPx()
                translate(left = size.width - wm * 0.86f, top = size.height - wm * 0.86f) {
                    with(painter) {
                        draw(size = Size(wm, wm), alpha = spec.watermarkAlpha, colorFilter = ColorFilter.tint(color))
                    }
                }
            },
    )
}

package io.github.dzhz.ui.board

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.controls.SoftIcon
import io.github.dzhz.ui.controls.StackedIcon
import io.github.dzhz.ui.overlay.SmoothRoundedShape
import io.github.dzhz.ui.skin.LocalAppSkin
import io.github.dzhz.ui.theme.contrast
import kotlin.math.ceil
import kotlin.math.roundToInt

/** 卡片着色的浓淡。 */
internal data class CardTintSpec(
    /** 整卡左上角着色透明度。 */
    val tintTopAlpha: Float,
    /** 整卡右下角着色透明度。 */
    val tintBottomAlpha: Float,
    /**
     * 着色按正片叠底画（有色玻璃：只吸收光，背景的明暗细节原样透出来），不是往上盖一层半透明颜色。
     * 盖色越浓越像不透明的塑料片，淡了又发灰；染色可以把颜色给足而不糊住背景。
     */
    val multiply: Boolean = false,
)

/** 实底与壁纸玻璃都铺一层同色渐变；浅色玻璃上按染色画，颜色给足。浅色实底接近白卡，颜色集中在右下角。 */
internal fun cardTintSpec(color: Color, dark: Boolean, glass: Boolean): CardTintSpec = when {
    glass && !dark -> CardTintSpec(tintTopAlpha = 0.14f, tintBottomAlpha = 0.38f, multiply = true)
    glass -> CardTintSpec(tintTopAlpha = 0.09f, tintBottomAlpha = 0.20f)
    // 越亮的颜色铺得越薄：黄、青这类铺到和蓝色一样浓，上面的白字就读不清了
    dark -> (0.18f / color.luminance().coerceAtLeast(0.01f)).coerceAtMost(0.32f).let { CardTintSpec(tintTopAlpha = it * 0.47f, tintBottomAlpha = it) }
    else -> CardTintSpec(tintTopAlpha = 0.07f, tintBottomAlpha = 0.20f)
}

/** 实底卡片着色之前的底。 */
internal fun cardFill(dark: Boolean): Color = if (dark) Color.White.copy(alpha = 0.07f) else Color.White
internal const val DetailFillAlpha = 0.04f
internal const val EntryBadgeAlpha = 0.14f

/** 角上的图标压在字下面时（[CardMark.Quiet]）的透明度。 */
internal const val QuietMarkAlpha = 0.14f

/** 实底卡片最浓一角叠上淡图标后的底色，字按它核对；徽章另算自身的半透明底。[base] 是着色之前的底，不透明。 */
internal fun cardGround(base: Color, tint: Color, dark: Boolean): Color {
    val bottom = tint.copy(alpha = cardTintSpec(tint, dark, glass = false).tintBottomAlpha).compositeOver(base)
    return tint.copy(alpha = QuietMarkAlpha).compositeOver(bottom)
}

/** 直接用 [CardTintOverlay] 的卡片，写在上面的字用这个颜色：在 [base] 铺上 [tint] 之后看不清的，往黑（深色下往白）调到看得清。 */
fun cardTextColor(color: Color, base: Color, tint: Color, dark: Boolean): Color =
    readableCardText(color, cardGround(base, tint, dark), toward = if (dark) Color.White else Color.Black)

/** 玻璃卡片上带颜色的大字按这个底色核对：浅色玻璃多半比它亮，深色玻璃多半比它暗，字背后就不用再垫一块。 */
internal fun glassTextGround(dark: Boolean): Color = if (dark) Color(0xFF606060) else Color(0xFFC0C0C0)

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

/** 角上的图标放在哪，由卡片上有没有明细决定：图标清楚，字就不能压着它。 */
internal enum class CardMark {
    /** 右下角，字给它让开；明细只有短句时从它左边绕过去。 */
    Corner,

    /** 右上角，小一号：下面的明细一直铺到底边。 */
    Top,

    /** 右下角，淡淡的一枚，没有影子：字铺满了整张卡，让不开。 */
    Quiet,
}

/** [CardMark.Corner] 的边长：短边的一半多一点，横卡矮，给得更足。[CardTintOverlay] 和给它让位的排版都用这个数。 */
internal fun cardMarkSize(width: Dp, height: Dp): Dp =
    (minOf(width, height) * if (width > height * 1.5f) 0.62f else 0.52f).coerceIn(28.dp, MaxMarkSize)

private val MaxMarkSize = 72.dp

/** [CardMark.Top] 的边长：跟着卡片长，仍只占抬头那一行的高度。 */
internal fun topMarkSize(width: Dp, height: Dp): Dp = (minOf(width, height) * 0.24f).coerceIn(34.dp, 56.dp)

/** 前面那一层离卡片边多远。 */
private val MarkEdge = 4.dp

/** 前后两层各转多少度，后面那层往角外挪多少（按边长算）：刚好探出卡片边一点。 */
private const val FrontTilt = -6f
private const val BackTilt = 14f
private const val BackShiftX = 0.23f
private const val BackShiftY = 0.19f

/**
 * 卡片基底之上、文字之下的一层：淡同色渐变，角上一枚双层图标。前面那层完整，后面的影子错开角度、探出卡片边被裁掉一点。
 *
 * [art] 是 [icon] 对应的 [SoftIcon]，给了才有实心的前一层；没有时两层都用 [icon]。
 * [maxMark] 是图标最大的边长：高度随内容变的卡片限住它，旁边的字才好留出固定的宽度。图标始终在右边，不随文字方向翻转。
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
    art: SoftIcon? = null,
    maxMark: Dp = MaxMarkSize,
) = CardTintLayer(icon, color, dark, glass, cornerRadius, useSquircle, modifier, art, CardMark.Corner, maxMark)

/** 单趟 `drawBehind`，不用 BoxWithConstraints：经典分类卡在 `IntrinsicSize.Min` 的 Row 里，子组合会崩。 */
@Composable
internal fun CardTintLayer(
    icon: ImageVector,
    color: Color,
    dark: Boolean,
    glass: Boolean,
    cornerRadius: Dp,
    useSquircle: Boolean,
    modifier: Modifier,
    art: SoftIcon?,
    mark: CardMark,
    maxMark: Dp = MaxMarkSize,
) {
    val spec = remember(color, dark, glass) { cardTintSpec(color, dark, glass) }
    val painter = rememberVectorPainter(icon)
    val line = remember(color, dark) { if (dark) lerp(color, Color.Black, 0.7f) else lerp(color, Color.White, 0.86f) }
    val images = remember(art, color, line) { art?.let { MarkImages(it.stacked, color, line) } }
    // 明细晚到、拖动改尺寸时图标滑到新位置，不是跳过去
    val top = animateFloatAsState(if (mark == CardMark.Top) 1f else 0f, tween(MarkMoveMillis))
    val quiet = animateFloatAsState(if (mark == CardMark.Quiet) 1f else 0f, tween(MarkMoveMillis))
    // 主题的图标是完整的线条画：整枚露出来、不铺同色渐变
    val skinned = LocalAppSkin.current?.tiles != null
    val clipModifier = if (useSquircle) Modifier.clip(SmoothRoundedShape(cornerRadius)) else Modifier.clip(RoundedCornerShape(cornerRadius))
    Spacer(
        modifier = modifier
            .then(clipModifier)
            .drawBehind {
                if (skinned) {
                    val side = (minOf(size.width, size.height).toDp() * 0.4f).coerceIn(24.dp, 46.dp).toPx()
                    val edge = 9.dp.toPx()
                    translate(left = size.width - side - edge, top = size.height - side - edge) {
                        with(painter) { draw(size = Size(side, side), alpha = 0.92f, colorFilter = ColorFilter.tint(color)) }
                    }
                    return@drawBehind
                }
                drawTint(spec, color)
                val up = top.value
                // 字号放大后名称往下长，图标按比例收小让开
                val corner = cardMarkSize(size.width.toDp(), size.height.toDp()).coerceAtMost(maxMark).toPx() / fontScale.coerceAtLeast(1f)
                val side = lerp(corner, topMarkSize(size.width.toDp(), size.height.toDp()).toPx(), up)
                val edge = MarkEdge.toPx()
                val turn = 1f - 2f * up
                val strong = 1f - quiet.value
                translate(left = size.width - side - edge, top = lerp(size.height - side - edge, edge, up)) {
                    val pivot = Offset(side / 2f, side / 2f)
                    withTransform({
                        translate(side * BackShiftX, side * BackShiftY * turn)
                        rotate(BackTilt * turn, pivot)
                    }) {
                        if (strong > 0f) drawMark(images?.shadow(this, side), painter, side, color, (if (dark) 0.34f else 0.26f) * strong)
                    }
                    rotate(FrontTilt * turn, pivot) {
                        if (strong > 0f) drawMark(images?.front(this, side), painter, side, color, strong)
                        if (strong < 1f) drawPainter(painter, side, color, QuietMarkAlpha * (1f - strong))
                    }
                }
            },
    )
}

private const val MarkMoveMillis = 240

/**
 * 双层图标的两张小图，画好以后每帧只贴图：整页内容每帧要被各处玻璃的取样重放好几遍，现画圆头线很贵（见 `rememberMark`）。
 * 边长按 [STEP] 取整，拖动改尺寸时隔几帧才重画一次。
 */
private class MarkImages(private val icon: StackedIcon, private val color: Color, private val line: Color) {
    private var px = 0
    private var front: ImageBitmap? = null
    private var shadow: ImageBitmap? = null

    fun front(scope: DrawScope, side: Float): ImageBitmap { fit(side); return front ?: render(scope, line).also { front = it } }
    fun shadow(scope: DrawScope, side: Float): ImageBitmap { fit(side); return shadow ?: render(scope, color).also { shadow = it } }

    private fun fit(side: Float) {
        val need = (ceil(side / STEP).toInt() * STEP).coerceAtLeast(STEP)
        if (need == px) return
        px = need
        front = null
        shadow = null
    }

    private fun render(scope: DrawScope, line: Color): ImageBitmap {
        val image = ImageBitmap(px, px)
        CanvasDrawScope().draw(scope, scope.layoutDirection, Canvas(image), Size(px.toFloat(), px.toFloat())) {
            scale(px / 24f, px / 24f, Offset.Zero) { with(icon) { drawStacked(color, line) } }
        }
        return image
    }

    private companion object { const val STEP = 16 }
}

/** 有 [image] 就贴图，没有时（没给 [SoftIcon]）画 [painter]。 */
private fun DrawScope.drawMark(image: ImageBitmap?, painter: VectorPainter, side: Float, color: Color, alpha: Float) =
    if (image == null) drawPainter(painter, side, color, alpha)
    else drawImage(image, dstSize = IntSize(side.roundToInt(), side.roundToInt()), alpha = alpha)

private fun DrawScope.drawPainter(painter: VectorPainter, side: Float, color: Color, alpha: Float) =
    with(painter) { draw(size = Size(side, side), alpha = alpha, colorFilter = ColorFilter.tint(color)) }

private fun DrawScope.drawTint(spec: CardTintSpec, color: Color) {
    fun wash(top: Color, bottom: Color, blendMode: BlendMode = BlendMode.SrcOver) = drawRect(
        brush = Brush.linearGradient(0f to top, 1f to bottom, start = Offset.Zero, end = Offset(size.width, size.height)),
        blendMode = blendMode,
    )
    if (spec.multiply) {
        wash(lerp(Color.White, color, spec.tintTopAlpha), lerp(Color.White, color, spec.tintBottomAlpha), BlendMode.Multiply)
        // 染色只会吸光：压在深色背景上的卡再薄薄盖一层同色，颜色才立得住
        wash(color.copy(alpha = spec.tintTopAlpha * 0.25f), color.copy(alpha = spec.tintBottomAlpha * 0.25f))
    } else {
        wash(color.copy(alpha = spec.tintTopAlpha), color.copy(alpha = spec.tintBottomAlpha))
    }
}

package io.github.dzhz.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.coui.SpotlightPreset
import io.github.dzhz.ui.glass.coui.rememberCouiSpotlight
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 光漫到大约一张卡片以外就没了：紧挨着的沾到一点，再远的不亮。 */
private val GlowSpread = 240.dp

/**
 * 一片卡片共用的一束光：按在哪儿，光就从那儿漫开，旁边的卡片也被照到，离得越远越暗，像同一盏灯照着一整片。
 * 卡片用 [fingertipGlow] 接光。手指开始滚动就熄掉。只看触摸，不拦点击、长按和滚动。
 *
 * @param spread 光漫开到多远
 * @param strength 亮度的倍数，1 和按钮上的光一样亮
 * @param enabled 为 false 时不发光（卡片正在被拖动、排序）
 */
@Composable
fun GlowField(
    modifier: Modifier = Modifier, spread: Dp = GlowSpread, strength: Float = 1f, look: GlowLook = GlowLook.Faint, enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val field = remember { FingertipLight() }
    val (input, light) = if (look == GlowLook.Faint) rememberFingertipLight(spread, strength, enabled) else rememberClearLight(field, enabled)
    SideEffect { field.light = light; field.look = look }
    CompositionLocalProvider(LocalFingertipLight provides field) {
        Box(modifier.onGloballyPositioned { field.coordinates = it }.then(input), content = content)
    }
}

/** 卡片接住指尖的光，裁在 [shape] 里。在 [GlowField] 里时接整片共用的那束，单独一张时自己发光。 */
@Composable
fun Modifier.fingertipGlow(shape: Shape, spread: Dp = GlowSpread, strength: Float = 1f): Modifier {
    val field = LocalFingertipLight.current
    if (field == null) {
        val (input, light) = rememberFingertipLight(spread, strength, enabled = true)
        return this.then(input).litBy(shape, { light != null }) { light?.invoke(this) }
    }
    val card = remember { CardPlace() }
    val dark = LocalIsDarkTheme.current
    val tint = MiuixTheme.colorScheme.primary
    return this.onGloballyPositioned { card.coordinates = it }.litBy(shape, { field.light != null || (field.clear?.amount ?: 0f) > 0.005f }) {
        if (field.look == GlowLook.Faint) field.drawOn(this, card.coordinates) else field.clear?.let { drawClear(it, field, card.coordinates, dark, tint) }
    }
}

private fun Modifier.litBy(shape: Shape, lit: () -> Boolean, light: DrawScope.() -> Unit): Modifier = drawWithCache {
    val edge = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    onDrawWithContent {
        drawContent()
        // 没亮的时候不多裁一刀：一屏几十张卡
        if (lit()) clipPath(edge) { light() }
    }
}

@Composable
private fun rememberFingertipLight(spread: Dp, strength: Float, enabled: Boolean): Pair<Modifier, (DrawScope.() -> Unit)?> {
    val dark = LocalIsDarkTheme.current
    val reach = with(LocalDensity.current) { spread.toPx() }
    return rememberCouiSpotlight(
        interactive = enabled,
        preset = SpotlightPreset.TranslucentLarge1,
        dark = dark,
        // 按钮那种叠加混合在深灰卡片上几乎不亮，直接加光；浅色卡片本来就是白的，白光看不见，改用主题色
        color = if (dark) Color.White else MiuixTheme.colorScheme.primary,
        blendMode = if (dark) BlendMode.Plus else BlendMode.SrcOver,
        intensity = (if (dark) 0.2f else 0.24f) * strength,
        // 光源抬高、起步就大：中心不聚成一个亮点
        lightHeight = reach * 0.45f,
        startRadius = reach * 0.35f,
        endRadius = reach,
        // 环境光要为 0：它不随距离变暗，会把整片一起提亮
        ambient = 0f,
        diffuse = 0.85f,
        cancelOnConsumedMove = true,
    )
}

/** 按下时光怎么显出来。白卡片上再加白光是看不见的，浅色下要靠明暗差。 */
enum class GlowLook {
    /** 第一版：照搬按钮的光，浅色下几乎看不见。只留给试验场对比。 */
    Faint,

    /** 按住的那张先整体暗一级，手指周围留着一团亮。 */
    Shade,

    /** 手指周围染一团主题色，往外淡掉。 */
    Tint,
}

/** 手指在哪、亮到几成、散开到几成。光心用弹簧追手指，拖着时有一点拖尾。 */
@Stable
internal class ClearLight(private val scope: CoroutineScope) {
    private val x = Animatable(0f)
    private val y = Animatable(0f)
    private val lit = Animatable(0f)
    private val open = Animatable(0f)
    val at: Offset get() = Offset(x.value, y.value)
    val amount: Float get() = lit.value
    val opened: Float get() = open.value

    fun press(to: Offset) {
        scope.launch {
            if (lit.value < 0.01f) { x.snapTo(to.x); y.snapTo(to.y); open.snapTo(0.35f) } else follow(to)
            launch { open.animateTo(1f, spring(1f, 110f, 0.001f)) }
            lit.animateTo(1f, spring(1f, 620f, 0.001f))
        }
    }

    fun follow(to: Offset) {
        scope.launch { x.animateTo(to.x, spring(0.8f, 420f)) }
        scope.launch { y.animateTo(to.y, spring(0.8f, 420f)) }
    }

    fun release() { scope.launch { lit.animateTo(0f, spring(1f, 130f, 0.001f)) } }
}

@Composable
private fun rememberClearLight(field: FingertipLight, enabled: Boolean): Pair<Modifier, (DrawScope.() -> Unit)?> {
    val scope = rememberCoroutineScope()
    val light = remember(scope) { ClearLight(scope) }
    SideEffect { field.clear = light }
    return Modifier.pointerInput(light, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            light.press(down.position)
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                    // 列表接手开始滚了就熄掉
                    if (!change.pressed || change.isConsumed && change.positionChangedIgnoreConsumed()) break
                    light.follow(change.position)
                }
            } finally {
                light.release()
            }
        }
    } to null
}

private fun DrawScope.drawClear(light: ClearLight, field: FingertipLight, card: LayoutCoordinates?, dark: Boolean, tint: Color) {
    val amount = light.amount
    if (amount < 0.005f) return
    val whole = field.coordinates?.takeIf { it.isAttached } ?: return
    val origin = card?.takeIf { it.isAttached }?.let { whole.localPositionOf(it, Offset.Zero) } ?: return
    val at = light.at - origin
    val reach = 150.dp.toPx() * light.opened
    // 中间一大片都亮、快到边才收，比直线衰减饱满
    fun pool(color: Color, alpha: Float) = Brush.radialGradient(
        0f to color.copy(alpha = alpha), 0.35f to color.copy(alpha = alpha * 0.88f), 0.7f to color.copy(alpha = alpha * 0.36f), 1f to color.copy(alpha = 0f),
        center = at, radius = reach.coerceAtLeast(1f),
    )
    if (dark) {
        drawRect(pool(Color.White, 0.24f * amount))
        return
    }
    when (field.look) {
        GlowLook.Tint -> drawRect(pool(tint, 0.24f * amount))
        else -> {
            // 只有按着的那张暗下去；手指那一团不暗，看着就是光照在那里
            if (at.x in 0f..size.width && at.y in 0f..size.height) drawRect(
                Brush.radialGradient(0f to Color.Black.copy(alpha = 0f), 0.4f to Color.Black.copy(alpha = 0.025f * amount), 1f to Color.Black.copy(alpha = 0.13f * amount), center = at, radius = (reach * 1.15f).coerceAtLeast(1f)),
            )
            drawRect(pool(tint, 0.07f * amount))
        }
    }
}

private val LocalFingertipLight = staticCompositionLocalOf<FingertipLight?> { null }

/** 只在绘制时读，不用做成状态：位置变了那一帧本来就要重画。 */
private class CardPlace {
    var coordinates: LayoutCoordinates? = null
}

@Stable
private class FingertipLight {
    var look = GlowLook.Faint
    var clear: ClearLight? by mutableStateOf(null)
    var light: (DrawScope.() -> Unit)? by mutableStateOf(null)
    var coordinates: LayoutCoordinates? = null

    /** 在一张卡片的画布上画这束光落在它身上的那一块：把画布换算成整片的范围，光的位置和衰减才接得上。 */
    fun drawOn(scope: DrawScope, card: LayoutCoordinates?) {
        val draw = light ?: return
        val whole = coordinates?.takeIf { it.isAttached } ?: return
        val at = card?.takeIf { it.isAttached }?.let { whole.localPositionOf(it, Offset.Zero) } ?: return
        with(scope) {
            inset(-at.x, -at.y, at.x + size.width - whole.size.width, at.y + size.height - whole.size.height) { draw() }
        }
    }
}

package io.github.dzhz.ui.components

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
 */
@Composable
fun GlowField(modifier: Modifier = Modifier, spread: Dp = GlowSpread, strength: Float = 1f, content: @Composable BoxScope.() -> Unit) {
    val field = remember { FingertipLight() }
    val (input, light) = rememberFingertipLight(spread, strength, enabled = true)
    SideEffect { field.light = light }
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
        return this.then(input).litBy(shape) { light?.invoke(this) }
    }
    val card = remember { CardPlace() }
    return this.onGloballyPositioned { card.coordinates = it }.litBy(shape) { field.drawOn(this, card.coordinates) }
}

private fun Modifier.litBy(shape: Shape, light: DrawScope.() -> Unit): Modifier = drawWithCache {
    val edge = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    onDrawWithContent {
        drawContent()
        clipPath(edge) { light() }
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

private val LocalFingertipLight = staticCompositionLocalOf<FingertipLight?> { null }

/** 只在绘制时读，不用做成状态：位置变了那一帧本来就要重画。 */
private class CardPlace {
    var coordinates: LayoutCoordinates? = null
}

@Stable
private class FingertipLight {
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

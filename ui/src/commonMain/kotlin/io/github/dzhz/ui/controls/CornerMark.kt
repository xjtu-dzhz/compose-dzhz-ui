package io.github.dzhz.ui.controls

import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousCapsule

/**
 * 在 [content] 角上挂一个状态：小图标或一个字，不能点。那里真挖掉一圈，垫什么底都干净。
 *
 * @param shown 出现和消失都带着缺口一起张开、合上
 */
@Composable
fun CornerMark(shown: Boolean, modifier: Modifier = Modifier, color: Color = DzhzTheme.colors.accent, size: Dp = 18.dp, bottom: Boolean = false, mark: @Composable BoxScope.() -> Unit, content: @Composable () -> Unit) {
    val open = animateFloatAsState(if (shown) 1f else 0f, spring(0.68f, 420f))
    Box(modifier) {
        Box(
            Modifier.cutCorner(size / 2 + 2.5.dp, INSET, bottom) { open.value },
        ) { content() }
        val out = size / 2 - INSET
        if (open.value > 0.01f) Box(
            Modifier.align(if (bottom) Alignment.BottomEnd else Alignment.TopEnd).offset(out, if (bottom) out else -out).graphicsLayer { scaleX = open.value.coerceAtLeast(0f); scaleY = scaleX }
                .size(size).clip(ContinuousCapsule).background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.14f), color))),
            Alignment.Center,
        ) { CompositionLocalProvider(LocalContentColor provides Color.White) { mark() } }
    }
}

private val INSET = 4.dp

/** 在右上（或右下）角真挖掉一个圆，垫什么底都干净；圆心离两边各 [inset]，[open] 是张开几成。 */
internal fun Modifier.cutCorner(radius: Dp, inset: Dp, bottom: Boolean = false, open: () -> Float): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val r = radius.toPx() * open()
        if (r > 0.5f) drawCircle(Color.Black, r, Offset(size.width - inset.toPx(), if (bottom) size.height - inset.toPx() else inset.toPx()), blendMode = BlendMode.Clear)
    }

/** 角上的小叉：看着小，点按区往外扩到 40，不往里压着旁边的东西。放在要去掉的那一块的 [Box] 里。 */
@Composable
fun BoxScope.CornerClose(onClick: () -> Unit, label: String, modifier: Modifier = Modifier, shown: Boolean = true) {
    val open = animateFloatAsState(if (shown) 1f else 0f, spring(0.62f, 420f))
    if (!shown && open.value < 0.01f) return
    val source = remember { MutableInteractionSource() }
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall1)
    Box(
        modifier.align(Alignment.TopEnd).offset(17.dp, (-17).dp).size(40.dp).touchable(touch).clickable(source, null, shown, label, Role.Button, onClick).semantics { contentDescription = label },
        Alignment.Center,
    ) {
        Box(
            Modifier.graphicsLayer { scaleX = open.value.coerceAtLeast(0f); scaleY = scaleX; rotationZ = -90f * (1f - open.value) }
                .solidSurface(touch, ContinuousCapsule, LayerColors.button, elevation = 6.dp, raised = { 1f }).size(22.dp),
            Alignment.Center,
        ) { Icon(Glyphs.Close, null, Modifier.size(14.dp), tint = DzhzTheme.colors.muted) }
    }
}

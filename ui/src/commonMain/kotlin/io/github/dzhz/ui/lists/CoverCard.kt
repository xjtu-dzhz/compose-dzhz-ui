package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.overlay.rememberTapOrigin
import io.github.dzhz.ui.overlay.rememberMorphSharedText
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.RimTouch
import io.github.dzhz.ui.surface.rememberRimTouch
import io.github.dzhz.ui.surface.trackRimTouch
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.flow.collectLatest

/**
 * 一张有颜色的卡：账单、往年小结、一门课。左边标题和一行说明，右边放一个大数字。
 *
 * @param background 底下画什么，铺满整张卡；不给是两团随手指让开的光 [GlowSpots]。
 *   能放任何东西：`SilkLight`、`MeshBackground` 或自己画的，流动感强的留给大块的地方，小卡上太花
 * @param figure 右边的大数字，会滚；没有就空着
 */
@Composable
fun CoverCard(
    title: String, onClick: () -> Unit, modifier: Modifier = Modifier, note: String = "", figure: String = "",
    background: @Composable BoxScope.() -> Unit = { GlowSpots(remember(title) { Brights.of(title) }, title) },
) {
    val scheme = DzhzTheme.colors
    val touch = rememberRimTouch()
    val source = remember { MutableInteractionSource() }
    val origin = rememberTapOrigin(Corners.Card)
    val shared = rememberMorphSharedText(origin.anchor)
    Box(
        modifier.pressScale(source, 0.98f).then(origin.modifier).fillMaxWidth().heightIn(min = 104.dp).clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card)
            .trackRimTouch(touch, true).clickable(source, null, role = Role.Button, onClick = origin.wrap(onClick)),
        Alignment.Center,
    ) {
        CompositionLocalProvider(LocalCoverTouch provides touch) { Box(Modifier.matchParentSize(), content = background) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                Text(title, shared.modifier, fontSize = TextSizes.Large, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, onTextLayout = shared.onTextLayout)
                if (note.isNotBlank()) Text(note, color = scheme.ink.copy(alpha = 0.66f), style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (figure.isNotBlank()) RollText(figure, fontSize = 32.sp, fontWeight = FontWeight.Medium)
        }
    }
}

internal val LocalCoverTouch = staticCompositionLocalOf<RimTouch?> { null }

/** 一片淡色加两团模糊的光，位置按 [seed] 定，同一个名字每次一样。放在 [CoverCard] 里时，按着哪边光就慢慢往哪边让。 */
@Composable
fun GlowSpots(color: Color, seed: String, modifier: Modifier = Modifier, second: Color = remember(seed) { Brights.of(seed.reversed() + "~") }) {
    val touch = LocalCoverTouch.current
    val card = LayerColors.card
    val dark = LocalIsDarkTheme.current
    val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val lit = touch?.lit ?: 0f
    if (touch != null) LaunchedEffect(lit > 0.02f) {
        if (lit > 0.02f) snapshotFlow { touch.at }.collectLatest { pull.animateTo(it, spring(1f, 60f)) } else pull.animateTo(Offset.Zero, spring(1f, 40f))
    }
    val hash = remember(seed) { seed.fold(17) { h, c -> h * 31 + c.code } }
    Spacer(
        modifier.fillMaxSize().drawBehind {
            fun unit(shift: Int) = ((hash ushr shift) and 0xFF) / 255f
            val deep = if (dark) 0.75f else 1f
            drawRect(Brush.linearGradient(listOf(lerp(card, color, 0.24f * deep), lerp(card, second, 0.12f * deep))))
            val lean = if (pull.value == Offset.Zero) Offset.Zero else (pull.value - center) * 0.12f
            fun spot(hue: Color, at: Offset, r: Float, strong: Float) =
                drawCircle(Brush.radialGradient(0f to hue.copy(alpha = strong), 0.5f to hue.copy(alpha = strong * 0.5f), 1f to hue.copy(alpha = 0f), center = at, radius = r), r, at)
            val tall = size.height
            spot(second, Offset(size.width * (0.74f + 0.2f * unit(3)), tall * (0.05f + 0.25f * unit(9))) + lean, tall * (1f + 0.3f * unit(15)), 0.5f * deep)
            spot(color, Offset(size.width * (0.38f + 0.24f * unit(6)), tall * (1f + 0.2f * unit(12))) - lean, tall * (0.8f + 0.25f * unit(18)), 0.46f * deep)
        },
    )
}

package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.board.readableCardText
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.motion.breath
import io.github.dzhz.ui.motion.rememberLoopPhase
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

/** 给了颜色的 [Tag] 怎么上色。 */
enum class TagStyle {
    /** 一颗彩色圆点加灰字，没有底：进行中、已完成这类状态。 */
    Dot,

    /** 彩色的字和同色淡底：身份，或者要靠颜色区分的几个类别。 */
    Tint,

    /** 实底白字，里面的小点慢慢呼吸：最要紧的那一个，一屏只放一个。 */
    Solid,
}

/**
 * 小标签，一眼带过的字，不能点，所以也没有光。只给字的是数量和分类，灰底小胶囊；给了 [color] 的按 [style] 上色。
 *
 * [TagStyle.Tint] 的字色会按底色压深或提亮到看得清，[color] 给原色即可，不用分深浅。
 */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, style: TagStyle = TagStyle.Dot) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val solid = style == TagStyle.Solid
    val dot = style == TagStyle.Dot && color.isSpecified
    val tint = style == TagStyle.Tint && color.isSpecified
    val hue by animateColorAsState(remember(color, tint, scheme, dark) { if (tint) tagTint(color, scheme, dark) else color.takeOrElse { scheme.accent } }, tween(300))
    val ink = when {
        solid -> Color.White
        tint -> hue
        else -> scheme.muted
    }
    val back = when {
        dot -> Color.Transparent
        solid -> hue
        tint -> hue.copy(alpha = TagTintAlpha)
        else -> LayerColors.button
    }
    Row(
        modifier.clip(ContinuousCapsule).background(back).padding(horizontal = if (dot) 0.dp else 9.dp, vertical = 3.dp),
        Arrangement.spacedBy(5.dp), Alignment.CenterVertically,
    ) {
        if (solid) {
            val phase = rememberLoopPhase()
            Canvas(Modifier.size(6.dp)) { drawCircle(Color.White, alpha = breath(phase.value, 0.4f)) }
        } else if (dot) Canvas(Modifier.size(7.dp)) { drawCircle(hue) }
        SoftSwap(text, align = Alignment.CenterStart, blur = 5.dp) {
            Text(it, color = ink, fontSize = TextSizes.Note, fontWeight = if (solid || tint) FontWeight.Medium else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal const val TagTintAlpha = 0.14f

/** 淡底标签的字色，在页面和卡片上都看得清。标签不知道自己放在哪，按两者里更难看清的那个算。 */
internal fun tagTint(color: Color, scheme: DzhzColors, dark: Boolean): Color {
    val grounds = listOf(scheme.page, scheme.card.compositeOver(scheme.page))
    return if (dark) readableCardText(color, grounds.maxBy { it.luminance() }, TagTintAlpha, Color.White)
    else readableCardText(color, grounds.minBy { it.luminance() }, TagTintAlpha)
}

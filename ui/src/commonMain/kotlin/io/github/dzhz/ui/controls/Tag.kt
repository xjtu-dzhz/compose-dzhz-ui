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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.motion.breath
import io.github.dzhz.ui.motion.rememberLoopPhase
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.TextSizes

/**
 * 小标签，一眼带过的字，不能点，所以也没有光。按意思分三种：
 * 只给字的是数量和分类，灰底小胶囊；给了 [color] 的是状态，一颗彩色圆点加灰字、没有底；[solid] 是最要紧的那一个，实底白字，里面的小点慢慢呼吸，一屏只放一个。
 */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, solid: Boolean = false) {
    val scheme = DzhzTheme.colors
    val status = color.isSpecified && !solid
    val hue by animateColorAsState(color.takeOrElse { scheme.accent }, tween(300))
    val ink = if (solid) Color.White else scheme.muted
    val back = when {
        status -> Color.Transparent
        solid -> hue
        else -> LayerColors.button
    }
    Row(
        modifier.clip(ContinuousCapsule).background(back).padding(horizontal = if (status) 0.dp else 9.dp, vertical = 3.dp),
        Arrangement.spacedBy(5.dp), Alignment.CenterVertically,
    ) {
        if (solid) {
            val phase = rememberLoopPhase()
            Canvas(Modifier.size(6.dp)) { drawCircle(Color.White, alpha = breath(phase.value, 0.4f)) }
        } else if (status) Canvas(Modifier.size(7.dp)) { drawCircle(hue) }
        SoftSwap(text, align = Alignment.CenterStart, blur = 5.dp) {
            Text(it, color = ink, fontSize = TextSizes.Note, fontWeight = if (solid) FontWeight.Medium else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

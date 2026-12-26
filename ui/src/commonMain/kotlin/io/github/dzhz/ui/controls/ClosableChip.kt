package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.TextSizes

/** 带叉的胶囊：附带的内容、正在回复谁。点叉去掉，点字可以做别的。[floating] 是浮在内容上面的，[closeLabel] 是读屏念的那颗叉，例如「移除图片」。 */
@Composable
fun ClosableChip(text: String, onClose: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, floating: Boolean = false, closeLabel: String = LocalUiWords.current.close, onClick: (() -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val fill = LayerColors.tint()
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall1, letGoOnScroll = true)
    Row(
        modifier.touchable(touch).solidSurface(touch, ContinuousCapsule, fill, elevation = 10.dp, raised = { if (floating) 1f else 0f })
            .then(if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onClick) else Modifier).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.padding(end = 7.dp).size(18.dp), tint = scheme.accent)
        SoftSwap(text, Modifier.weight(1f, fill = false), Alignment.CenterStart, 5.dp) { Text(it, color = scheme.accent, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        AppIconButton(onClose) { Icon(Glyphs.Close, closeLabel, Modifier.size(17.dp), tint = scheme.accent) }
    }
}

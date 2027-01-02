package io.github.dzhz.ui.controls

import io.github.dzhz.ui.surface.pressCells
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.motion.rememberSlide
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.drawSolid
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes

/**
 * 带图的单选：选形象、选皮肤。图在上、字在下，一块底滑到选中的那格。
 *
 * @param picture 第几格画什么
 */
@Composable
fun PictureChoices(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, columns: Int = 4, enabled: (Int) -> Boolean = { true }, picture: @Composable (Int) -> Unit) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val dark = LocalIsDarkTheme.current
    val touch = rememberTouch(true, SpotlightPreset.OpaqueMedium1, follow = false, press = false, letGoOnScroll = true)
    val card = LayerColors.card
    val tint = LayerColors.tint()
    val rows = (labels.size + columns - 1) / columns
    val slide = rememberSlide(if (selected in labels.indices) selected else -1, columns)
    Column(
        modifier.fillMaxWidth().selectableGroup().touchable(touch).pressCells(touch, Corners.Menu) { at, size ->
            val w = size.width / columns
            val h = size.height / rows
            val col = (at.x / w).toInt()
            val row = (at.y / h).toInt()
            val i = row * columns + col
            val gap = 2.dp.toPx()
            if (i !in labels.indices || i == selected || !enabled(i)) null else Rect(Offset(col * w + gap, row * h + gap), Size(w - gap * 2, h - gap * 2))
        }.drawBehind {
            if (selected !in labels.indices) return@drawBehind
            val w = size.width / columns
            val h = size.height / rows
            val r = Corners.Menu.toPx()
            val gap = 2.dp.toPx()
            val box = Rect(Offset(slide.col * w + gap, slide.row * h + gap), Size(w - gap * 2, h - gap * 2))
            drawSolid(Path().apply { addContinuousRoundRect(box, r, r) }, box, tint, false, dark, touch = touch)
        },
    ) {
        for (r in 0 until rows) Row {
            for (i in r * columns until (r + 1) * columns) {
                if (i >= labels.size) { Spacer(Modifier.weight(1f)); continue }
                val on = i == selected
                val source = remember { MutableInteractionSource() }
                val ink by animateColorAsState(if (on) scheme.accent else scheme.muted, tween(200))
                Column(
                    Modifier.weight(1f).graphicsLayer { alpha = if (enabled(i)) 1f else 0.4f }.selectable(on, source, null, enabled(i), Role.RadioButton) { haptics.performHapticFeedback(HapticFeedbackType.ToggleOn); onSelect(i) }
                        .pressScale(source, 0.9f).padding(vertical = 10.dp),
                    Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
                ) {
                    picture(i)
                    Text(labels[i], Modifier.padding(horizontal = 4.dp), overflow = TextOverflow.Ellipsis, color = ink, fontSize = TextSizes.Note, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
}

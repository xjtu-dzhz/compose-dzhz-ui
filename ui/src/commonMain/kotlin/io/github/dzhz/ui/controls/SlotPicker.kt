package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.feedback.arcLine
import io.github.dzhz.ui.feedback.drawTick
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.drawFlood
import io.github.dzhz.ui.surface.rememberSpot
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.trackSpot
import io.github.dzhz.ui.theme.TextSizes

/**
 * 一片可以多选的场地、座位。一样宽、对齐成格，选中时位置不动；颜色从手指处漫开，角上写一个对勾。
 * 连续的数字（周次、节次）用 [NumberGrid]，它能划着选。
 *
 * @param isTaken 被别人占了的：没有底，字淡下去，按不动
 */
@Composable
fun SlotPicker(labels: List<String>, isSelected: (Int) -> Boolean, onClick: (Int) -> Unit, isTaken: (Int) -> Boolean, modifier: Modifier = Modifier) = Layout(
    { labels.forEachIndexed { index, label -> key(index) { Slot(label, isSelected(index), isTaken(index)) { onClick(index) } } } }, modifier,
) { measurables, constraints ->
    val gap = 8.dp.roundToPx()
    val wide = measurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0
    val room = if (constraints.hasBoundedWidth) constraints.maxWidth else (wide + gap) * measurables.size
    val columns = ((room + gap) / (wide + gap).coerceAtLeast(1)).coerceAtLeast(1)
    val cell = (room - gap * (columns - 1)) / columns
    val placed = measurables.map { it.measure(Constraints(minWidth = cell, maxWidth = cell)) }
    val tall = placed.maxOfOrNull { it.height } ?: 0
    val rows = (placed.size + columns - 1) / columns
    layout(room, (tall * rows + gap * (rows - 1)).coerceAtLeast(0)) {
        placed.forEachIndexed { i, p -> p.placeRelative((cell + gap) * (i % columns), (tall + gap) * (i / columns)) }
    }
}

@Composable
private fun Slot(label: String, on: Boolean, taken: Boolean, onClick: () -> Unit) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val haptics = LocalHapticFeedback.current
    val touch = rememberTouch(!taken, SpotlightPreset.OpaqueSmall1, follow = false, letGoOnScroll = true)
    val spot = rememberSpot()
    val grown = animateFloatAsState(if (on) 1f else 0f, if (on) tween(380) else tween(220))
    val written = animateFloatAsState(if (on) 1f else 0f, if (on) tween(260, 140) else tween(80))
    val ink by animateColorAsState(if (on) scheme.onAccent else scheme.ink, tween(180))
    val surface = if (taken) Modifier else Modifier.touchable(touch).solidSurface(touch, ContinuousRoundedShape(14.dp), LayerColors.button)
        .trackSpot(spot).drawBehind { drawFlood(spot, scheme.accent, grown.value) }
    Box(
        surface.toggleable(on, remember { MutableInteractionSource() }, null, enabled = !taken, role = Role.Checkbox) {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onClick()
        }.semantics { if (taken) stateDescription = words.taken }.heightIn(min = 44.dp).padding(horizontal = 14.dp),
        Alignment.Center,
    ) {
        Text(label, Modifier.graphicsLayer { alpha = if (taken) 0.34f else 1f }, color = ink, fontSize = TextSizes.Small, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
        Canvas(Modifier.align(Alignment.TopEnd).offset(8.dp, 6.dp).size(10.dp)) { drawTick(ink, written.value, 0.72.dp.toPx(), arcLine(1.8.dp.toPx())) }
    }
}

package io.github.dzhz.ui.media

import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.readableOn

/**
 * 热力格：一行一个名字，颜色越深越多。给了 [onPick] 能点，也能按住横着划，那一列亮起来、其余退淡。
 *
 * @param columns 每列的名字，写在最上面
 * @param value 第几行第几列，0 到 1
 * @param text 格子里写的数，不写就空着
 * @param picked 哪几列亮着，空的是都亮
 */
@Composable
fun HeatGrid(
    rows: List<String>, columns: List<String>, value: (Int, Int) -> Float, modifier: Modifier = Modifier, color: Color = DzhzTheme.colors.accent, text: (Int, Int) -> String = { _, _ -> "" },
    picked: IntRange = IntRange.EMPTY, marked: Int = -1, labelWidth: Dp = 60.dp, onPick: ((Int) -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val pick by rememberUpdatedState(onPick)
    val sweep = if (onPick == null) Modifier else Modifier.ownsHorizontalDrag().sweepAcross(columns.size) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); pick?.invoke(it) }
    val seen = columns.indices.map { c -> key(c) { animateFloatAsState(if (picked.isEmpty() || c in picked) 1f else 0.34f, tween(220)) } }
    val card = LayerColors.card
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(labelWidth))
            Row(Modifier.weight(1f).then(sweep)) {
                columns.forEachIndexed { c, name ->
                    val on = c in picked
                    Box(
                        Modifier.weight(1f).height(26.dp).then(if (onPick == null) Modifier else Modifier.selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton) { onPick(c) })
                            .drawBehind { if (c == marked) drawCircle(scheme.accent, 2.dp.toPx(), Offset(center.x, size.height - 2.dp.toPx())) },
                        Alignment.Center,
                    ) { Text(name, color = if (on) scheme.accent else scheme.muted, fontSize = 11.sp, fontWeight = if (on || c == marked) FontWeight.Medium else FontWeight.Normal, maxLines = 1) }
                }
            }
        }
        rows.forEachIndexed { r, name ->
            Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.width(labelWidth).padding(end = 8.dp), style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.weight(1f).then(sweep)) {
                    for (c in columns.indices) {
                        val share = value(r, c).coerceIn(0f, 1f)
                        // 混好再画，淡的也不发灰
                        val fill = lerp(card, color, 0.08f + 0.82f * share)
                        Box(
                            Modifier.weight(1f).fillMaxHeight().padding(1.5.dp).graphicsLayer { alpha = seen[c].value }.clip(ContinuousRoundedShape(8.dp)).background(Brush.verticalGradient(listOf(lerp(fill, Color.White, 0.1f), fill)))
                                .then(if (onPick == null) Modifier else Modifier.clearAndSetSemantics { }.clickable(remember { MutableInteractionSource() }, null) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onPick(c) }),
                            Alignment.Center,
                        ) { text(r, c).takeIf { it.isNotBlank() }?.let { Text(it, color = readableOn(fill, if (share > 0.5f) Color.White else color), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1) } }
                    }
                }
            }
        }
    }
}

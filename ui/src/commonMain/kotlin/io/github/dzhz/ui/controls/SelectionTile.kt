package io.github.dzhz.ui.controls

import androidx.compose.foundation.Canvas
import io.github.dzhz.ui.feedback.drawTick
import io.github.dzhz.ui.feedback.arcLine
import io.github.dzhz.ui.input.appSinkFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateFloatAsState
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners

/** 弹窗里一组选项的白卡片；弹窗底色要用 `surface`，卡片才分得出来。 */
@Composable
fun AppOptionGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(LayerColors.card),
        content = content,
    )
}

/** [AppOptionGroup] 里的一行多选：选中时主题色字和右侧小勾，长短不一的文字也排得齐。 */
@Composable
fun AppCheckRow(text: String, selected: Boolean, onClick: () -> Unit) {
    val primary = DzhzTheme.colors.accent
    val haptics = LocalHapticFeedback.current
    val written = animateFloatAsState(if (selected) 1f else 0f, if (selected) tween(260) else tween(110))
    val content by animateColorAsState(if (selected) primary else DzhzTheme.colors.ink, tween(160), label = "rowInk")
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(selected, remember { MutableInteractionSource() }, appSinkFeedback(sink = false), role = Role.Checkbox) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = DzhzTheme.type.small,
            fontWeight = FontWeight.Medium,
            color = content,
            modifier = Modifier.weight(1f),
        )
        Canvas(Modifier.padding(start = 8.dp).size(18.dp)) { drawTick(primary, written.value, 1.dp.toPx(), arcLine(2.2.dp.toPx())) }
    }
}

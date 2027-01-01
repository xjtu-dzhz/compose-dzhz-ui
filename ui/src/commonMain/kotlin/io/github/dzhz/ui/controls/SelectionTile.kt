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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners

/**
 * 一组选项合成的一张卡片，里面放几行 [AppCheckRow]。底下的颜色要比卡片深一级（页面、弹层的底都是），才分得出来。
 * 只能选一项的，[modifier] 里加 `selectableGroup()`，读屏会念「第几项，共几项」。
 */
@Composable
fun AppOptionGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(LayerColors.card),
        content = content,
    )
}

/**
 * [AppOptionGroup] 里的一行：选中时主题色字和右侧小勾，长短不一的文字也排得齐。
 *
 * @param note 文字下面一句说明
 * @param multiple 能选好几项；`false` 是这一组里只能选一项，样子一样，读屏念成单选
 */
@Composable
fun AppCheckRow(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    note: String = "",
    multiple: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val written = animateFloatAsState(if (selected) 1f else 0f, if (selected) tween(260) else tween(110))
    val ink by animateColorAsState(if (selected) colors.accent else colors.ink, tween(160), label = "rowInk")
    val source = remember { MutableInteractionSource() }
    val feedback = appSinkFeedback(sink = false)
    val press = {
        if (multiple || !selected) haptics.performHapticFeedback(if (selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        onClick()
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (multiple) Modifier.toggleable(selected, source, feedback, enabled, Role.Checkbox) { press() }
                else Modifier.selectable(selected, source, feedback, enabled, Role.RadioButton, press),
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(text, color = ink, style = DzhzTheme.type.small, fontWeight = FontWeight.Medium)
            if (note.isNotBlank()) Text(note, color = colors.muted, style = DzhzTheme.type.note)
        }
        Canvas(Modifier.padding(start = 8.dp).size(18.dp)) { drawTick(colors.accent, written.value, 1.dp.toPx(), arcLine(2.2.dp.toPx())) }
    }
}

/** 单独一句要勾选的话，例如「同时删除缓存」「已经核对过」：勾选框在前，整行可点，没有底色。 */
@Composable
fun AppCheckLine(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(checked, remember { MutableInteractionSource() }, null, enabled, Role.Checkbox) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(it)
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        AppCheckbox(checked, null, enabled = enabled)
        Text(text, Modifier.weight(1f).graphicsLayer { alpha = if (enabled) 1f else 0.42f }, style = DzhzTheme.type.small)
    }
}

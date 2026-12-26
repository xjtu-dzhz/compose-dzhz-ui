package io.github.dzhz.ui.controls

import io.github.dzhz.ui.surface.trackSpot
import io.github.dzhz.ui.surface.rememberSpot
import io.github.dzhz.ui.surface.drawFlood
import io.github.dzhz.ui.surface.Spot
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.input.appSinkFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.state.ToggleableState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.feedback.arcLine
import io.github.dzhz.ui.feedback.drawTick

/**
 * 圆形勾选框：平时是一颗浅底的圆，按下微缩；选中时颜色从手指处漫满，再写一个对勾（和刷新、提交完成是同一笔）。
 *
 * @param onCheckedChange 给 null 时只画样子，点击由整行处理
 */
@Composable
fun AppCheckbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) =
    AppCheckbox(if (checked) ToggleableState.On else ToggleableState.Off, onCheckedChange?.let { { it(!checked) } }, modifier, enabled)

/** 勾选框带一句话：「同时删除文件」。点字也能勾，读屏念成一项。 */
@Composable
fun AppCheckbox(
    checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, color: Color = DzhzTheme.colors.ink, style: TextStyle = DzhzTheme.type.small,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier.clip(ContinuousRoundedShape(Corners.Block)).toggleable(checked, remember { MutableInteractionSource() }, appSinkFeedback(sink = false), enabled, Role.Checkbox) {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onCheckedChange(it)
        }.heightIn(min = 40.dp).padding(horizontal = 6.dp, vertical = 6.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        AppCheckbox(checked, null, enabled = enabled)
        Text(label, Modifier.weight(1f, fill = false), color = if (enabled) color else DzhzTheme.colors.faint, style = style)
    }
}

/** 「全选」这种能选中一部分的：[ToggleableState.Indeterminate] 画一道短横。 */
@Composable
fun AppCheckbox(state: ToggleableState, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val checked = state != ToggleableState.Off
    val partly = animateFloatAsState(if (state == ToggleableState.Indeterminate) 1f else 0f, tween(180))
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fill = animateFloatAsState(if (checked) 1f else 0f, spring(if (checked) 0.62f else 1f, 480f))
    val written = animateFloatAsState(if (checked) 1f else 0f, if (checked) tween(260, 80, LinearOutSlowInEasing) else tween(110))
    val scale = animateFloatAsState(if (pressed) 0.86f else 1f, spring(0.55f, 520f))
    val toggle = if (onClick == null) Modifier else Modifier.triStateToggleable(state, source, null, enabled, Role.Checkbox) {
        haptics.performHapticFeedback(if (state == ToggleableState.On) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        onClick()
    }
    val spot = rememberSpot()
    val rest = LayerColors.button
    val dark = LocalIsDarkTheme.current
    Canvas(
        modifier.trackSpot(spot).then(toggle).size(24.dp).graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = if (enabled) 1f else 0.4f
        },
    ) {
        drawCheckGround(spot, rest, scheme.accent, scheme.ink, dark, fill.value.coerceIn(0f, 1f))
        val part = partly.value
        if (part < 1f) drawTick(scheme.onAccent, written.value * (1f - part), 0.92.dp.toPx(), arcLine(2.2.dp.toPx()))
        if (part > 0f) {
            val half = 4.6.dp.toPx() * part * written.value
            drawLine(scheme.onAccent, Offset(center.x - half, center.y), Offset(center.x + half, center.y), 2.2.dp.toPx(), StrokeCap.Round)
        }
    }
}

/** 勾选、单选的底：没选是一颗浅底的圆，选中时主色从 [spot] 漫开，漫满后上沿有光。 */
internal fun DrawScope.drawCheckGround(spot: Spot, rest: Color, accent: Color, ink: Color, dark: Boolean, on: Float) {
    val r = size.minDimension / 2f - 1.dp.toPx()
    val box = Rect(center, r)
    val path = Path().apply { addOval(box) }
    if (on < 1f) {
        drawSolid(path, box, rest, solid = false, dark = dark)
        drawPath(path, ink, 0.07f * (1f - on))
    }
    if (on > 0f) clipPath(path) { drawFlood(spot, accent, on) }
    if (on > 0.6f) drawSolid(path, box, accent, solid = true, dark = dark, alpha = (on - 0.6f) / 0.4f)
}

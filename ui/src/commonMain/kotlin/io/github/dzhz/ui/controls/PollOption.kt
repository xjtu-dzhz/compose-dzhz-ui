package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.input.appSinkFeedback
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.feedback.arcLine
import io.github.dzhz.ui.feedback.drawTick
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.surface.AppInsetColor
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.drawFlood
import io.github.dzhz.ui.surface.rememberSpot
import io.github.dzhz.ui.surface.trackSpot
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * 投票的一项。没投时是一格选项；投下去那一下，颜色从手指处漫过整条，再退回到它真实占的比例，百分比同时滚出来。
 *
 * @param share 占多少，0 到 1；null 是还不给看
 * @param note 写在百分比前面，例如「12 票」
 * @param leading 现在领先的那项，字加粗；和是不是自己投的无关
 */
@Composable
fun PollOption(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, share: Float? = null, leading: Boolean = false, enabled: Boolean = true, note: String = "") {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val calm = LocalReducedEffects.current
    val spot = rememberSpot()
    val source = remember { MutableInteractionSource() }
    val grown = animateFloatAsState(share?.coerceIn(0f, 1f) ?: 0f, if (calm) snap() else spring(1f, 90f, 0.001f))
    val written = animateFloatAsState(if (selected) 1f else 0f, if (selected) tween(260, 240) else tween(110))
    val wash = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    var last by remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        val fresh = selected && !last
        last = selected
        if (!fresh || calm) { fade.snapTo(0f); return@LaunchedEffect }
        wash.snapTo(0f)
        fade.snapTo(1f)
        launch { wash.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
        fade.animateTo(0f, tween(420, 260))
    }
    val shape = ContinuousRoundedShape(Corners.Menu)
    Row(
        modifier.pressScale(source, 0.985f).fillMaxWidth().clip(shape).background(AppInsetColor).trackSpot(spot)
            .drawBehind {
                val edge = size.width * grown.value
                val hue = if (selected) scheme.accent else scheme.ink
                if (edge > 0.5f) {
                    // 从淡到深，前沿自己是圆的
                    val r = Corners.Menu.toPx()
                    drawRoundRect(Brush.horizontalGradient(listOf(hue.copy(alpha = if (selected) 0.13f else 0.05f), hue.copy(alpha = if (selected) 0.36f else 0.13f)), 0f, edge), size = Size(edge, size.height), cornerRadius = CornerRadius(minOf(r, edge / 2f)))
                }
                drawFlood(spot, scheme.accent, wash.value, 0.36f * fade.value)
            }
            .selectable(selected, source, appSinkFeedback(sink = false), enabled, Role.RadioButton) { haptics.performHapticFeedback(HapticFeedbackType.ToggleOn); onClick() }
            .heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f, fill = false), color = scheme.ink, fontSize = TextSizes.Body, fontWeight = if (leading) FontWeight.SemiBold else FontWeight.Normal)
            Canvas(Modifier.size(16.dp)) { drawTick(scheme.accent, written.value, 1.dp.toPx(), arcLine(2.2.dp.toPx())) }
        }
        if (note.isNotBlank()) Text(note, color = scheme.muted, style = DzhzTheme.type.note)
        if (share != null) RollText("${(share * 100).roundToInt()}%", color = scheme.ink, fontSize = TextSizes.Small, fontWeight = if (leading) FontWeight.SemiBold else FontWeight.Medium)
    }
}

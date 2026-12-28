package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.fields.hexOf
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.launch

/**
 * 一排现成的颜色，点一下就选好；放不下时横着滑。选中的圈只有一个，走的时候像水珠一样拉长。
 *
 * @param selected 现在是哪个；不在这一排里、又没有 [onAuto] 时不画圈
 * @param onAuto 给了就在最前面多一颗「自动」，[selected] 是 null 时圈着它
 * @param label 颜色有名字时给，读屏念名字；不给念色号
 * @param more 给了就在最后多一颗彩虹圆点，点开完整的取色面板
 */
@Composable
fun SwatchRow(colors: List<Color>, selected: Color?, onSelect: (Color) -> Unit, modifier: Modifier = Modifier, onAuto: (() -> Unit)? = null, more: (() -> Unit)? = null, label: ((Int) -> String)? = null) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val haptics = LocalHapticFeedback.current
    val first = if (onAuto != null) 1 else 0
    val at = if (onAuto != null && selected == null) 0 else colors.indexOf(selected).let { if (it < 0) -1 else it + first }
    val hue = animateColorAsState(if (at < first) scheme.muted else colors[at - first], tween(260))
    // 左右两边各走各的：往哪边去，哪边先到，中间就拉长了
    val left = remember { Animatable(at.coerceAtLeast(0).toFloat()) }
    val right = remember { Animatable(at.coerceAtLeast(0).toFloat()) }
    val shown = animateFloatAsState(if (at >= 0) 1f else 0f, tween(180))
    LaunchedEffect(at) {
        if (at < 0) return@LaunchedEffect
        val to = at.toFloat()
        if (shown.value < 0.05f) { left.snapTo(to); right.snapTo(to); return@LaunchedEffect }
        val ahead = spring<Float>(0.86f, 640f)
        val behind = spring<Float>(0.8f, 260f)
        val goesRight = to > left.value
        launch { left.animateTo(to, if (goesRight) behind else ahead) }
        launch { right.animateTo(to, if (goesRight) ahead else behind) }
    }
    Row(
        modifier.horizontalScroll(rememberScrollState()).selectableGroup().drawWithContent {
            drawContent()
            if (shown.value > 0.01f) {
                // 和摆放时一样取整，不然越往后偏得越多
                val cell = CELL.roundToPx().toFloat()
                val r = 18.dp.toPx()
                val from = cell * (left.value + 0.5f) - r
                val to = cell * (right.value + 0.5f) + r
                drawRoundRect(hue.value, Offset(from, center.y - r), Size((to - from).coerceAtLeast(r * 2), r * 2), CornerRadius(r), Stroke(2.4.dp.toPx()), shown.value)
            }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tick = { haptics.performHapticFeedback(HapticFeedbackType.ToggleOn) }
        if (onAuto != null) Bead(SolidColor(LayerColors.button), at == 0, words.auto, { tick(); onAuto() }) { Text(words.autoMark, color = scheme.muted, fontSize = TextSizes.Note, fontWeight = FontWeight.Medium) }
        colors.forEachIndexed { i, color -> key(color.value) { Bead(SolidColor(color), i + first == at, label?.invoke(i) ?: words.swatch(hexOf(color)), { tick(); onSelect(color) }) } }
        if (more != null) Bead(Rainbow, false, words.moreColors, more, button = true)
    }
}

/** 一颗圆点：上沿一点柔光，选中时缩一点让开那个圈。 */
@Composable
private fun Bead(fill: Brush, on: Boolean, label: String, onClick: () -> Unit, button: Boolean = false, content: @Composable () -> Unit = {}) {
    val source = remember { MutableInteractionSource() }
    val scale = animateFloatAsState(if (on) 0.8f else 1f, spring(0.55f, 420f))
    Box(
        Modifier.size(CELL).then(
            if (button) Modifier.clickable(source, null, role = Role.Button, onClick = onClick) else Modifier.selectable(on, source, null, role = Role.RadioButton, onClick = onClick),
        ).semantics { contentDescription = label },
        Alignment.Center,
    ) {
        Box(
            Modifier.pressScale(source, 0.86f).size(30.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }.clip(ContinuousCapsule).background(fill).drawBehind {
                drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0f)), Offset(center.x, 0f), size.width * 0.72f))
            },
            Alignment.Center,
        ) { content() }
    }
}

private val CELL = 44.dp
private val Rainbow = Brush.sweepGradient(listOf(Brights.Rose, Brights.Amber, Brights.Green, Brights.Teal, Brights.Blue, Brights.Violet, Brights.Rose))

package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import io.github.dzhz.ui.surface.pressCells
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.motion.rememberSlide
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.drawSolid
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.roundToInt

/** 一排日期里的一天。[top] 是星期，[bottom] 是月份，每月一号才写，跨月时知道是哪个月。 */
@Immutable
class StripDay(val top: String, val day: String, val bottom: String = "")

/** 横着的一排日期，一块底滑到选中的那天，选中的在外面时自己滚进来。整月的用 `DayCalendar`。[today] 那天数字下面有一个小点。 */
@Composable
fun DayStrip(days: List<StripDay>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, today: Int = -1) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val dark = LocalIsDarkTheme.current
    val touch = rememberTouch(true, SpotlightPreset.OpaqueMedium1, follow = false, press = false, letGoOnScroll = true)
    val scroll = rememberScrollState()
    val slide = rememberSlide(if (selected in days.indices) selected else -1)
    // 系统字号很大时两位数比一格宽，格子跟着放宽
    val dayWide = DAY * (LocalDensity.current.fontScale / 1.4f).coerceAtLeast(1f)
    // 每天的宽度摆放时取整，这里也得取整，不然越往后偏得越多
    val cell = with(LocalDensity.current) { dayWide.roundToPx().toFloat() }
    var wide by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(selected, wide) {
        if (wide == 0 || selected !in days.indices) return@LaunchedEffect
        val to = (cell * (selected + 0.5f) - wide / 2f).roundToInt().coerceAtLeast(0)
        if (first) scroll.scrollTo(to) else scroll.animateScrollTo(to, spring(1f, 220f))
        first = false
    }
    Box(modifier.fillMaxWidth().onSizeChanged { wide = it.width }.ownsHorizontalDrag().horizontalScroll(scroll)) {
        Row(
            Modifier.selectableGroup().touchable(touch).pressCells(touch, 18.dp) { at, size ->
                val i = (at.x / cell).toInt()
                val gap = 2.dp.toPx()
                if (i !in days.indices || i == selected) null else Rect(i * cell + gap, 0f, (i + 1) * cell - gap, size.height)
            }.drawBehind {
                if (selected !in days.indices) return@drawBehind
                val gap = 2.dp.toPx()
                val r = 18.dp.toPx()
                val box = Rect(slide.col * cell + gap, 0f, (slide.col + 1f) * cell - gap, size.height)
                drawSolid(Path().apply { addContinuousRoundRect(box, r, r) }, box, scheme.accent, true, dark, touch = touch)
            },
        ) {
            days.forEachIndexed { i, day ->
                val on = i == selected
                val lit by animateFloatAsState(if (on) 1f else 0f, tween(200))
                val source = remember { MutableInteractionSource() }
                val soft = lerp(scheme.muted, scheme.onAccent.copy(alpha = 0.86f), lit)
                Column(
                    Modifier.width(dayWide).heightIn(min = 76.dp).padding(vertical = 4.dp).selectable(on, source, null, role = Role.RadioButton) { haptics.performHapticFeedback(HapticFeedbackType.ToggleOn); onSelect(i) }
                        .drawBehind { if (i == today) drawCircle(lerp(scheme.accent, scheme.onAccent, lit), 2.dp.toPx(), Offset(center.x, size.height - 7.dp.toPx())) }.pressScale(source, 0.9f),
                    Arrangement.Center, Alignment.CenterHorizontally,
                ) {
                    Text(day.top, color = soft, fontSize = 11.sp, maxLines = 1)
                    Text(day.day, color = lerp(scheme.ink, scheme.onAccent, lit), fontSize = TextSizes.Large, fontWeight = FontWeight.Medium, maxLines = 1)
                    Text(day.bottom.ifBlank { " " }, color = soft, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

private val DAY = 52.dp

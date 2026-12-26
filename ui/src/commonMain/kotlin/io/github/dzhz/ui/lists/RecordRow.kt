package io.github.dzhz.ui.lists

import androidx.compose.ui.platform.LocalDensity
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.surface.LayerColors
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.GlassSegmentedControlDefaults
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchLight
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * 可以切过去的几条记录：历史对话、最近打开。就是一条竖着的切换条：正开着的那条是一块浮起来的底，换一条时先伸过去再收拢。自己带底，不要再放进卡片。
 * 一次放一组；按日期分组时标题留给页面，各组各放一个。
 *
 * @param current 开着第几条，不在这一组给 -1
 * @param note 时间，或一句摘要
 * @param leading 最前面放图标、头像
 */
@Composable
fun <T> RecordRows(
    items: List<T>, current: Int, title: (T) -> String, note: (T) -> String, onClick: (T) -> Unit, modifier: Modifier = Modifier,
    onLongClick: ((T) -> Unit)? = null, trailing: (@Composable RowScope.(T) -> Unit)? = null, leading: (@Composable (T) -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    val here = current in items.indices
    val upper = remember { Animatable(current.coerceAtLeast(0).toFloat()) }
    val lower = remember { Animatable(current.coerceAtLeast(0).toFloat()) }
    val shown = animateFloatAsState(if (here) 1f else 0f, tween(200))
    LaunchedEffect(current) {
        if (!here) return@LaunchedEffect
        val to = current.toFloat()
        if (shown.value < 0.05f) { upper.snapTo(to); lower.snapTo(to); return@LaunchedEffect }
        // 朝前的那条边先走，后面那条跟上来
        val down = to > upper.value
        launch { upper.animateTo(to, spring(0.9f, if (down) 260f else 620f)) }
        launch { lower.animateTo(to, spring(0.9f, if (down) 620f else 260f)) }
    }
    // 字号调大时每条跟着高
    val tall = RECORD * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val touch = rememberTouch(light = SpotlightPreset.OpaqueMedium2, follow = false, press = false, letGoOnScroll = true)
    // 不能透：底下是它自己的影子
    val thumb = if (dark) GlassSegmentedControlDefaults.indicatorColor(dark).compositeOver(GlassSegmentedControlDefaults.containerColor(dark).compositeOver(scheme.page)) else LayerColors.card
    val still = rememberTouch(false, null, follow = false, press = false)
    Box(modifier.fillMaxWidth().touchable(touch).clip(ContinuousRoundedShape(Corners.Card)).background(GlassSegmentedControlDefaults.containerColor(dark)).padding(PAD)) {
        Spacer(
            Modifier.matchParentSize().layout { measurable, constraints ->
                val h = tall.toPx()
                val top = (minOf(upper.value, lower.value) * h).roundToInt()
                val high = ((maxOf(upper.value, lower.value) + 1f) * h).roundToInt() - top
                val placed = measurable.measure(Constraints.fixed(constraints.maxWidth, high.coerceAtLeast(0)))
                layout(constraints.maxWidth, constraints.maxHeight) { placed.place(0, top) }
            }.solidSurface(still, ContinuousRoundedShape(Corners.inside(Corners.Card, PAD)), thumb, elevation = 8.dp, raised = { shown.value }, shown = { shown.value }),
        )
        Spacer(Modifier.matchParentSize().touchLight(touch))
        Column {
            items.forEachIndexed { i, item ->
                val on = i == current
                val source = remember { MutableInteractionSource() }
                val lit by animateFloatAsState(if (on) 1f else 0f, tween(220))
                Row(
                    Modifier.fillMaxWidth().height(tall).appCombinedClickable(source, null, role = Role.Button, onClick = { if (!on) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick(item) }, onLongClick = onLongClick?.let { { it(item) } })
                        .semantics { selected = on }.pressScale(source, 0.97f).padding(start = 16.dp, end = if (trailing == null) 16.dp else 6.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    leading?.invoke(item)
                    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                        Text(title(item), color = lerp(scheme.ink.copy(alpha = 0.72f), scheme.ink, lit), fontSize = TextSizes.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (note(item).isNotBlank()) Text(note(item), color = lerp(scheme.muted, scheme.accent, lit), style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    trailing?.invoke(this, item)
                }
            }
        }
    }
}

private val RECORD = 64.dp
private val PAD = 4.dp

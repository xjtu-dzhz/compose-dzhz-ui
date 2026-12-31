package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.TextSizes
import io.github.dzhz.ui.surface.pressCells
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.effect.PrivateContent
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.motion.rememberSlide
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.ui.graphics.lerp
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.drawSolid
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.Corners

/**
 * 一个数字。[private] 给了就按那一类遮住，点一下揭开（见 `PrivateContent`）。
 *
 * [emphasized] 让数字一直用 [color] 上色，没给颜色就用主题色，不用等选中。一排里只给最要紧的那一两个，全都强调就看不出主次了。
 */
@Immutable
class StatItem(
    val label: String, val value: String, val color: Color = Color.Unspecified, val private: PrivacyKind? = null, val emphasized: Boolean = false,
)

/**
 * 几个并排的数字合成一张卡，数字是主角：三餐花费、各类反馈有几条。
 * 给了 [onSelect] 就能点：一块淡色的底滑到那一格，数字放大变色，旁边的退后；再点一次取消，回调给 -1。
 *
 * @param selected 选中了第几格，-1 是没有
 * 数字太长、一格放不下时整个缩小，不截断。
 *
 * @param plain 不带底：已经放在一张卡里时用
 */
@Composable
fun StatTiles(items: List<StatItem>, modifier: Modifier = Modifier, selected: Int = -1, plain: Boolean = false, onSelect: ((Int) -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val dark = LocalIsDarkTheme.current
    val touch = rememberTouch(onSelect != null, SpotlightPreset.OpaqueMedium1, follow = false, press = false, letGoOnScroll = true)
    val card = LayerColors.card
    val slide = rememberSlide(if (selected in items.indices) selected else -1)
    val hue = animateColorAsState(items.getOrNull(selected)?.color?.takeOrElse { scheme.accent } ?: scheme.accent, tween(260))
    Row(
        (if (onSelect != null) modifier.selectableGroup() else modifier).fillMaxWidth().then(if (plain) Modifier else Modifier.clip(ContinuousRoundedShape(Corners.Card)).background(card).padding(8.dp))
            .touchable(touch).pressCells(touch, 18.dp) { at, size ->
                val wide = size.width / items.size.coerceAtLeast(1)
                val i = (at.x / wide).toInt()
                if (onSelect == null || i !in items.indices || i == selected) null else Rect(Offset(i * wide, 0f), Size(wide, size.height))
            }.drawBehind {
                if (slide.shown <= 0.01f || items.isEmpty()) return@drawBehind
                val wide = size.width / items.size
                val r = 18.dp.toPx()
                val box = Rect(Offset(slide.col * wide, 0f), Size(wide, size.height))
                drawSolid(Path().apply { addContinuousRoundRect(box, r, r) }, box, lerp(card, hue.value, if (dark) 0.22f else 0.12f), false, dark, slide.shown, touch = touch)
            },
    ) {
        items.forEachIndexed { i, item ->
            val pick: (() -> Unit)? = onSelect?.let { choose ->
                {
                    haptics.performHapticFeedback(if (i == selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    choose(if (i == selected) -1 else i)
                }
            }
            StatCell(item, i == selected, selected in items.indices && i != selected, plain, pick, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCell(item: StatItem, on: Boolean, back: Boolean, plain: Boolean, onClick: (() -> Unit)?, modifier: Modifier) {
    val scheme = DzhzTheme.colors
    val hue = item.color.takeOrElse { scheme.accent }
    val source = remember { MutableInteractionSource() }
    val scale = animateFloatAsState(if (on) 1.14f else if (back) 0.82f else 1f, spring(0.62f, 380f))
    val seen = animateFloatAsState(if (back) 0.5f else if (onClick != null && item.value == "0" && !on) 0.36f else 1f, tween(240))
    val ink by animateColorAsState(if (on || item.emphasized) hue else scheme.ink, tween(240))
    Column(
        modifier.then(if (onClick == null) Modifier else Modifier.selectable(on, source, null, role = Role.Tab, onClick = onClick)).heightIn(min = if (plain) 56.dp else 72.dp).padding(horizontal = 6.dp, vertical = 10.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        val figure = @Composable { RollText(
            item.value, Modifier.shrinkToFit().pressScale(source, 0.92f).graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = seen.value },
            color = ink, fontSize = TextSizes.Title, fontWeight = FontWeight.Medium,
        ) }
        if (item.private == null) figure() else PrivateContent(item.private, item.label, color = ink, content = figure)
        Row(Modifier.graphicsLayer { alpha = if (back) 0.6f else 1f }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            if (item.color.isSpecified) Dot(item.color, size = 7.dp)
            Text(item.label, color = scheme.muted, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** 先按不限宽量，超出给的宽度就等比缩小，占的地方也跟着小。 */
internal fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val content = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val fit = if (constraints.hasBoundedWidth && content.width > constraints.maxWidth) constraints.maxWidth / content.width.toFloat() else 1f
    val width = (content.width * fit).roundToInt()
    layout(width, content.height) {
        content.placeWithLayer((width - content.width) / 2, 0) { scaleX = fit; scaleY = fit }
    }
}

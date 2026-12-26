package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.feedback.arcLine
import io.github.dzhz.ui.feedback.drawTick
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.PressGround
import io.github.dzhz.ui.surface.drawFlood
import io.github.dzhz.ui.surface.rememberSpot
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.trackSpot
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

/** 一个座位现在怎样。[Booked]、[Away] 都是我的，只是人还没到、刚走开。 */
enum class SeatState { Free, Taken, Mine, Booked, Away }

/**
 * 座位的一套颜色。[SeatCell] 用它，自己画座位图时也从这里取，同一个座位在列表里和图上才是一个颜色。
 * 都是实色，直接填；上面写白字。
 *
 * @property waiting 我的、人不在：还没签到，或者暂离
 */
@Immutable
class SeatColors private constructor(val free: Color, val taken: Color, val mine: Color, val waiting: Color, val selected: Color, val favorite: Color) {
    fun of(state: SeatState): Color = when (state) {
        SeatState.Free -> free
        SeatState.Taken -> taken
        SeatState.Mine -> mine
        SeatState.Booked, SeatState.Away -> waiting
    }

    companion object {
        val current: SeatColors
            @Composable get() {
                val dark = LocalIsDarkTheme.current
                val primary = DzhzTheme.colors.accent
                return remember(dark, primary) {
                    // 比 Brights 里的琥珀偏橙、深一点，白字压得住又不发棕
                    val amber = Color(0xFFDC7A10)
                    SeatColors(
                        free = if (dark) lerp(Brights.Green, Color.Black, 0.1f) else Brights.Green, taken = if (dark) Color(0xFF45454A) else Color(0xFFC3C8D0),
                        mine = amber, waiting = if (dark) lerp(amber, Color.Black, 0.35f) else lerp(amber, Color.White, 0.4f), selected = primary, favorite = Brights.Amber,
                    )
                }
            }
    }
}

/**
 * 座位列表里的一格。空着的有底、能选；有人的没有底、字淡下去，点不动，仍能长按；我的那个是实色，离开时淡一档。
 * 收藏的左上角一颗星，选中时主色从手指处漫开、右上角写一个对勾。哪种情况都一样高，位置不动。
 *
 * 和 [SlotPicker] 的分别：那个只分「能选」和「约满」，给一组名字就排好整片，能选好几个；这个还要分出我的、暂离、收藏，
 * 一格一格给，放进惰性网格，几百个座位也不卡。
 *
 * @param onClick 有人的座位不会调
 * @param onLongClick 一般是收藏、取消收藏，哪种座位都能长按
 */
@Composable
fun SeatCell(
    label: String, state: SeatState, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false, favorite: Boolean = false, enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current.seat
    val dark = LocalIsDarkTheme.current
    val colors = SeatColors.current
    val haptics = LocalHapticFeedback.current
    val taken = state == SeatState.Taken
    val able = enabled && (!taken || onLongClick != null)
    val touch = rememberTouch(able, SpotlightPreset.OpaqueSmall1, follow = false, letGoOnScroll = true)
    val spot = rememberSpot()
    val grown = animateFloatAsState(if (selected) 1f else 0f, if (selected) tween(380) else tween(220))
    val written = animateFloatAsState(if (selected) 1f else 0f, if (selected) tween(260, 140) else tween(80))
    val solid = state == SeatState.Mine
    val rest = LayerColors.card
    val fill by animateColorAsState(
        when (state) {
            SeatState.Free, SeatState.Taken -> lerp(LayerColors.card, colors.free, if (dark) 0.24f else 0.2f)
            SeatState.Mine -> colors.mine
            SeatState.Booked, SeatState.Away -> lerp(LayerColors.card, colors.mine, if (dark) 0.34f else 0.24f)
        }, tween(220),
    )
    val ink by animateColorAsState(
        when {
            selected -> scheme.onAccent
            solid -> Color.White
            taken -> scheme.ink
            state == SeatState.Free -> lerp(colors.free, scheme.ink, if (dark) 0.35f else 0.5f)
            else -> lerp(colors.mine, scheme.ink, if (dark) 0.35f else 0.45f)
        }, tween(180),
    )
    val shape = ContinuousRoundedShape(Corners.Block)
    val ground = if (taken && !selected) Modifier.touchable(touch) else
        Modifier.touchable(touch).solidSurface(touch, shape, fill, solid).trackSpot(spot).drawBehind { drawFlood(spot, scheme.accent, grown.value) }
    Box(
        modifier.then(ground).appCombinedClickable(
            remember { MutableInteractionSource() }, null, able, role = Role.Button,
            onLongClick = onLongClick?.let { act -> { haptics.performHapticFeedback(HapticFeedbackType.LongPress); act() } },
        ) {
            if (taken) return@appCombinedClickable
            haptics.performHapticFeedback(if (selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onClick()
        }.semantics {
            this.selected = selected
            val now = when (state) { SeatState.Free -> words.free; SeatState.Taken -> words.taken; SeatState.Mine -> words.mine; SeatState.Booked -> words.booked; SeatState.Away -> words.away }
            stateDescription = listOfNotNull(now, words.favorite.takeIf { favorite }).joinToString()
        }.fillMaxWidth().heightIn(min = 48.dp),
        Alignment.Center,
    ) {
        if (taken && !selected) PressGround(touch, shape)
        Text(
            label, Modifier.padding(horizontal = 4.dp).graphicsLayer { alpha = if (taken && !selected) 0.34f else 1f }, color = ink, fontSize = TextSizes.Small,
            fontWeight = if (taken) FontWeight.Normal else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (favorite) Icon(SoftIcons.Star.solid, null, Modifier.align(Alignment.TopStart).offset(4.dp, 4.dp).size(11.dp), tint = if (selected || solid) Color.White else colors.favorite)
        val mark = when (state) { SeatState.Booked -> SoftIcons.Calendar; SeatState.Away -> SoftIcons.Pending; else -> null }
        if (mark != null && !selected) Icon(mark.outline, null, Modifier.align(Alignment.TopEnd).offset((-4).dp, 4.dp).size(12.dp), tint = ink)
        Canvas(Modifier.align(Alignment.TopEnd).offset((-5).dp, 5.dp).size(10.dp)) { drawTick(ink, written.value, 0.72.dp.toPx(), arcLine(1.8.dp.toPx())) }
    }
}

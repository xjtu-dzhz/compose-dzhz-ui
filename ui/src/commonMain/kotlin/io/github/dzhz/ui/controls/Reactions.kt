package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.theme.TextSizes

/** 一排表情，就是一条 [FloatingTools]：点一下，或者按住滑到想要的那个再松手。点过的底下有一小块淡色，再点撤回。能放进长按预览的上排。 */
@Composable
fun EmojiRow(emojis: List<String>, isPicked: (Int) -> Boolean, onPick: (Int) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val haptics = LocalHapticFeedback.current
    FloatingTools(
        emojis.mapIndexed { i, emoji ->
            val on = isPicked(i)
            // 不能再选时，自己选过的仍能撤回
            FloatingTool(emoji, emoji, on, enabled || on) { haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn); onPick(i) }
        },
        modifier,
    )
}

/** 一个表情和它的数：「🎉 2」。点一下加上自己那份、再点撤回；[onToggle] 不给就只是看的，那时没有光。 */
@Composable
fun ReactionChip(emoji: String, count: Int, picked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onToggle: (() -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val ink by animateColorAsState(if (picked) scheme.accent else scheme.muted, tween(220))
    val pop = remember { Animatable(1f) }
    var last by remember { mutableStateOf(picked) }
    LaunchedEffect(picked) { val rises = picked && !last; last = picked; if (rises) { pop.animateTo(1.35f, tween(110)); pop.animateTo(1f, spring(0.4f, 460f)) } else pop.snapTo(1f) }
    val face: @Composable RowScope.() -> Unit = {
        Text(emoji, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }, fontSize = TextSizes.Small)
        RollText("$count", color = ink, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium)
    }
    if (onToggle == null) Row(
        modifier.clip(ContinuousCapsule).background(LayerColors.button).heightIn(min = 32.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically, face,
    ) else SocialCapsule(
        picked, rememberTouch(enabled || picked, SpotlightPreset.OpaqueSmall1, letGoOnScroll = true), modifier,
        Modifier.toggleable(picked, remember { MutableInteractionSource() }, null, enabled || picked, Role.Checkbox) { haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); onToggle() }, face,
    )
}

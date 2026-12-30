package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.surface.PressGround
import io.github.dzhz.ui.surface.touchable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes

/**
 * 赞。点亮时颜色灌满、图标弹一下，数字跟着滚；首次进来就赞过的不弹，请求失败退回来直接回原样。
 *
 * @param vertical 竖着放在一条评论右边的：图标在上、数在下，没有底
 * @param enabled 不能赞时，自己赞过的仍能撤回
 */
@Composable
fun LikeButton(liked: Boolean, count: Int, onToggle: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, vertical: Boolean = false, onLongClick: (() -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val haptics = LocalHapticFeedback.current
    val usable = enabled || liked
    val ink by animateColorAsState(if (liked) scheme.accent else scheme.muted, tween(240))
    val source = remember { MutableInteractionSource() }
    // 只认本次点击后宿主立即接受的切换。拒绝后丢弃意图，后续数据刷新不补振。
    var requested by remember { mutableStateOf<Boolean?>(null) }
    requested?.let { target ->
        SideEffect {
            requested = null
            if (target == liked) haptics.performHapticFeedback(if (liked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        }
    }
    val tap = Modifier.appCombinedClickable(source, null, usable, role = Role.Button, onLongClick = onLongClick) {
        requested = !liked
        onToggle()
    }.semantics {
        contentDescription = if (count > 0) "${words.like} $count" else words.like
        if (liked) stateDescription = words.liked
    }
    val text = if (count > 0) "$count" else words.like
    if (vertical) {
        val touch = rememberTouch(usable, SpotlightPreset.OpaqueSmall1, follow = false, letGoOnScroll = true)
        Box(modifier.touchable(touch).then(tap).defaultMinSize(44.dp, 48.dp), Alignment.Center) {
            PressGround(touch, ContinuousRoundedShape(Corners.Block), if (liked) scheme.accent else Color.Unspecified)
            Column(Modifier.padding(vertical = 4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                FillIcon(SoftIcons.Thumb, liked, null, size = 21.dp)
                RollText(text, Modifier.clearAndSetSemantics { }, color = ink, fontSize = TextSizes.Note)
            }
        }
    } else SocialCapsule(liked, rememberTouch(usable, SpotlightPreset.OpaqueSmall1, letGoOnScroll = true), modifier, tap) {
        FillIcon(SoftIcons.Thumb, liked, null, size = 20.dp)
        RollText(text, Modifier.clearAndSetSemantics { }, color = ink, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium)
    }
}

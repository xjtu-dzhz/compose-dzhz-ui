package io.github.dzhz.ui.controls

import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.PressGround
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners

/** 功能格角落里的小图标，[AppTile] 的 `inside` 用。 */
@Immutable
class MiniIcon(val icon: ImageVector, val color: Color)

/**
 * 功能格：上面图标、下面名字，一行摆几个由外面的网格定。按住时图标缩一下弹回，格子里亮一团柔光。
 *
 * @param badge 未读数，底板在那里真挖掉一圈，看完了数字缩没、缺口合上
 * @param art 自己画图标：网络图、彩色图案，占满 48dp 的一格；给了就不画 [icon] 的底板
 * @param inside 这一格是个文件夹：不画 [icon]，直接摆里面的前四个，和手机桌面一样
 */
@Composable
fun AppTile(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = DzhzTheme.colors.accent,
    badge: Int = 0,
    inside: List<MiniIcon> = emptyList(),
    onLongClick: (() -> Unit)? = null,
    art: (@Composable () -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val source = remember { MutableInteractionSource() }
    val cut = animateFloatAsState(if (badge > 0) 1f else 0f, spring(0.72f, 420f))
    // 清零时数字还在，跟着缺口一起缩没
    var shown by remember { mutableIntStateOf(badge) }
    if (badge > 0 && shown != badge) shown = badge
    val touch = rememberTouch(light = SpotlightPreset.OpaqueMedium1, follow = false, press = false, letGoOnScroll = true)
    Box(
        modifier.touchable(touch).appCombinedClickable(source, null, role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .semantics { if (badge > 0) stateDescription = words.unread(badge) else if (inside.isNotEmpty()) stateDescription = words.entries(inside.size) },
        propagateMinConstraints = true,
    ) {
    PressGround(touch, ContinuousRoundedShape(Corners.Menu))
    Column(
        Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.pressScale(source, 0.88f).padding(horizontal = 8.dp).padding(top = 5.dp)) {
            val hole = Modifier.cutCorner(12.dp, 3.dp) { cut.value }
            if (art != null) Box(hole.size(48.dp), Alignment.Center) { art() }
            else if (inside.isEmpty()) IconTile(icon, color, hole, 48.dp)
            else Box(hole.size(48.dp).clip(ContinuousRoundedShape(48.dp * 0.32f)).background(LayerColors.button), Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    inside.take(4).chunked(2).forEach { pair -> Row(Modifier.width(33.dp), Arrangement.spacedBy(3.dp)) { for (mini in pair) IconTile(mini.icon, mini.color, size = 15.dp) } }
                }
            }
            if (cut.value > 0.01f && shown > 0) Box(
                Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).graphicsLayer { scaleX = cut.value.coerceAtLeast(0f); scaleY = scaleX }
                    .defaultMinSize(18.dp, 18.dp).clip(ContinuousCapsule).background(scheme.danger).padding(horizontal = 5.dp),
                Alignment.Center,
            ) { RollText(if (shown > 99) "99+" else "$shown", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
        }
        Text(title, style = DzhzTheme.type.note, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    }
}

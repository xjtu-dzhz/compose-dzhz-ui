package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.appSinkFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.AppInsetColor
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.SemanticColors
import io.github.dzhz.ui.theme.TextSizes

/** 提示条是什么语气，圆点的颜色跟着它走。 */
enum class NoticeTone { Plain, Info, Success, Warning, Danger }

/**
 * 长在页面里的一句话：「没有网络，显示的是昨天的内容」一直在，事情解决了自己收起；第一次进来的说明给 [onClose]，关掉就不再出现。
 * 浮着的、说完就走的用 `BannerHost`。灰底加一颗彩色圆点；只有 [NoticeTone.Danger] 整条泛红。
 *
 * @param visible 收起时下面的内容平滑补上来，所以用它控制，不要用 `if` 拿掉
 * @param trailing 右边的动作：重试这类，用小号按钮
 * @param onClick 整条能点，去看详情；[onClickLabel] 给读屏
 */
@Composable
fun NoticeBar(
    text: String, modifier: Modifier = Modifier, visible: Boolean = true, tone: NoticeTone = NoticeTone.Plain, title: String? = null,
    onClose: (() -> Unit)? = null, trailing: (@Composable RowScope.() -> Unit)? = null,
    onClickLabel: String? = null, onClick: (() -> Unit)? = null,
) = AnimatedVisibility(
    visible, modifier,
    enter = expandVertically(spring(1f, 380f, IntSize(1, 1))) + fadeIn(tween(240, 60)), exit = shrinkVertically(spring(1f, 420f, IntSize(1, 1))) + fadeOut(tween(140)),
) {
    val semantic = SemanticColors.current
    val scheme = DzhzTheme.colors
    val hue = when (tone) {
        NoticeTone.Plain -> scheme.muted
        NoticeTone.Info -> semantic.info.foreground
        NoticeTone.Success -> semantic.success.foreground
        NoticeTone.Warning -> semantic.warning.foreground
        NoticeTone.Danger -> semantic.danger.foreground
    }
    val dot by animateColorAsState(hue, tween(300))
    val fill by animateColorAsState(if (tone == NoticeTone.Danger) semantic.danger.container else AppInsetColor, tween(300))
    Row(
        Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(fill)
            .then(if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier).heightIn(min = 48.dp)
            .padding(start = 16.dp, end = if (trailing != null || onClose != null) 6.dp else 16.dp, top = 6.dp, bottom = 6.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        if (tone != NoticeTone.Plain) Canvas(Modifier.size(8.dp)) { drawCircle(dot) }
        // 换一句话时由糊变清，不硬切
        SoftSwap(title to text, Modifier.weight(1f).padding(vertical = 5.dp), Alignment.CenterStart, 6.dp) { (head, line) ->
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) {
                if (!head.isNullOrBlank()) Text(head, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium)
                Text(line, color = if (head.isNullOrBlank()) scheme.ink else scheme.muted, style = DzhzTheme.type.note)
            }
        }
        trailing?.invoke(this)
        if (onClose != null) AppIconButton(onClose) { Icon(Glyphs.Close, LocalUiWords.current.dismissTip, Modifier.size(18.dp)) }
    }
}

package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.heightIn
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.appSinkFeedback
import androidx.compose.animation.core.spring
import io.github.dzhz.ui.surface.addContinuousRoundRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.SoftIcon
import io.github.dzhz.ui.feedback.arcLine
import io.github.dzhz.ui.feedback.drawTick
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.overlay.ElementAnchor
import io.github.dzhz.ui.overlay.rememberMorphSharedText
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.SemanticColors
import io.github.dzhz.ui.theme.TextSizes

/**
 * 收件箱里的一条，永远两行字、一样高：上面标题和时间，下面一句说明。
 * 没读的垫一层淡底，挨着的几条连成一片；读过的底淡掉、颜色从图标上褪掉。每条只管自己的底，读掉中间一条不会动到上下两条。
 * 办完了图标化开，原地写一个对勾。动作放左滑（`SwipeRow`）和长按里，不摆在行里。
 *
 * @param note 一句说明，长了省略；没有就写 [source]，不留空
 * @param source 哪一类来的，读屏会念
 * @param time 右边只放一样：平时是时间，快到期写「今天截止」并给 [urgent]
 * @param joinAbove 上面那条也没读：两条的底连上，中间不留圆角
 * @param joinBelow 下面那条也没读
 * @param anchor 这一行会长成详情时给它的锚点（外面挂 `morphSource`），标题那行字会一路飞过去
 */
@Composable
fun MessageRow(
    title: String,
    source: String,
    time: String,
    icon: SoftIcon,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String = "",
    unread: Boolean = false,
    joinAbove: Boolean = false,
    joinBelow: Boolean = false,
    done: Boolean = false,
    urgent: Boolean = false,
    anchor: ElementAnchor? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val source2 = remember { MutableInteractionSource() }
    val back = animateFloatAsState(if (unread) 1f else 0f, if (unread) spring(0.86f, 360f) else tween(220))
    val top = animateFloatAsState(if (unread && joinAbove) 0f else 1f, tween(320, easing = FastOutSlowInEasing))
    val low = animateFloatAsState(if (unread && joinBelow) 0f else 1f, tween(320, easing = FastOutSlowInEasing))
    val hue = animateFloatAsState(if (unread) 1f else 0f, tween(360))
    val gone = animateFloatAsState(if (done) 1f else 0f, tween(220))
    val written = animateFloatAsState(if (done) 1f else 0f, if (done) tween(320, 160) else tween(90))
    val full = rememberVectorPainter(icon.duo)
    val line = rememberVectorPainter(icon.outline)
    val shared = rememberMorphSharedText(anchor)
    val quiet = scheme.muted
    val check = SemanticColors.current.success.foreground
    Row(
        modifier.fillMaxWidth().heightIn(min = 68.dp)
            .drawBehind {
                val t = back.value
                if (t <= 0.01f) return@drawBehind
                val r = 21.dp.toPx()
                val dx = size.width * 0.012f * (1f - t)
                val dy = size.height * 0.05f * (1f - t)
                val shape = Path().apply { addContinuousRoundRect(Rect(dx, dy, size.width - dx, size.height - dy), r * top.value, r * low.value) }
                drawPath(shape, scheme.accent, 0.085f * t.coerceIn(0f, 1f))
            }
            .clip(ContinuousRoundedShape(21.dp))
            .appCombinedClickable(source2, appSinkFeedback(sink = false), role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .semantics { stateDescription = listOfNotNull(source, words.unreadOne.takeIf { unread }, words.done.takeIf { done }).joinToString() }
            .padding(start = 14.dp, end = 16.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(28.dp)) {
            val seen = 1f - gone.value
            val lit = hue.value
            if (seen > 0.01f) scale(0.7f + 0.3f * seen) {
                // 颜色褪掉：上面叠着的彩色那份淡出，底下灰线条留着
                with(line) { draw(size, 0.62f * seen * (1f - lit), ColorFilter.tint(quiet)) }
                with(full) { draw(size, seen * lit, ColorFilter.tint(color)) }
            }
            drawTick(check, written.value, 1.5.dp.toPx(), arcLine(2.4.dp.toPx()))
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                Text(
                    title, shared.modifier.weight(1f).alignByBaseline(), color = scheme.ink.copy(alpha = 0.66f + 0.34f * hue.value), fontSize = TextSizes.Body,
                    fontWeight = if (unread) FontWeight.Medium else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, onTextLayout = shared.onTextLayout,
                )
                SoftSwap(time, Modifier.alignByBaseline(), Alignment.CenterEnd, 4.dp) {
                    Text(it, color = if (urgent) scheme.danger else quiet, fontSize = TextSizes.Note, fontWeight = if (urgent) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
                }
            }
            Text(note.ifBlank { source }, color = quiet, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

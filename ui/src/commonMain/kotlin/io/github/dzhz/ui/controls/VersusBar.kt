package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.feedback.LoadingArc
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.reachLight
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

/**
 * 对局的一方。
 *
 * @param note 名字下面那句，跟着局面换：「先手」「想一想…」
 * @param color 轮到这一方时光的颜色，不给用主色
 * @param figure 头像或图案，画在 [VersusFigure] 见方的格子里
 */
@Immutable
class VersusSide(val name: String, val note: String = "", val color: Color = Color.Unspecified, val figure: @Composable () -> Unit)

/** 图案那一格多大。 */
val VersusFigure = 40.dp

/** 轮到哪一方。 */
enum class VersusTurn { Left, Right }

/**
 * 对局双方，图案在两头、名字朝里。轮到谁，光就照在谁那边；换人时同一片光滑过去、换成对方的颜色，另一边退淡。只给人看，点不了。
 *
 * @param turn 轮到谁，null 是没开始或已经结束，两边一样亮
 * @param busy 轮到的那方正在想，图案外面转一圈弧
 * @param middle 中间写什么：VS，或者比分「2 : 1」，里面的数变了会滚
 */
@Composable
fun VersusBar(left: VersusSide, right: VersusSide, turn: VersusTurn?, modifier: Modifier = Modifier, busy: Boolean = false, middle: String = "VS") {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val card = LayerColors.card
    val shown = animateFloatAsState(if (turn != null) 1f else 0f, tween(320))
    val at = remember { Animatable(if (turn == VersusTurn.Right) 1f else 0f) }
    LaunchedEffect(turn) {
        val to = when (turn) { VersusTurn.Left -> 0f; VersusTurn.Right -> 1f; null -> return@LaunchedEffect }
        if (shown.value < 0.05f) at.snapTo(to) else at.animateTo(to, spring(0.9f, 130f, 0.001f))
    }
    val from = left.color.takeOrElse { scheme.accent }
    val to = right.color.takeOrElse { scheme.accent }
    Row(
        modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Card)).background(card).drawBehind {
            if (shown.value < 0.005f) return@drawBehind
            val edge = PAD.toPx() + VersusFigure.toPx() / 2f
            val seen = if (layoutDirection == LayoutDirection.Rtl) 1f - at.value else at.value
            reachLight(card, lerp(from, to, at.value.coerceIn(0f, 1f)), Offset(edge + (size.width - edge * 2f) * seen, center.y), size.width * 0.56f, base = 0f, strong = if (dark) 0.42f else 0.34f, alpha = shown.value)
        }.heightIn(min = 72.dp).padding(horizontal = PAD, vertical = 8.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Side(left, turn == VersusTurn.Left, turn == VersusTurn.Right, busy, mirrored = false)
        RollText(middle, color = scheme.muted, fontSize = TextSizes.Small, fontWeight = FontWeight.SemiBold)
        Side(right, turn == VersusTurn.Right, turn == VersusTurn.Left, busy, mirrored = true)
    }
}

private val PAD = 16.dp

@Composable
private fun RowScope.Side(side: VersusSide, on: Boolean, back: Boolean, busy: Boolean, mirrored: Boolean) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val hue = side.color.takeOrElse { scheme.accent }
    val grown = animateFloatAsState(if (on) 1.08f else if (back) 0.9f else 1f, spring(0.6f, 320f))
    val seen = animateFloatAsState(if (back) 0.5f else 1f, tween(320))
    // 光照着的底是有颜色的，字压深一点才清楚
    val ink by animateColorAsState(if (on) lerp(hue, scheme.ink, if (dark) 0.3f else 0.2f) else scheme.muted, tween(280))
    val figure: @Composable () -> Unit = {
        Box(Modifier.size(VersusFigure).graphicsLayer { scaleX = grown.value; scaleY = grown.value }, Alignment.Center) {
            side.figure()
            if (on && busy) LoadingArc(Modifier.requiredSize(VersusFigure + 10.dp), VersusFigure + 10.dp, 2.5.dp, hue)
        }
    }
    Row(
        Modifier.weight(1f).semantics(mergeDescendants = true) { selected = on }.graphicsLayer { alpha = seen.value },
        Arrangement.spacedBy(12.dp, if (mirrored) Alignment.End else Alignment.Start), Alignment.CenterVertically,
    ) {
        if (!mirrored) figure()
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp), if (mirrored) Alignment.End else Alignment.Start) {
            Text(side.name, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium, textAlign = if (mirrored) TextAlign.End else TextAlign.Start, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (side.note.isNotBlank()) SoftSwap(side.note, align = if (mirrored) Alignment.CenterEnd else Alignment.CenterStart, blur = 4.dp) {
                Text(it, color = ink, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (mirrored) figure()
    }
}

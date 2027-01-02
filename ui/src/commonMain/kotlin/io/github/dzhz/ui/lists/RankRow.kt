package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.heightIn
import kotlin.math.roundToInt
import io.github.dzhz.ui.motion.rememberRevealProgress
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

/**
 * 排名里的一行：名次、名字、分数。前三名的名次更重，别的都是灰的；自己那行有一块淡淡的主色底。
 * 只有名次、名字、分数时排得紧，一屏多看几名；带 [note] 或 [leading] 的高一些、字大一些。
 *
 * @param note 名字下面一句，例如「12 次」
 * @param leading 名次后面放什么，一般是 `Avatar`
 */
@Composable
fun RankRow(rank: Int, name: String, figure: String, modifier: Modifier = Modifier, note: String = "", mine: Boolean = false, leading: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val slim = note.isBlank() && leading == null
    val text = if (slim) TextSizes.Small else TextSizes.Body
    val tint = LayerColors.tint()
    val own = animateFloatAsState(if (mine) 1f else 0f, tween(260))
    val ink by animateColorAsState(if (mine) scheme.accent else if (rank <= 3) scheme.ink else scheme.muted, tween(260))
    Row(
        modifier.fillMaxWidth().heightIn(min = if (slim) 44.dp else 64.dp).clip(ContinuousRoundedShape(Corners.Menu)).drawBehind {
            if (own.value < 0.01f) return@drawBehind
            val fill = tint
            val box = Rect(Offset.Zero, size)
            // 点不了的那行只有颜色，没有光
            if (onClick == null) drawRect(fill, alpha = own.value) else drawSolid(Path().apply { addContinuousRoundRect(box, Corners.Menu.toPx(), Corners.Menu.toPx()) }, box, fill, false, dark, own.value)
        }.then(if (onClick == null) Modifier else Modifier.clickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), role = Role.Button, onClick = onClick))
            .padding(start = 6.dp, end = 18.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.width(34.dp), Alignment.Center) {
            RollText("$rank", color = ink, fontSize = if (slim) text else if (rank <= 3) 24.sp else if (rank <= 99) 17.sp else 14.sp, fontWeight = if (rank <= 3) FontWeight.SemiBold else FontWeight.Medium)
        }
        leading?.invoke()
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(name, fontSize = text, fontWeight = if (mine || rank <= 3) FontWeight.Medium else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (note.isNotBlank()) Text(note, color = scheme.muted, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RollText(figure, color = if (mine) scheme.accent else scheme.ink, fontSize = text, fontWeight = FontWeight.Medium)
    }
}

@Immutable
class PodiumPlace(val name: String, val figure: String, val note: String = "")

/** 前三名站上领奖台：冠军在中间、台子最高，两边依次低一截；台子从下面长上来，冠军最后到。[places] 按名次给，不足三个也行。 */
@Composable
fun Podium(places: List<PodiumPlace>, modifier: Modifier = Modifier, leading: (@Composable (Int) -> Unit)? = null) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.Bottom) {
    val scheme = DzhzTheme.colors
    for (rank in listOf(2, 1, 3)) {
        val place = places.getOrNull(rank - 1)
        if (place == null) { Spacer(Modifier.weight(1f)); continue }
        val first = rank == 1
        // 和 RankRow 一样：只有名字和分数时台子矮一些
        val tall = (if (rank == 1) 96.dp else if (rank == 2) 72.dp else 54.dp) * if (place.note.isBlank() && leading == null) 0.55f else 1f
        val rise = rememberRevealProgress(place.name, (3 - rank) * 130L, spring(0.72f, 210f, 0.001f))
        // 一开始就占好长完的高度，只在画的时候长：外面的列表、面板不跟着一起动
        val below: Density.() -> Float = { tall.toPx() * 0.6f * (1f - rise.value) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.graphicsLayer { translationY = below() }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (leading != null) { leading(rank - 1); Spacer(Modifier.height(6.dp)) }
                Text(place.name, style = DzhzTheme.type.small, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                RollText(place.figure, color = if (first) scheme.accent else scheme.ink, fontSize = TextSizes.Body, fontWeight = FontWeight.SemiBold)
                if (place.note.isNotBlank()) Text(place.note, color = scheme.muted, style = DzhzTheme.type.note, maxLines = 1)
                Spacer(Modifier.height(8.dp))
            }
            Stand(rank, tall, rise, below)
        }
    }
}

@Composable
private fun Stand(rank: Int, tall: Dp, rise: State<Float>, below: Density.() -> Float) {
    val metal = when (rank) { 1 -> Color(0xFFF2B33D); 2 -> Color(0xFF9FB0C3); else -> Color(0xFFD59263) }
    Box(
        Modifier.fillMaxWidth().layout { measurable, constraints ->
            // 高度在布局里读：长高时只重排这一根，占的地方不变
            val full = tall.roundToPx()
            val top = below().roundToInt()
            val h = (full - top).coerceAtLeast(0)
            val stand = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
            layout(stand.width, full) { stand.placeWithLayer(0, top) { alpha = (rise.value * 2f).coerceIn(0f, 1f) } }
        }.clip(ContinuousRoundedShape(Corners.Menu)).background(Brush.verticalGradient(listOf(lerp(metal, Color.White, 0.12f), metal))),
        Alignment.TopCenter,
    ) { Text("$rank", Modifier.padding(top = if (tall < 54.dp) 5.dp else 10.dp), Color.White, fontSize = if (tall < 54.dp) TextSizes.Body else TextSizes.Title, fontWeight = FontWeight.SemiBold) }
}

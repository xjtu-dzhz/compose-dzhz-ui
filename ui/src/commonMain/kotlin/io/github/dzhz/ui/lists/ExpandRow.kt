package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.PaddingValues
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.RowScope
import io.github.dzhz.ui.input.appSinkFeedback
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.theme.TextSizes

/**
 * 点一下在下面展开内容的一行，放在卡片里单独用；几行排在一起用 [ExpandList]。
 *
 * @param leading 标题前面的东西，例如图标底板
 * @param trailing 箭头前面的东西，例如数量
 * @param contentPadding 外面已经留了边时改小
 * @param enabled 没有内容可展开时给 false：点不动，也不画箭头
 */
@Composable
fun ExpandRow(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = ExpandRowPadding,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = ExpandRow(
    expanded, onToggle,
    header = {
        leading?.invoke()
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!summary.isNullOrBlank()) Text(summary, style = DzhzTheme.type.note, color = DzhzTheme.colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    },
    modifier, contentPadding, enabled, content,
)

/** 同上，标题那一行自己排：放图形、标签、数字。箭头照样在最右边。 */
@Composable
fun ExpandRow(
    expanded: Boolean,
    onToggle: () -> Unit,
    header: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ExpandRowPadding,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = Column(modifier.fillMaxWidth()) {
    val words = LocalUiWords.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), enabled, role = Role.Button, onClick = onToggle)
            .semantics { if (enabled) stateDescription = if (expanded) words.expanded else words.collapsed }
            .padding(contentPadding),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        header()
        if (enabled) ExpandArrow(expanded)
    }
    ExpandBody(expanded, content = content)
}

/** 箭头不转，两条线压平再翻过去。头部自己排的行用它。 */
@Composable
fun ExpandArrow(expanded: Boolean, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val turn = animateFloatAsState(if (expanded) 1f else 0f, spring(0.62f, 380f))
    val ink = color.takeOrElse { DzhzTheme.colors.muted }
    Canvas(modifier.size(20.dp)) {
        val u = size.width / 20f
        val dip = 2.4f - 4.8f * turn.value
        val line = Path().apply { moveTo(5f * u, (10f - dip) * u); lineTo(10f * u, (10f + dip) * u); lineTo(15f * u, (10f - dip) * u) }
        drawPath(line, ink, style = Stroke(1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** 展开的那一段：[content] 里最外层的每一块依次由糊变清落下来，收起时一起走。头部自己排的行单独用它。 */
@Composable
fun ExpandBody(expanded: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val calm = LocalReducedEffects.current
    AnimatedVisibility(
        expanded, modifier,
        enter = expandVertically(spring(0.9f, 380f, IntSize(1, 1)), Alignment.Top), exit = shrinkVertically(spring(1f, 460f, IntSize(1, 1)), Alignment.Top) + fadeOut(tween(120)),
    ) {
        val fall = remember { Animatable(if (calm) 1f else 0f) }
        LaunchedEffect(Unit) { fall.animateTo(1f, tween(620, 60, LinearEasing)) }
        Layout(content, Modifier.fillMaxWidth()) { measurables, constraints ->
            val placed = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
            val step = if (placed.size > 1) minOf(0.1f, 0.4f / (placed.size - 1)) else 0f
            layout(constraints.maxWidth, placed.sumOf { it.height }) {
                var y = 0
                placed.forEachIndexed { i, block ->
                    block.placeRelativeWithLayer(0, y) {
                        val t = ((fall.value - step * i) / 0.6f).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) * (1f - it) }
                        alpha = t
                        translationY = -8.dp.toPx() * (1f - t)
                        val blur = 6.dp.toPx() * (1f - t)
                        renderEffect = if (blur > 0.4f && t > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
                    }
                    y += block.height
                }
            }
        }
    }
}

private val ExpandRowPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.floatingSurface
import kotlin.math.roundToInt

/** 一支笔的颜色，[name] 给读屏念，同一条里不能重名。 */
@Immutable
class PenColor(val color: Color, val name: String)

/**
 * 写写画画时的画笔栏：就是一条 [FloatingTools]，前面是笔色，后面是笔宽、撤销、重做。点笔宽，上面浮出一条滑动条，左边画着这支笔现在的粗细。
 *
 * @param width 笔宽，1 是最粗；null 是这支笔不能调
 * @param title 最前面写一句，例如页码
 * @param onUndo 不给就没有这颗；[canUndo] 是现在能不能点
 */
@Composable
fun PenBar(
    colors: List<PenColor>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, width: Float? = null, onWidth: (Float) -> Unit = {}, widthRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onUndo: (() -> Unit)? = null, canUndo: Boolean = true, onRedo: (() -> Unit)? = null, canRedo: Boolean = true, title: String? = null,
) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    var open by remember { mutableStateOf(false) }
    if (width == null && open) open = false
    val out = animateFloatAsState(if (open) 1f else 0f, spring(if (open) 0.7f else 1f, 420f))
    // 现在的粗细在 [widthRange] 里走到几成
    val share = (((width ?: 0f) - widthRange.start) / (widthRange.endInclusive - widthRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val tools = buildList {
        colors.forEachIndexed { i, pen -> add(FloatingTool(pen.color, pen.name, on = i == selected) { onSelect(i) }) }
        if (width != null) {
            add(FloatingTool(scheme.muted, words.penWidth, on = open, share = share * 0.8f, state = "${(share * 100).roundToInt()}%") { open = !open })
        }
        if (onUndo != null) add(FloatingTool(SoftIcons.Undo.outline, words.undo, enabled = canUndo, onClick = onUndo))
        if (onRedo != null) add(FloatingTool(SoftIcons.Redo.outline, words.redo, enabled = canRedo, onClick = onRedo))
    }
    Column(modifier.width(IntrinsicSize.Max), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        if (width != null && out.value > 0.01f) Box(
            Modifier.fillMaxWidth().graphicsLayer {
                val t = out.value
                alpha = t.coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = 0.8f + 0.2f * t
                scaleY = scaleX
                translationY = (1f - t) * 20.dp.toPx()
            }.floatingSurface(ContinuousCapsule, elevation = 12.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            val ink = colors.getOrNull(selected)?.color ?: scheme.ink
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Canvas(Modifier.padding(start = 6.dp).size(34.dp, 20.dp)) {
                    val line = 1.dp.toPx() + 13.dp.toPx() * share
                    drawLine(ink, Offset(line / 2f, center.y), Offset(size.width - line / 2f, center.y), line, StrokeCap.Round)
                }
                AppSlider(width, onWidth, Modifier.weight(1f), valueRange = widthRange)
            }
        }
        FloatingTools(tools, title = title)
    }
}

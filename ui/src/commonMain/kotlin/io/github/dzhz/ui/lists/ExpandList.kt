package io.github.dzhz.ui.lists

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.LocalInCard
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.Corners
import kotlin.math.roundToInt

/** [ExpandList] 里的一行。[leading] 是标题前面的东西，[trailing] 是箭头前面的。 */
class ExpandItem(
    val title: String, val summary: String? = null, val leading: (@Composable () -> Unit)? = null, val trailing: (@Composable () -> Unit)? = null,
    val content: @Composable () -> Unit,
)

/**
 * 能展开的一组。平时是一整张卡；点开的那一行从里面分出来，变成自己的一张，收起再合回去。
 *
 * @param opened 开着哪几行。一次只开一行还是能开几行，由 [onToggle] 里怎么改它决定
 */
@Composable
fun ExpandList(items: List<ExpandItem>, opened: Set<Int>, onToggle: (Int) -> Unit, modifier: Modifier = Modifier) {
    val open = items.indices.map { i -> key(i) { animateFloatAsState(if (i in opened) 1f else 0f, spring(0.82f, 380f)) } }
    Column(modifier.fillMaxWidth()) {
        items.forEachIndexed { i, item ->
            // 自己或上一行开着，这里就分开；两头永远是圆的
            val above = { if (i == 0) 1f else maxOf(open[i].value, open[i - 1].value) }
            val below = { if (i == items.lastIndex) 1f else maxOf(open[i].value, open[i + 1].value) }
            val fill = LayerColors.card
            CompositionLocalProvider(LocalInCard provides true) {
                ExpandRow(
                    item.title, i in opened, { onToggle(i) },
                    Modifier.layout { measurable, constraints ->
                        val gap = if (i == 0) 0 else (10.dp.toPx() * above()).roundToInt().coerceAtLeast(0)
                        val placed = measurable.measure(constraints)
                        layout(placed.width, placed.height + gap) { placed.place(0, gap) }
                    }.graphicsLayer {
                        val r = Corners.Card.toPx()
                        shape = RowShape(r * above().coerceIn(0f, 1f), r * below().coerceIn(0f, 1f))
                        clip = true
                    }.background(fill),
                    item.summary, item.leading, item.trailing, content = item.content,
                )
            }
        }
    }
}

/** 上下两头圆角各是多少的连续圆角，单位像素。 */
private data class RowShape(val top: Float, val bottom: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().apply { addContinuousRoundRect(Rect(Offset.Zero, size), top, bottom) })
}

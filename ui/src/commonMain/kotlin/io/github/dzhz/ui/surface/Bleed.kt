package io.github.dzhz.ui.surface

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 两侧各多占 [by]，上报的宽度不变。设置行这类自带左右边距的，放进已经留了边距的容器里时用它对齐。 */
fun Modifier.bleed(by: Dp): Modifier = if (by == 0.dp) this else layout { measurable, constraints ->
    val px = by.roundToPx()
    val placeable = measurable.measure(
        if (constraints.hasBoundedWidth) constraints.copy(
            minWidth = if (constraints.minWidth == constraints.maxWidth) constraints.maxWidth + px * 2 else 0, maxWidth = constraints.maxWidth + px * 2,
        ) else constraints.copy(minWidth = 0),
    )
    layout((placeable.width - px * 2).coerceAtLeast(0), placeable.height) { placeable.place(-px, 0) }
}

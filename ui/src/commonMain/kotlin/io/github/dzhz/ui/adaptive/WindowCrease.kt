package io.github.dzhz.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import io.github.dzhz.ui.lists.VerticalSectionDivider

/** 窗口本地像素坐标。没有折痕或折痕在当前窗口以外时为 null。 */
val LocalWindowCreasePx = compositionLocalOf<IntRect?> { null }

/** 只有贯穿可用区域、两侧都能放下内容的折痕才用来分栏。 */
internal fun splitAtCrease(
    crease: IntRect, origin: IntOffset, size: IntSize, minimum: Int, rtl: Boolean,
): Pair<IntRect, IntRect>? {
    val x = crease.left - origin.x
    val y = crease.top - origin.y
    val right = crease.right - origin.x
    val bottom = crease.bottom - origin.y
    val w = size.width
    val h = size.height
    if (y <= 0 && bottom >= h && x >= minimum && right >= x && w - right >= minimum) {
        val a = IntRect(0, 0, x, h)
        val b = IntRect(right, 0, w, h)
        return if (rtl) b to a else a to b
    }
    if (x <= 0 && right >= w && y >= minimum && bottom >= y && h - bottom >= minimum) {
        return IntRect(0, 0, w, y) to IntRect(0, bottom, w, h)
    }
    return null
}

@Composable
internal fun TwoPaneLayout(
    crease: IntRect?,
    modifier: Modifier,
    listWidth: Dp,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    var origin by remember { mutableStateOf(IntOffset.Zero) }
    Layout(
        modifier = modifier.fillMaxSize().then(
            if (crease == null) Modifier
            else Modifier.onGloballyPositioned { origin = it.positionInWindow().round() },
        ),
        content = {
            Box { list() }
            Box { detail() }
            VerticalSectionDivider()
        },
    ) { children, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val rtl = layoutDirection == LayoutDirection.Rtl
        val split = if (crease != null && constraints.hasBoundedWidth && constraints.hasBoundedHeight) {
            splitAtCrease(crease, origin, IntSize(w, h), 180.dp.roundToPx(), rtl)
        } else null
        if (split == null) {
            // 折痕没有穿过这个布局，仍按普通双栏测量。滚动容器的无限高度不能传给 fixed。
            val width = listWidth.roundToPx().coerceIn(0, w)
            val a = children[0].measure(constraints.copy(minWidth = width, maxWidth = width))
            val divider = children[2].measure(constraints.copy(
                minWidth = 0, maxWidth = if (constraints.hasBoundedWidth) w - width else Constraints.Infinity,
            ))
            val start = width + divider.width
            val remaining = if (constraints.hasBoundedWidth) w - start else Constraints.Infinity
            val b = children[1].measure(constraints.copy(
                minWidth = if (constraints.hasBoundedWidth) remaining else 0, maxWidth = remaining,
            ))
            return@Layout layout(
                constraints.constrainWidth(start + b.width),
                constraints.constrainHeight(maxOf(a.height, b.height)),
            ) {
                a.placeRelative(0, 0)
                divider.placeRelative(width, 0)
                b.placeRelative(start, 0)
            }
        }
        val (first, second) = split
        val a = children[0].measure(Constraints.fixed(first.width, first.height))
        val b = children[1].measure(Constraints.fixed(second.width, second.height))
        layout(w, h) {
            a.place(first.left, first.top)
            b.place(second.left, second.top)
        }
    }
}

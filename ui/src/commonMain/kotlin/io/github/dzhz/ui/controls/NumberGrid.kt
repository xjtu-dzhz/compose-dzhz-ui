package io.github.dzhz.ui.controls

import io.github.dzhz.ui.surface.pressCells
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.motion.rememberSlide
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.ui.graphics.PathOperation
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.drawSolid
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.lists.shrinkToFit
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.abs

/**
 * 一片数字：星期、周次、节次。没有格子和底，选中的才有颜色；同一行里连着选中的连成一条。
 *
 * 多选时按住横着划就能一片一片地选，划到下一行也接着选，从已选的起手就是一片片取消；竖着划仍然是滚页面。
 *
 * @param single 只能选一个：不能划着选，色块滑到点的那格
 * @param marked 「现在」那格，数字下面点一个小点
 * @param faded 淡一些的格子，仍然能点
 * @param enabled 哪些格子能选；不能选的更淡，划过去会跳过
 */
@Composable
fun NumberGrid(
    labels: List<String>,
    isSelected: (Int) -> Boolean,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 7,
    single: Boolean = false,
    marked: Int = -1,
    faded: (Int) -> Boolean = { false },
    cellHeight: Dp = 44.dp,
    enabled: (Int) -> Boolean = { true },
) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val dark = LocalIsDarkTheme.current
    val touch = rememberTouch(true, SpotlightPreset.OpaqueMedium1, follow = false, press = false, letGoOnScroll = single)
    val chosen by rememberUpdatedState(isSelected)
    val click by rememberUpdatedState(onClick)
    val usable by rememberUpdatedState(enabled)
    val on = labels.indices.map { isSelected(it) }
    val rows = (labels.size + columns - 1) / columns
    val at = on.indexOf(true)
    // 单选：一块底在格子间滑，按列、行走
    val slide = rememberSlide(if (single) at else -1, columns)
    val grown = labels.indices.map { i -> key(i) { animateFloatAsState(if (on[i]) 1f else 0f, if (on[i]) spring(0.94f, 380f, 0.002f) else tween(210, easing = FastOutSlowInEasing)) } }
    val shape = remember { Path() }
    // 每格这一次是从哪边长出来、往哪边缩回去的
    val flow = remember(labels.size, columns) { FlowSides(labels.size, columns) }
    if (!single) flow.update(on) { Snapshot.withoutReadObservation { grown[it].value } }

    fun tap(index: Int) {
        haptics.performHapticFeedback(if (chosen(index) && !single) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        click(index)
    }
    Column(
        modifier.then(if (single) Modifier.selectableGroup() else Modifier.ownsHorizontalDrag().sweepSelect(labels.size, columns, rows, { chosen(it) }, { usable(it) }) { click(it); haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) })
            .touchable(touch).pressCells(touch, 14.dp) { at, size ->
                val w = size.width / columns
                val h = size.height / rows
                val col = (at.x / w).toInt()
                val row = (at.y / h).toInt()
                val i = row * columns + col
                val gap = 2.dp.toPx()
                if (col !in 0 until columns || i !in labels.indices || !usable(i) || chosen(i)) null
                else Rect(Offset(col * w + gap, row * h + gap), Size(w - gap * 2, h - gap * 2))
            }.drawBehind {
                val w = size.width / columns
                val h = size.height / rows
                val gap = 2.dp.toPx()
                val corner = 14.dp.toPx()
                val whole = Path()
                fun block(from: Float, to: Float, r: Int, alpha: Float = 1f, shrink: Float = 0f) {
                    if (to - from < 1f || alpha <= 0f) return
                    val dy = (h - gap * 2) * shrink / 2f
                    val box = Rect(from, r * h + gap + dy, to, (r + 1) * h - gap - dy)
                    val piece = Path().apply { addContinuousRoundRect(box, corner, corner) }
                    if (alpha < 1f) drawSolid(piece, box, scheme.accent, true, dark, alpha) else whole.op(whole, piece, PathOperation.Union)
                }
                if (single) {
                    if (slide.shown > 0.01f) {
                        val box = Rect(Offset(slide.col * w + gap, slide.row * h + gap), Size(w - gap * 2, h - gap * 2))
                        shape.reset()
                        shape.addContinuousRoundRect(box, corner, corner)
                        drawSolid(shape, box, scheme.accent, true, dark, slide.shown, touch = touch)
                    }
                    return@drawBehind
                }
                // 始终满高：挨着已选的从邻居那边推过来，夹在中间的两边合拢，单独一格原地浮出来
                for (r in 0 until rows) {
                    whole.reset()
                    val cells = r * columns until minOf((r + 1) * columns, labels.size)
                    fun left(i: Int) = (i % columns) * w + gap
                    fun right(i: Int) = (i % columns + 1) * w - gap
                    val lo = FloatArray(columns) { it * w + gap }
                    val hi = FloatArray(columns) { (it + 1) * w - gap }
                    for (i in cells) {
                        val p = grown[i].value.coerceIn(0f, 1f)
                        val c = i % columns
                        if (p <= 0.001f || p >= 0.999f) continue
                        if (flow.side[i] == FlowSides.LEFT) { hi[c] = right(i - 1) + (right(i) - right(i - 1)) * p; lo[c] = minOf(left(i - 1) + w / 2f, hi[c - 1] - corner * 2f) }
                    }
                    for (i in cells.reversed()) {
                        val p = grown[i].value.coerceIn(0f, 1f)
                        val c = i % columns
                        if (p <= 0.001f || p >= 0.999f) continue
                        if (flow.side[i] == FlowSides.RIGHT) { lo[c] = left(i + 1) + (left(i) - left(i + 1)) * p; hi[c] = maxOf(right(i + 1) - w / 2f, lo[c + 1] + corner * 2f) }
                    }
                    for (i in cells) {
                        val p = grown[i].value.coerceIn(0f, 1f)
                        val c = i % columns
                        if (p <= 0.001f) continue
                        if (p >= 0.999f) {
                            block(left(i), right(i), r)
                            if (i + 1 in cells && grown[i + 1].value >= 0.999f) block(left(i), right(i + 1), r)
                        } else when (flow.side[i]) {
                            FlowSides.LEFT, FlowSides.RIGHT -> block(lo[c], hi[c], r)
                            FlowSides.BOTH -> {
                                val mid = (left(i) + right(i)) / 2f
                                block(left(i - 1), right(i - 1) + (mid + corner - right(i - 1)) * p, r)
                                block(left(i + 1) + (mid - corner - left(i + 1)) * p, right(i + 1), r)
                            }
                            else -> { val inset = (w - gap * 2) * 0.09f * (1f - p); block(left(i) + inset, right(i) - inset, r, p, 0.18f * (1f - p)) }
                        }
                    }
                    if (!whole.isEmpty) drawSolid(whole, whole.getBounds(), scheme.accent, true, dark, touch = touch)
                }
            },
    ) {
        for (r in 0 until rows) Row(Modifier.height(cellHeight)) {
            for (index in r * columns until (r + 1) * columns) {
                if (index >= labels.size) { Spacer(Modifier.weight(1f)); continue }
                val covered = if (single) (if (index == at) 1f else 0f) else if (on[index]) 1f else 0f
                val lit by animateFloatAsState(covered, tween(180))
                val source = remember { MutableInteractionSource() }
                Box(
                    Modifier.weight(1f).fillMaxHeight().then(
                        if (single) Modifier.selectable(on[index], source, null, enabled(index), role = Role.RadioButton) { tap(index) }
                        else Modifier.toggleable(on[index], source, null, enabled(index), role = Role.Checkbox) { tap(index) },
                    ).drawBehind {
                        if (index == marked) drawCircle(lerp(scheme.accent, scheme.onAccent, lit), 2.dp.toPx(), Offset(center.x, size.height - 8.dp.toPx()))
                    },
                    Alignment.Center,
                ) {
                    Text(
                        labels[index], Modifier.padding(horizontal = 4.dp).shrinkToFit().pressScale(source, 0.82f), softWrap = false,
                        color = lerp(scheme.ink.copy(alpha = if (!enabled(index)) 0.2f else if (faded(index)) 0.36f else 1f), scheme.onAccent, lit),
                        fontSize = TextSizes.Body, fontWeight = if (on[index]) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 横着划过起步距离开始选；先竖着动就整次让给页面。[flip] 每次翻一格。 */
private fun Modifier.sweepSelect(count: Int, columns: Int, rows: Int, isOn: (Int) -> Boolean, usable: (Int) -> Boolean, flip: (Int) -> Unit): Modifier = pointerInput(count, columns) {
    fun indexAt(p: Offset): Int {
        val c = (p.x / size.width * columns).toInt().coerceIn(0, columns - 1)
        val r = (p.y / size.height * rows).toInt().coerceIn(0, rows - 1)
        return (r * columns + c).coerceAtMost(count - 1)
    }
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (!change.pressed || change.isConsumed) return@awaitEachGesture
            val moved = change.position - down.position
            if (abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) >= abs(moved.x)) return@awaitEachGesture
            if (abs(moved.x) > viewConfiguration.touchSlop) { change.consume(); break }
        }
        val first = indexAt(down.position)
        // 开划那一刻的样子记下来：手指往回收，多选的要还原
        val before = BooleanArray(count) { isOn(it) }
        val now = before.copyOf()
        val want = !before[first]
        var last = -1
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            val to = indexAt(change.position)
            if (to != last) {
                last = to
                for (i in 0 until count) {
                    val goal = if (i in minOf(first, to)..maxOf(first, to)) want else before[i]
                    if (now[i] != goal && usable(i)) { now[i] = goal; flip(i) }
                }
            }
            change.consume()
            if (!change.pressed) break
        }
    }
}

/** 记着每格是从哪边长出来的。只在选中变了的那一刻定，动画途中旁边再变也不改道。 */
private class FlowSides(private val count: Int, private val columns: Int) {
    val side = IntArray(count)
    private var last: BooleanArray? = null

    /** [seen]：那一格现在显出几成。 */
    fun update(on: List<Boolean>, seen: (Int) -> Float) {
        val before = last
        last = on.toBooleanArray()
        if (before == null) return
        for (i in 0 until count) if (before[i] != on[i]) side[i] = pick(i, on, before, seen)
    }

    private fun pick(i: Int, on: List<Boolean>, before: BooleanArray, seen: (Int) -> Float): Int {
        val row = i / columns
        fun there(j: Int) = j in 0 until count && j / columns == row && on[j]
        // 同一下选中了好几格（划得快）：朝着本来就在的那一头长，不然几格互相等
        fun steady(j: Int) = before[j] && seen(j) > 0.5f
        var l = i - 1
        while (there(l) && !steady(l)) l--
        var r = i + 1
        while (there(r) && !steady(r)) r++
        val fromLeft = there(l)
        val fromRight = there(r)
        return when {
            fromLeft && fromRight -> if (l == i - 1 && r == i + 1) BOTH else if (i - l <= r - i) LEFT else RIGHT
            fromLeft -> LEFT
            fromRight -> RIGHT
            there(i - 1) -> LEFT
            else -> ALONE
        }
    }

    companion object {
        const val ALONE = 0
        const val LEFT = 1
        const val RIGHT = 2
        const val BOTH = 3
    }
}

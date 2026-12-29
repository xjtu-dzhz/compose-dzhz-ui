package io.github.dzhz.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.readableOn

/** [x]、[y] 是从底图左上角向右、向下的比例（0 到 1）。[order] 只用于显示，不改变连线顺序。 */
@Immutable
data class RouteMark(val x: Float, val y: Float, val label: String, val order: Int? = null) {
    init {
        require(x in 0f..1f && y in 0f..1f) { "RouteMark coordinates must be in [0, 1]" }
    }
}

/**
 * 在 [background] 提供的底图上画点，[route] 开启时按 [marks] 的顺序连线。
 * 底图应铺满容器，投影和地理数据由调用方处理。[attribution] 在底图下方靠右标明来源，不覆盖路线。
 */
@Composable
fun RouteMap(
    marks: List<RouteMark>,
    modifier: Modifier = Modifier,
    route: Boolean = true,
    attribution: String = "",
    background: @Composable BoxScope.() -> Unit = {},
) {
    val colors = DzhzTheme.colors
    val measurer = rememberTextMeasurer()
    val note = DzhzTheme.type.note.copy(color = colors.ink)
    val numberStyle = note.copy(
        color = readableOn(colors.accent, colors.onAccent),
        fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold,
    )
    Column(modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)).background(colors.card)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            background()
            Spacer(
                Modifier.matchParentSize().semantics {
                    val description = marks.joinToString("，") { mark ->
                        mark.order?.let { "$it ${mark.label}" } ?: mark.label
                    }
                    if (description.isNotBlank()) contentDescription = description
                }.drawWithCache {
                    val rim = 2.dp.toPx()
                    val pad = 4.dp.toPx()
                    val pins = marks.map { mark ->
                        val number = mark.order?.let { measurer.measure(it.toString(), numberStyle) }
                        val diameter = number?.size?.let { maxOf(it.width, it.height) } ?: 0
                        val radius = maxOf(7.dp.toPx(), diameter / 2f + rim)
                        val point = mark.centerIn(size, radius + rim + pad)
                        val gap = radius + rim + pad
                        val left = point.x > size.width / 2f
                        val room = (if (left) point.x else size.width - point.x) - gap - 2 * pad
                        val label = if (mark.label.isBlank() || room < 1f) null else measurer.measure(
                            mark.label, note, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                            constraints = Constraints(maxWidth = room.toInt()),
                        )
                        Pin(point, radius, number, label)
                    }
                    val occupied = pins.mapTo(mutableListOf()) { Rect(it.point, it.radius + rim) }
                    val labels = pins.mapNotNull { pin ->
                        val label = pin.label ?: return@mapNotNull null
                        val box = Size(label.size.width + 2 * pad, label.size.height + pad)
                        val bounds = routeLabelBounds(size, pin.point, pin.radius + rim + pad, box, occupied)
                            ?: return@mapNotNull null
                        occupied.add(bounds)
                        label to bounds
                    }
                    val path = if (route && pins.size > 1) Path().apply {
                        pins.forEachIndexed { i, pin ->
                            if (i == 0) moveTo(pin.point.x, pin.point.y) else lineTo(pin.point.x, pin.point.y)
                        }
                    } else null
                    val stroke = Stroke(
                        width = 3.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                    )
                    onDrawBehind {
                        if (path != null) drawPath(path, colors.accent, style = stroke)
                        for ((label, bounds) in labels) {
                            drawRoundRect(colors.card, bounds.topLeft, bounds.size, CornerRadius(pad))
                            drawText(label, topLeft = bounds.topLeft + Offset(pad, pad / 2f))
                        }
                        for (pin in pins) {
                            drawCircle(colors.card, pin.radius + rim, pin.point)
                            drawCircle(colors.accent, pin.radius, pin.point)
                            pin.number?.let {
                                drawText(it, topLeft = pin.point - Offset(it.size.width / 2f, it.size.height / 2f))
                            }
                        }
                    }
                },
            )
        }
        if (attribution.isNotBlank()) {
            Text(
                attribution,
                modifier = Modifier.align(AbsoluteAlignment.Right).padding(horizontal = 12.dp, vertical = 2.dp),
                style = note, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private class Pin(
    val point: Offset,
    val radius: Float,
    val number: TextLayoutResult?,
    val label: TextLayoutResult?,
)

/** 小地图优先保证点位与序号可见。标签放不下时只保留读屏描述。 */
internal fun routeLabelBounds(map: Size, point: Offset, gap: Float, box: Size, occupied: List<Rect>): Rect? {
    if (box.width > map.width || box.height > map.height) return null
    val y = (point.y - box.height / 2f).coerceIn(0f, map.height - box.height)
    val x = (point.x - box.width / 2f).coerceIn(0f, map.width - box.width)
    val left = Offset(point.x - gap - box.width, y)
    val right = Offset(point.x + gap, y)
    val preferLeft = point.x > map.width / 2f
    for (origin in listOf(
        if (preferLeft) left else right,
        if (preferLeft) right else left,
        Offset(x, point.y - gap - box.height),
        Offset(x, point.y + gap),
    )) {
        val candidate = Rect(origin, box)
        if (candidate.left >= 0f && candidate.top >= 0f && candidate.right <= map.width &&
            candidate.bottom <= map.height && occupied.none { candidate.overlaps(it) }
        ) return candidate
    }
    return null
}

/** 靠边时让序号保持可见，容器比点还小时居中。 */
internal fun RouteMark.centerIn(size: Size, inset: Float): Offset {
    val dx = minOf(inset, size.width / 2f)
    val dy = minOf(inset, size.height / 2f)
    return Offset((x * size.width).coerceIn(dx, size.width - dx), (y * size.height).coerceIn(dy, size.height - dy))
}

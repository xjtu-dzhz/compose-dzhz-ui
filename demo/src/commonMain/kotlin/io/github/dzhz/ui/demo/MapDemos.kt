package io.github.dzhz.ui.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.media.Epigraph
import io.github.dzhz.ui.media.OverviewCanvas
import io.github.dzhz.ui.media.RouteMap
import io.github.dzhz.ui.media.RouteMark
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.DzhzTheme

internal val MapDemos: List<Demo> = listOf(
    Demo("overview-canvas", "全览画布", "Overview canvas", DemoGroup.Media) { FloorPlanDemo() },
    Demo("route-map", "路线图", "Route map", DemoGroup.Media) { ParkWalkDemo() },
    Demo("epigraph", "题记", "Epigraph", DemoGroup.Media) {
        Epigraph(
            quote = tr("把脚步放轻，听一片叶子落在湖心。", "Walk softly.\nListen to a leaf land on the lake."),
            caption = tr("湖畔手记 · 初秋", "Lakeside notes · Early autumn"),
        )
    },
)

private val galleries = listOf(
    Rect(20f, 20f, 164f, 128f), Rect(172f, 20f, 296f, 128f), Rect(304f, 20f, 460f, 128f),
    Rect(20f, 192f, 128f, 300f), Rect(136f, 192f, 316f, 300f), Rect(324f, 192f, 460f, 300f),
)

@Composable
private fun FloorPlanDemo() = DemoColumn {
    var selected by remember { mutableIntStateOf(1) }
    val names = tr("版画,水彩,雕塑,摄影,装置,陶艺", "Prints,Watercolours,Sculpture,Photography,Installations,Ceramics").split(',')
    val colors = DzhzTheme.colors
    val measurer = rememberTextMeasurer()
    // 画布以原图像素为单位，文字和展厅一起缩放。
    val fontSize = with(LocalDensity.current) { 24f.toSp() }
    val labels = remember(measurer, fontSize) {
        galleries.indices.map {
            measurer.measure("A${it + 1}", TextStyle(fontSize = fontSize, fontWeight = FontWeight.Bold))
        }
    }
    Text("A${selected + 1}  ·  ${names[selected]}", color = colors.ink)
    OverviewCanvas(
        contentSize = Size(480f, 320f),
        modifier = Modifier.fillMaxWidth().height(280.dp).clip(ContinuousRoundedShape(Corners.Card)).background(colors.card),
        resetLabel = tr("恢复全貌", "Show full plan"),
        onTap = { point ->
            val index = galleries.indexOfFirst { it.contains(point) }
            if (index >= 0) selected = index
        },
    ) {
        drawRect(colors.card)
        drawRect(colors.outline, Offset(12f, 12f), Size(456f, 296f), style = Stroke(3f))
        for ((i, room) in galleries.withIndex()) {
            val ink = if (i == selected) colors.onAccent else colors.ink
            drawRoundRect(if (i == selected) colors.accent else colors.fill, room.topLeft, room.size, CornerRadius(6f))
            val doorY = if (room.top < 160f) room.bottom else room.top
            drawRect(colors.card, Offset(room.center.x - 14f, doorY - 5f), Size(28f, 10f))
            val label = labels[i]
            drawText(label, color = ink, topLeft = room.center - Offset(label.size.width / 2f, label.size.height / 2f))
        }
        repeat(15) { drawCircle(colors.muted, 2f, Offset(44f + 28f * it, 160f)) }
        drawLine(colors.muted, Offset(436f, 150f), Offset(448f, 160f), 3f)
        drawLine(colors.muted, Offset(436f, 170f), Offset(448f, 160f), 3f)
    }
    Text(
        tr("轻点选择展厅，双击缩放，双指旋转。点缩略图恢复全貌。",
            "Tap a gallery to select it. Double-tap to zoom, twist to rotate, or tap the inset to reset."),
        style = DzhzTheme.type.note, color = colors.muted, textAlign = TextAlign.Center,
    )
}

@Composable
private fun ParkWalkDemo() = DemoColumn {
    var mode by remember { mutableIntStateOf(0) }
    val dark = DzhzTheme.colors.card.luminance() < 0.4f
    val stops = listOf(
        RouteMark(0.13f, 0.82f, tr("南门", "Gate"), 1),
        RouteMark(0.25f, 0.37f, tr("松林", "Pines"), 2),
        RouteMark(0.65f, 0.15f, tr("茶亭", "Tea house"), 3),
        RouteMark(0.85f, 0.63f, tr("码头", "Pier"), 4),
    )
    AppSegmentedTabs(listOf(tr("散步路线", "Walk"), tr("仅看地点", "Places")), mode, { mode = it }, compact = true)
    RouteMap(
        marks = if (mode == 0) stops else stops.map { it.copy(order = null) },
        route = mode == 0,
        attribution = tr("湖畔公园示意图", "Lakeside Park · Sketch"),
    ) {
        Canvas(Modifier.matchParentSize()) { drawPark(stops, dark) }
    }
}

private fun DrawScope.drawPark(stops: List<RouteMark>, dark: Boolean) {
    val w = size.width
    val h = size.height
    val tree = if (dark) Color(0xFF406852) else Color(0xFFACCFAB)
    val path = if (dark) Color(0xFF636353) else Color(0xFFFFF8E5)
    val water = if (dark) Color(0xFF28536B) else Color(0xFFA6D8E8)
    drawRect(if (dark) Color(0xFF233E36) else Color(0xFFE1ECD1))
    for ((x, y) in listOf(0.09f to 0.22f, 0.35f to 0.86f, 0.88f to 0.16f, 0.48f to 0.07f)) {
        val center = Offset(w * x, h * y)
        drawCircle(tree, h * 0.09f, center)
        drawCircle(tree.copy(alpha = 0.6f), h * 0.07f, center + Offset(h * 0.09f, h * 0.04f))
        drawCircle(tree.copy(alpha = 0.7f), h * 0.06f, center - Offset(h * 0.08f, h * 0.06f))
    }
    val lake = Path().apply {
        moveTo(w * 0.42f, h * 0.55f)
        cubicTo(w * 0.54f, h * 0.26f, w * 0.79f, h * 0.4f, w * 0.78f, h * 0.66f)
        cubicTo(w * 0.77f, h, w * 0.31f, h * 0.87f, w * 0.42f, h * 0.55f)
        close()
    }
    drawPath(lake, water)
    drawOval(tree, Offset(w * 0.53f, h * 0.6f), Size(w * 0.1f, h * 0.07f))
    val trail = Path().apply {
        moveTo(w * 0.08f, h)
        stops.forEach { lineTo(w * it.x, h * it.y) }
        cubicTo(w * 0.94f, h, w * 0.56f, h * 1.08f, w * 0.13f, h * 0.82f)
    }
    drawPath(trail, path, style = Stroke(10.dp.toPx(), join = StrokeJoin.Round))
    drawLine(path, Offset(w * 0.85f, h * 0.63f), Offset(w * 0.74f, h * 0.63f), 8.dp.toPx())
}

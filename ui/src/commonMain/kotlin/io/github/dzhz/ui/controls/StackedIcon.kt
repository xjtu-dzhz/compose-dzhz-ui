package io.github.dzhz.ui.controls

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.LayoutDirection

/**
 * 选中样子的实心图标，身子里的线另用一种颜色画，卡片角上的双层图标用它。
 *
 * 不像 [FillIcon] 那样把线镂空：镂空要单独开一层。两种颜色给成一样的，就是这枚图标的剪影。
 */
internal class StackedIcon(icon: SoftIcon) {
    private val autoMirror = icon.autoMirror
    private val pieces = icon.parts.mapIndexed { i, part -> Piece(part, behind = if (part.gap) bodies(icon.parts.take(i)) else null) }

    /** 在 24 见方的坐标里画。 */
    fun DrawScope.drawStacked(color: Color, line: Color) = mirrored {
        for (piece in pieces) {
            if (piece.window == null) drawPiece(piece, color, line) else clipPath(piece.window) { drawPiece(piece, color, line) }
        }
    }

    private fun DrawScope.drawPiece(piece: Piece, color: Color, line: Color) {
        // 压在别的身子前面的一块，沿边让出一条缝；只画在后面那块身子上，不漏到卡片上
        if (piece.gap && piece.body != null && piece.behind != null) clipPath(piece.behind) { drawPath(piece.body, line, style = GapPen) }
        val strokes = if (piece.inside) line else color
        piece.line?.let { drawPath(it, strokes, style = Pen) }
        piece.dot?.let { drawPath(it, strokes) }
        if (piece.fill != null) {
            drawPath(piece.fill, color)
            clipPath(piece.fill) {
                piece.line?.let { drawPath(it, line, style = Pen) }
                piece.dot?.let { drawPath(it, line) }
            }
        }
        // 最后描边：线的圆头不会在身子边上咬出缺口
        piece.body?.let { drawPath(it, color, style = Pen) }
    }

    private fun DrawScope.mirrored(draw: DrawScope.() -> Unit) =
        if (autoMirror && layoutDirection == LayoutDirection.Rtl) withTransform({ scale(-1f, 1f, Center) }, draw) else draw()

    private class Piece(part: IconPart, val behind: Path?) {
        val body = part.bodyNodes.pathOrNull()
        val fill = part.fillNodes.pathOrNull()
        val line = part.lineNodes.pathOrNull()
        val dot = part.dotNodes.pathOrNull()
        val window = part.windowNodes.pathOrNull()
        val gap = part.gap
        val inside = part.inside
    }

    private companion object {
        fun List<PathNode>.pathOrNull() = if (isEmpty()) null else toPath()

        fun bodies(parts: List<IconPart>): Path? = parts.mapNotNull { it.fillNodes.pathOrNull() }
            .reduceOrNull { all, next -> Path.combine(PathOperation.Union, all, next) }

        val Center = Offset(12f, 12f)
        val Pen = Stroke(LineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val GapPen = Stroke(LineWidth + 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
}

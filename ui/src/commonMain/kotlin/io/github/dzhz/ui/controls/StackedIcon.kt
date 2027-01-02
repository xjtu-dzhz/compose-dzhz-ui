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
 * 卡片角上的双层图标：前面是选中样子的实心图标，身子里的线用 `line` 的颜色画；后面垫一片同形状的剪影。
 *
 * 不像 [FillIcon] 那样把线镂空：镂空要单独开一层，整页卡片滚动时每张每帧都多一层。
 */
internal class StackedIcon(icon: SoftIcon) {
    private val autoMirror = icon.autoMirror
    private val pieces: List<Piece>

    /** 所有身子合成一片，半透明时叠着的地方不会变深。只有线的图标没有身子。 */
    private val silhouette: Path?

    init {
        var bodies: Path? = null
        pieces = icon.parts.map { part ->
            val piece = Piece(part, behind = bodies)
            bodies = listOfNotNull(bodies, piece.fill).reduceOrNull { all, next -> Path.combine(PathOperation.Union, all, next) }
            piece
        }
        silhouette = bodies
    }

    /** 在 24 见方的坐标里画剪影。 */
    fun DrawScope.drawShadow(color: Color) = mirrored {
        if (silhouette == null) {
            for (piece in pieces) piece.line?.let { drawPath(it, color, style = Pen) }
        } else withTransform({ scale(SilhouetteScale, SilhouetteScale, Center) }) { drawPath(silhouette, color) }
    }

    /** 在 24 见方的坐标里画前面那一层。 */
    fun DrawScope.drawFront(color: Color, line: Color) = mirrored {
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

        val Center = Offset(12f, 12f)
        val Pen = Stroke(LineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val GapPen = Stroke(LineWidth + 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        /** 剪影只填身子不描边，放大一点补上描边占的那一圈。 */
        const val SilhouetteScale = 1.1f
    }
}

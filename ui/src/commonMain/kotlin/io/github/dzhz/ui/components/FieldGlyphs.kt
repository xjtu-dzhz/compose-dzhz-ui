package io.github.dzhz.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/** 细线的眼睛：睁开、合上是同一条眼皮在动，合上时垂下三根睫毛，没有那道斜杠。 */
@Composable
internal fun EyeGlyph(open: Boolean, color: Color, modifier: Modifier = Modifier) {
    val t by animateFloatAsState(if (open) 1f else 0f, spring(1f, 420f, 0.001f))
    Canvas(modifier.size(24.dp)) {
        val u = size.width / 24f
        val line = Stroke(1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun lid(bend: Float) = Path().apply { moveTo(3.2f * u, 12f * u); quadraticTo(12f * u, (12f + bend) * u, 20.8f * u, 12f * u) }
        // 下眼皮不动；上眼皮从下面翻上去
        drawPath(lid(10.4f), color, style = line)
        drawPath(lid(lerp(10.4f, -10.4f, t)), color, style = line)
        if (t > 0.05f) drawCircle(color, 2.7f * u * t, Offset(12f * u, 12f * u), style = line, alpha = t)
        val lash = (1f - t * 2f).coerceIn(0f, 1f)
        if (lash > 0f) for ((x, y, dx) in listOf(Triple(6.6f, 15.1f, -1.3f), Triple(12f, 17.2f, 0f), Triple(17.4f, 15.1f, 1.3f))) {
            drawLine(color, Offset(x * u, y * u), Offset((x + dx * lash) * u, (y + 2.5f * lash) * u), line.width, StrokeCap.Round, alpha = lash)
        }
    }
}

/** 清除：一个细的叉。 */
@Composable
internal fun ClearGlyph(color: Color, modifier: Modifier = Modifier) = Canvas(modifier.size(24.dp)) {
    val a = size.width * 0.32f
    val b = size.width * 0.68f
    drawLine(color, Offset(a, a), Offset(b, b), 1.6.dp.toPx(), StrokeCap.Round)
    drawLine(color, Offset(b, a), Offset(a, b), 1.6.dp.toPx(), StrokeCap.Round)
}

package io.github.dzhz.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 一根细线慢慢卷成环：[curl] 0 = 一条横着的短线，1 = 首尾快要碰上的环。环心在 [center]，环的半径是 [radius]。 */
internal fun DrawScope.curlingLine(center: Offset, radius: Float, curl: Float, color: Color, alpha: Float, width: Float) {
    val turn = (curl.coerceIn(0f, 1f) * 1.86f * PI.toFloat()).coerceAtLeast(0.02f)
    // 线的长度从短到环的周长；弯得越多半径越小，线上每一点都连续地走
    val length = radius * (0.9f + (1.86f * PI.toFloat() - 0.9f) * curl.coerceIn(0f, 1f))
    val r = length / turn
    // 中点从环心的高度落到环的底边，两头往上卷
    val bottom = center.y + radius * curl
    val path = Path()
    for (i in 0..48) {
        val a = turn * (i / 48f - 0.5f)
        val x = center.x + r * sin(a)
        val y = bottom - r * (1f - cos(a))
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, alpha, Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 转着的环：头亮尾淡，[angle] 是头的角度。 */
internal fun DrawScope.cometRing(center: Offset, radius: Float, angle: Float, color: Color, alpha: Float, width: Float) = rotate(angle, center) {
    val brush = Brush.sweepGradient(0f to color.copy(alpha = 0f), 0.12f to color.copy(alpha = 0f), 0.92f to color, 1f to color, center = center)
    drawArc(brush, 30f, 300f, false, center - Offset(radius, radius), Size(radius * 2f, radius * 2f), alpha, Stroke(width, cap = StrokeCap.Butt))
    val end = 330f * PI.toFloat() / 180f
    drawCircle(color, width / 2f, center + Offset(radius * cos(end), radius * sin(end)), alpha)
}

/** 等结果时的环，和下拉刷新同一个。 */
@Composable
fun BusyRing(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val angle by rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)))
    Canvas(modifier.size(size)) { cometRing(this.size.run { Offset(width / 2f, height / 2f) }, this.size.minDimension / 2f - 1.5.dp.toPx(), angle, color, 1f, 2.2.dp.toPx()) }
}

/** 完成：环先合拢，对勾接着画出来。 */
@Composable
fun DoneMark(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drawn.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val line = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = w / 2f - 1.5.dp.toPx()
        val ring = (drawn.value / 0.55f).coerceIn(0f, 1f)
        drawArc(color, -90f, 360f * ring, false, Offset(w / 2f - r, w / 2f - r), Size(r * 2f, r * 2f), 0.5f, line)
        val tick = ((drawn.value - 0.4f) / 0.6f).coerceIn(0f, 1f)
        if (tick > 0f) {
            val whole = Path().apply { moveTo(w * 0.31f, w * 0.52f); lineTo(w * 0.445f, w * 0.655f); lineTo(w * 0.7f, w * 0.375f) }
            val measure = PathMeasure().apply { setPath(whole, false) }
            drawPath(Path().also { measure.getSegment(0f, measure.length * tick, it, true) }, color, style = line)
        }
    }
}

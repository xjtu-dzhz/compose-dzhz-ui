package io.github.dzhz.ui.controls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.EmptyPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * 库里自己画的图标：同一种粗细、圆头圆角。平时用 [outline] 的线条；放进 [IconTile] 用 [duo]，里面多填一层淡的同色；
 * 能选中的用 [FillIcon]，每个图标都有选中的样子。[solid] 只有填满的身子，没有线，适合星星、心这种只有身子的。
 *
 * 应用自己的图标也照这个格式画：24 见方的画布，body 是闭合的身子，line 是其余的线，写 SVG 的路径。
 *
 * 外形按四种骨架画，放在一起才一样大：圆的半径 8.2；方的 15.6 见方，圆角 4.2；横的 16.4 × 13.6，竖的 13.6 × 16.4，圆角 3.6。
 * 两条线之间至少空出一条线的宽度。表示「没有、关掉」时画一个小叉，不画贯穿的斜线。
 */
@Immutable
class SoftIcon internal constructor(val name: String, internal val parts: List<IconPart>, internal val autoMirror: Boolean = false) {
    constructor(name: String, body: String, line: String, autoMirror: Boolean = false) : this(name, listOf(IconPart(body, line, motion = IconMotion(squeeze = Offset(-0.2f, -0.2f)))), autoMirror)

    val outline: ImageVector by lazy { draw(0f) }
    val duo: ImageVector by lazy { draw(0.24f) }
    val solid: ImageVector by lazy { draw(1f, lines = false) }

    internal val stacked by lazy { StackedIcon(this) }

    private fun draw(filled: Float, lines: Boolean = true) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = autoMirror).apply {
        // 选中才长出来的那块，平时没有
        for (part in parts) if (part.motion.grow > 0f) {
            val from = part.motion.from
            // 大多数笔画在原点且没有裁剪窗口，无需为它们建立两层空变换。
            if (from == Offset.Zero && part.window.isEmpty()) {
                drawPart(part, filled, lines)
            } else group(clipPathData = part.windowNodes) {
                group(translationX = from.x, translationY = from.y) { drawPart(part, filled, lines) }
            }
        }
    }.build()

    private fun ImageVector.Builder.drawPart(part: IconPart, filled: Float, lines: Boolean) {
        if (filled > 0f && part.fill.isNotEmpty()) addPath(part.fillNodes, fill = Ink, fillAlpha = filled)
        if (part.body.isNotEmpty()) stroke(part.bodyNodes)
        if (lines && part.line.isNotEmpty()) stroke(part.lineNodes)
        if (part.dot.isNotEmpty()) addPath(part.dotNodes, fill = Ink)
    }

    private fun ImageVector.Builder.stroke(data: List<PathNode>) =
        addPath(data, stroke = Ink, strokeLineWidth = LineWidth, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)

    private companion object {
        val Ink = SolidColor(Color.Black)
    }
}

/**
 * 图标里能单独动的一块。坐标都写选中以后的位置。
 *
 * @param dot 实心的点，没选中时就是主题色
 * @param fill 选中时填哪里，默认是 [body]；身子没画完整的一圈时单独给
 * @param window 只在这个范围里露出来，用来藏在别的东西后面
 * @param gap 填满时和后面那块之间让出一条缝
 * @param inside [line] 和 [dot] 画在别的块的身子里面，填满时镂空
 * @param trace 颜色沿着线走，不从底下灌
 * @param redraw 动的时候把 [line] 从头描一遍
 */
@Immutable
internal class IconPart(
    val body: String = "", val line: String = "", val dot: String = "", val fill: String = body, val window: String = "",
    val gap: Boolean = false, val inside: Boolean = false, val trace: Boolean = false, val redraw: Boolean = false,
    val motion: IconMotion = IconMotion.Still,
) {
    // 静态的几种画法和动画只共用解析后的指令。Path 和画笔归每个动画实例自己所有。
    private val bodyData = nodes(body)
    val bodyNodes by bodyData
    val fillNodes by if (fill == body) bodyData else nodes(fill)
    val lineNodes by nodes(line)
    val dotNodes by nodes(dot)
    val windowNodes by nodes(window)

    private companion object {
        val empty = lazyOf(EmptyPath)
        fun nodes(data: String) = if (data.isEmpty()) empty else lazy { addPathNodes(data) }
    }
}

/**
 * 选中时怎么动。除了 [from] 和 [grow]，动完都回到原样。每样东西按自己的行为配，别都写成跳一下。
 *
 * @param from 没选中时在多远的地方，选中了挪过来
 * @param hop 偏出去再回来
 * @param shake 来回晃着停下
 * @param through 从这一头出去，从另一头进来；配 [IconPart.window] 用
 * @param swing 来回摆几度，慢慢停正
 * @param tilt 歪过去几度再回来
 * @param spin 转几圈；转了还是原样的形状可以不足一圈
 * @param squeeze 宽、高各压掉多少再弹回来，负的是撑大
 * @param flip 绕竖轴翻一整圈
 * @param grow 没选中时多大，0 是没有
 * @param orbit 绕小圈的半径
 * @param pivot 转动、缩放的中心
 * @param times 来回几次
 * @param delay 晚多久开始，占全程的几分之几
 */
@Immutable
internal class IconMotion(
    val from: Offset = Offset.Zero, val hop: Offset = Offset.Zero, val shake: Offset = Offset.Zero, val through: Offset = Offset.Zero,
    val swing: Float = 0f, val tilt: Float = 0f, val spin: Float = 0f, val squeeze: Offset = Offset.Zero, val flip: Boolean = false,
    val grow: Float = 1f, val orbit: Float = 0f, val pivot: Offset = Offset(12f, 12f), val times: Int = 1, val delay: Float = 0f,
) {
    fun progress(act: Float) = ((act - delay) / (1f - delay)).coerceIn(0f, 1f)

    companion object { val Still = IconMotion() }
}

internal const val LineWidth = 1.9f

/** 只有线的图标选中时粗多少。 */
private const val Bolder = 0.7f

private val linePen = Stroke(LineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun pen(width: Float = LineWidth, effect: PathEffect? = null) =
    if (width == LineWidth && effect == null) linePen else Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect)

private val SlowDown = Easing { 1f - (1f - it).pow(3) }

/** 冲过头一点再回来。 */
private val Overshoot = Easing { 1f - exp(-6f * it) * cos(7f * it) * (1f - it) }

/**
 * 能选中的图标：[on] 时颜色从底下灌满，图标跟着做它自己的动作；取消时安静退掉，半路改主意就从当时的样子接着走。第一次出现就选中的直接是满的。
 *
 * 有身子的填满身子，里面的线镂空，外面的线留着；箭头、加号这类只有线的，线变粗。系统要求减弱动效时只变颜色。
 */
@Composable
fun FillIcon(icon: SoftIcon, on: Boolean, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = DzhzTheme.colors.accent, size: Dp = 24.dp) {
    val rest = DzhzTheme.colors.muted
    val calm = LocalReducedEffects.current
    IconTipLabel(contentDescription)
    val drawn = remember(icon) { icon.parts.map(::DrawnPart) }
    val layerPaint = remember { Paint() }
    val target = if (on) 1f else 0f
    val millis = if (on) 640 else 260
    val filled = animateFloatAsState(target, tween(millis, easing = SlowDown))
    val moved = animateFloatAsState(target, if (calm) snap() else tween(millis, easing = if (on) Overshoot else SlowDown))
    val act = remember(icon) { Animatable(target) }
    LaunchedEffect(icon, on, calm) {
        when {
            calm -> act.snapTo(target)
            on -> act.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            // 动作做完时和没做一样，直接归零，不倒着再演一遍
            act.value == 1f -> act.snapTo(0f)
            else -> act.animateTo(0f, tween(260))
        }
    }
    Canvas(modifier.size(size).semantics { if (contentDescription != null) this.contentDescription = contentDescription }) {
        drawFilling(drawn, layerPaint, icon.autoMirror, filled.value.coerceIn(0f, 1f), moved.value, act.value, rest, tint)
    }
}

private class DrawnPart(val part: IconPart) {
    val body = part.bodyNodes.toPath()
    val fill = if (part.fill == part.body) body else part.fillNodes.toPath()
    val line = part.lineNodes.toPath()
    val dot = part.dotNodes.toPath()
    val window = if (part.window.isEmpty()) null else part.windowNodes.toPath()

    /** 最长的一笔有多长；几笔一起描，短的先描完。 */
    val length = if (part.trace || part.redraw) part.line.split('M').filter { it.isNotBlank() }.maxOf { stroke ->
        PathMeasure().run { setPath(path("M$stroke"), false); length }
    } else 0f

    /** 描到 [part] 这么多时的虚线，整条都在时不用。 */
    fun drawnUpTo(part: Float) = if (part < 1f) PathEffect.dashPathEffect(floatArrayOf(length * part, length * 2f)) else null

    private fun path(data: String) = if (data.isEmpty()) Path() else PathParser().parsePathString(data).toPath()
}

/** 没选中的颜色一层，选中的颜色一层，按灌到的高度分开。每层先用黑色画形状再一次上色：颜色半透明时，叠着的地方不会变深。 */
private fun DrawScope.drawFilling(parts: List<DrawnPart>, layerPaint: Paint, autoMirror: Boolean, filled: Float, moved: Float, act: Float, rest: Color, tint: Color) {
    val mirrored = autoMirror && layoutDirection == LayoutDirection.Rtl
    val level = 24f * (1f - filled)
    val onlyLines = parts.all { it.part.body.isEmpty() && it.part.dot.isEmpty() }
    val width = if (onlyLines) LineWidth + Bolder * filled else LineWidth
    fun DrawScope.each(draw: DrawScope.(DrawnPart) -> Unit) = parts.forEach { place(it, moved, act) { draw(it) } }

    if (filled < 1f) tinted(lerp(rest, tint, filled), mirrored, layerPaint) {
        clipRect(-Room, -Room, 24f + Room, level) {
            each { if (!it.part.trace) { drawPath(it.body, Color.Black, style = pen()); drawStrokes(it, width, act) } }
        }
        each { if (it.part.trace) drawPath(it.line, Color.Black, style = pen(width)) }
    }
    // 没选中时，第二层只画实心点。没有点的图标不用保存一张透明图层。
    if (filled == 0f && parts.none { it.part.dot.isNotEmpty() }) return
    tinted(tint, mirrored, layerPaint) {
        if (filled < 1f) clipRect(-Room, -Room, 24f + Room, level) { each { drawPath(it.dot, Color.Black) } }
        if (filled > 0f) {
            clipRect(-Room, level, 24f + Room, 24f + Room) { each { if (!it.part.trace) drawSelected(it, width, act) } }
            each { if (it.part.trace) drawPath(it.line, Color.Black, style = pen(effect = it.drawnUpTo(filled * 1.3f))) }
        }
    }
}

private fun DrawScope.drawStrokes(it: DrawnPart, width: Float, act: Float, blendMode: BlendMode = BlendMode.SrcOver) {
    if (!it.part.redraw || act <= 0f || act >= 1f) return drawPath(it.line, Color.Black, style = pen(width), blendMode = blendMode)
    val left = 1f - it.part.motion.progress(act)
    // 还没轮到的先不画
    if (left < 1f) drawPath(it.line, Color.Black, style = pen(width, it.drawnUpTo(1f - left * left)), blendMode = blendMode)
}

private fun DrawScope.drawSelected(it: DrawnPart, width: Float, act: Float) {
    if (it.part.gap) drawPath(it.body, Color.Black, style = pen(LineWidth + 2.5f), blendMode = BlendMode.DstOut)
    val mode = if (it.part.inside) BlendMode.DstOut else BlendMode.SrcOver
    drawStrokes(it, width, act, mode)
    drawPath(it.dot, Color.Black, blendMode = mode)
    if (it.part.fill.isEmpty()) return
    drawPath(it.body, Color.Black, style = pen())
    drawPath(it.fill, Color.Black)
    clipPath(it.fill) {
        drawStrokes(it, width, act, BlendMode.DstOut)
        drawPath(it.dot, Color.Black, blendMode = BlendMode.DstOut)
        // 外面的线搭在身子上，圆头会在边上咬出缺口，沿边补一圈
        drawPath(it.body, Color.Black, style = pen(LineWidth + 0.3f))
    }
}

/** 摆动、偏出去的时候会超出画布，四周多留这么多。 */
private const val Room = 4f

/** 在 24 见方的坐标里画，单独一层，画完统一换成 [color]。 */
private fun DrawScope.tinted(color: Color, mirrored: Boolean, paint: Paint, draw: DrawScope.() -> Unit) {
    val room = Size(size.width * Room / 24f, size.height * Room / 24f)
    val area = Rect(-room.width, -room.height, size.width + room.width, size.height + room.height)
    drawContext.canvas.saveLayer(area, paint)
    withTransform({
        if (mirrored) scale(-1f, 1f)
        scale(size.width / 24f, size.height / 24f, Offset.Zero)
    }, draw)
    drawRect(color, area.topLeft, area.size, blendMode = BlendMode.SrcIn)
    drawContext.canvas.restore()
}

private fun DrawScope.place(it: DrawnPart, moved: Float, act: Float, draw: DrawScope.() -> Unit) {
    val motion = it.part.motion
    val at = motion.progress(act)
    val round = 2f * PI.toFloat() * at
    // 出去再回来；来回几次的一次比一次小
    val bump = if (motion.times == 1) sin(round / 2f) else abs(sin(round / 2f * motion.times)) * (1f - at / 2f)
    val wave = sin(round * motion.times) * (1f - at)
    val lap = 2f * at
    val gone = if (lap < 1f) lap * lap else -(2f - lap) * (2f - lap)
    val away = motion.from * (1f - moved) + motion.hop * bump + motion.shake * wave + motion.through * gone +
        Offset(sin(round), 1f - cos(round)) * motion.orbit
    val turn = motion.swing * wave + motion.tilt * bump + 360f * motion.spin * at
    val grown = motion.grow + (1f - motion.grow) * moved
    val wide = grown * (1f - motion.squeeze.x * bump) * if (motion.flip) cos(round) else 1f
    val tall = grown * (1f - motion.squeeze.y * bump)
    // 压成一条线时矩阵不可逆，这一帧不画
    if (abs(wide) < 0.01f || abs(tall) < 0.01f) return
    fun DrawScope.shifted() = withTransform({
        translate(away.x, away.y)
        rotate(turn, motion.pivot)
        scale(wide, tall, motion.pivot)
    }, draw)
    if (it.window == null) shifted() else clipPath(it.window) { shifted() }
}

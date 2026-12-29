package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.RollingNumberText
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.page.ownsHorizontalDrag
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2

/** 圆环上的一段。 */
@Immutable
data class RingPart(val value: Float, val color: Color, val label: String = "")

/**
 * 圆环图，手感和 [TouchChart] 一样：按着环划，一团光和一颗白点贴着手指走，走到的那段亮、其余退淡，中间的数字滚过去，松手回到总数。
 * 点一下停在那一段，再点它或点中间放开。只有一段时就是进度环。
 *
 * @param total 一整圈是多少；不给就按各段之和铺满，给了，剩下的露出底环。中间的数字始终是各段之和，不是它
 * @param title 没看哪一段时，数字下面写的字
 * @param format 数字怎么写；不给就不写数，中间放 [center]
 * @param picked 点中了第几段，-1 是没有；给了 [onPick] 才能点
 * @param onLook 手指正划到第几段，离开时给 -1；图例要跟着动时接它
 * @param description 读屏念的一整句
 */
@Composable
fun RingChart(
    parts: List<RingPart>,
    description: String,
    modifier: Modifier = Modifier,
    total: Float? = null,
    title: String = "",
    format: ((Float) -> String)? = null,
    size: Dp = 200.dp,
    stroke: Dp = size * 0.1f,
    picked: Int = -1,
    onPick: ((Int) -> Unit)? = null,
    onLook: ((Int) -> Unit)? = null,
    center: @Composable () -> Unit = {},
) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val calm = LocalReducedEffects.current
    val sum = parts.sumOf { it.value.toDouble() }.toFloat()
    // 各段加起来超过一整圈时按铺满算，不会绕回去压住开头
    val whole = maxOf(total ?: sum, sum, 0.0001f)
    val spans = remember(parts, whole) { ringSpans(parts.map { it.value }, whole) }
    var looking by remember { mutableIntStateOf(-1) }
    val now = if (looking in parts.indices) looking else picked.takeIf { it in parts.indices } ?: -1
    val finger = remember { mutableFloatStateOf(0f) }
    val angle = remember { Animatable(0f) }
    val focus = animateFloatAsState(if (now >= 0) 1f else 0f, spring(1f, if (now >= 0) 380f else 200f, 0.001f))
    var last by remember(parts) { mutableIntStateOf(0) }
    if (now >= 0 && last != now) last = now
    val dims = parts.indices.map { i -> key(i) { animateFloatAsState(if (now < 0 || i == now) 1f else 0.26f, tween(220)) } }
    val open = remember { Animatable(if (calm) 1f else 0f) }
    LaunchedEffect(Unit) { open.animateTo(1f, tween(1000, easing = LinearEasing)) }
    // 划着时光点贴着手指；停住时滑到那一段的正中
    LaunchedEffect(now, looking >= 0, spans) {
        if (now < 0) return@LaunchedEffect
        if (looking >= 0) snapshotFlow { finger.floatValue }.collect { angle.snapTo(it) }
        else { val (from, to) = spans[now]; val mid = (from + to) / 2f; if (focus.value < 0.08f) angle.snapTo(mid) else angle.animateTo(mid, spring(0.9f, 300f)) }
    }
    val pick by rememberUpdatedState(onPick)
    val look by rememberUpdatedState(onLook)
    val held by rememberUpdatedState(picked)
    // 划到哪段会让外面重画，数据跟着重新给一份：手势不能因此重来，要用时现取
    val around by rememberUpdatedState(spans)
    Box(modifier.size(size).semantics { contentDescription = description }, Alignment.Center) {
        Canvas(
            Modifier.matchParentSize().then(
                if (onPick == null) Modifier else Modifier.ownsHorizontalDrag().pointerInput(Unit) {
                    fun angleAt(p: Offset): Float { val d = p - Offset(this.size.width / 2f, this.size.height / 2f); return (atan2(d.y, d.x) * 180f / PI.toFloat() + 450f) % 360f }
                    fun partAt(a: Float) = around.indexOfFirst { a < it.second }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val mid = Offset(this@pointerInput.size.width / 2f, this@pointerInput.size.height / 2f)
                        val far = (down.position - mid).getDistance()
                        val onRing = far > mid.x - stroke.toPx() * 2.4f
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                            if (change.isConsumed) return@awaitEachGesture
                            if (!change.pressed) {
                                change.consume()
                                val hit = if (onRing) partAt(angleAt(down.position)) else -1
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                pick?.invoke(if (hit == held) -1 else hit)
                                return@awaitEachGesture
                            }
                            val moved = change.position - down.position
                            if (moved.getDistance() > viewConfiguration.touchSlop) {
                                if (!onRing) return@awaitEachGesture
                                // 顺着环走才归它，朝着圆心或往外走的让给页面滚动
                                val out = (down.position - mid) / far.coerceAtLeast(1f)
                                if (abs(moved.x * out.x + moved.y * out.y) > abs(moved.x * out.y - moved.y * out.x)) return@awaitEachGesture
                                change.consume()
                                break
                            }
                        }
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                val a = angleAt(change.position)
                                finger.floatValue = a
                                val hit = partAt(a)
                                if (hit >= 0 && hit != looking) { looking = hit; haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); look?.invoke(hit) }
                                change.consume()
                                if (!change.pressed) break
                            }
                        } finally {
                            looking = -1
                            look?.invoke(-1)
                        }
                    }
                },
            ),
        ) {
            val wide = stroke.toPx()
            val r = this.size.minDimension / 2f - wide / 2f - 2.dp.toPx()
            val several = parts.count { it.value > 0f } > 1
            if (total != null) drawCircle(scheme.ink, r, alpha = 0.07f, style = Stroke(wide))
            parts.forEachIndexed { i, part ->
                if (part.value <= 0f) return@forEachIndexed
                val grown = ((open.value * 1.5f - i * 0.16f).coerceIn(0f, 1f)).let { 1f - (1f - it) * (1f - it) * (1f - it) }
                if (grown <= 0f) return@forEachIndexed
                val (from, to) = spans[i]
                val gap = if (several) ringGap(to - from) else 0f
                val sweep = (to - from - gap) * grown
                val seen = dims[i].value
                val thick = wide + 3.dp.toPx() * focus.value * (if (i == now) 1f else 0f)
                val inner = (r - thick / 2f).coerceAtLeast(0f)
                val outer = r + thick / 2f
                val corner = ringCorner(inner, outer, sweep)
                val shape = Path().apply { addRingPart(this@Canvas.center, inner, outer, sweep, corner) }
                rotate(from - 90f + gap / 2f) {
                    // 只有一段时是进度，从淡到深看得出往哪边走；好几段时是平的，和图例同一个颜色
                    val brush = if (parts.size > 1) SolidColor(part.color)
                    else Brush.sweepGradient(0f to part.color.copy(alpha = part.color.alpha * 0.62f), (sweep / 360f).coerceIn(0.01f, 1f) to part.color)
                    drawPath(shape, brush, seen)
                    if (parts.size == 1) {
                        val a = sweep * PI.toFloat() / 180f - asin((corner / r).coerceIn(0f, 1f))
                        drawCircle(Color.White, corner * 0.4f, this.center + Offset(kotlin.math.cos(a), kotlin.math.sin(a)) * r)
                    }
                }
            }
            val lit = focus.value
            if (lit > 0.01f && last in parts.indices) {
                val a = (angle.value - 90f) * PI.toFloat() / 180f
                val at = this.center + Offset(kotlin.math.cos(a), kotlin.math.sin(a)) * r
                val hue = parts[last].color
                val far = r * 0.62f
                drawCircle(Brush.radialGradient(listOf(hue.copy(alpha = 0.42f * lit), hue.copy(alpha = 0f)), at, far), far, at)
                drawCircle(Color.White, wide * 0.24f * lit, at)
            }
        }
        if (format == null) center() else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RollingNumberText((if (now < 0) sum else parts[now].value).toDouble(), { format(it.toFloat()) }, style = DzhzTheme.type.large, color = scheme.ink, fontWeight = FontWeight.Medium, durationMillis = 260)
            SoftSwap(if (now < 0) title else parts[now].label, blur = 5.dp) { if (it.isNotBlank()) Text(it, style = DzhzTheme.type.note, color = scheme.muted) }
        }
    }
}

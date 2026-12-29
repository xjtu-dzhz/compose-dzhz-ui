package io.github.dzhz.ui.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** 相邻两段之间空多少度。 */
internal const val RING_GAP = 2.6f

/** 再小的一段也画出这么多度。 */
private const val RING_LEAST = 1.5f

/**
 * 各段从几度到几度，从正上方起，一段接一段、合起来不超过一圈。
 * 太小的段补到看得见：先占空着的底环，占满了再从大段里按比例扣；段多到补不起时大家平分。
 */
internal fun ringSpans(values: List<Float>, whole: Float): List<Pair<Float, Float>> {
    val natural = values.map { it.coerceAtLeast(0f) / whole * 360f }
    val shown = natural.count { it > 0f }
    val wanted = if (shown > 1) RING_LEAST + RING_GAP else RING_LEAST
    val budget = natural.sumOf { if (it > 0f) maxOf(it, wanted).toDouble() else 0.0 }.toFloat().coerceAtMost(360f)
    val least = minOf(wanted, budget / shown.coerceAtLeast(1))
    val lifted = BooleanArray(values.size)
    var scale = 1f
    // 扣过以后可能又有段落到最小以下，补到没有为止
    while (true) {
        val rest = natural.indices.filter { natural[it] > 0f && !lifted[it] }
        val free = budget - lifted.count { it } * least
        val sum = rest.sumOf { natural[it].toDouble() }.toFloat()
        scale = if (sum > 0f && shown > 1) (free / sum).coerceAtLeast(0f) else 1f
        val short = rest.filter { natural[it] * scale < least }
        if (short.isEmpty()) break
        short.forEach { lifted[it] = true }
    }
    var at = 0f
    return natural.mapIndexed { i, own ->
        val from = at
        at += if (own <= 0f) 0f else if (lifted[i]) least else own * scale
        from to at
    }
}

/** 一段占 [slot] 度时，两头合起来空出多少：平时是 [RING_GAP]，地方不够就跟着变窄。 */
internal fun ringGap(slot: Float): Float = minOf(RING_GAP, slot * 0.4f)

/** 环上长 [sweep] 度的一段，两头的圆角最大能有多大：放得下就是半个线宽，放不下按角度收小。 */
internal fun ringCorner(inner: Float, outer: Float, sweep: Float): Float {
    val full = (outer - inner) / 2f
    if (sweep >= 180f) return full
    // 靠里的两个角先挤到一起，按它们算
    val s = sin(sweep.coerceAtLeast(0f) / 2f * RAD)
    return if (s >= 1f) full else minOf(full, inner * s / (1f - s))
}

/** 从 0 度（右边）顺时针画 [sweep] 度的一段环，四角是 [corner]，全部落在这个角度以内。 */
internal fun Path.addRingPart(center: Offset, inner: Float, outer: Float, sweep: Float, corner: Float) {
    fun box(at: Offset, r: Float) = Rect(at, r)
    fun on(r: Float, degrees: Float) = center + Offset(cos(degrees * RAD), sin(degrees * RAD)) * r
    // 圆角太小时直接是直角，免得除以零
    val c = if (corner < 0.05f) 0f else corner
    val far = outer - c
    val near = inner + c
    val a = if (c == 0f) 0f else minOf(asin((c / far).coerceAtMost(1f)) / RAD, sweep / 2f)
    val b = if (c == 0f) 0f else minOf(asin((c / near).coerceAtMost(1f)) / RAD, sweep / 2f)
    arcTo(box(center, outer), a, sweep - a * 2f, true)
    if (c > 0f) {
        arcTo(box(on(far, sweep - a), c), sweep - a, 90f + a, false)
        arcTo(box(on(near, sweep - b), c), sweep + 90f, 90f - b, false)
    }
    arcTo(box(center, inner), sweep - b, -(sweep - b * 2f), false)
    if (c > 0f) {
        arcTo(box(on(near, b), c), 180f + b, 90f - b, false)
        arcTo(box(on(far, a), c), 270f, 90f + a, false)
    }
    close()
}

private const val RAD = (PI / 180.0).toFloat()

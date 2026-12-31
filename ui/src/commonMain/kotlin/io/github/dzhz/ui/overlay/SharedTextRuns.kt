package io.github.dzhz.ui.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.effect.graphemes
import io.github.dzhz.ui.motion.smooth

/*
 * 共享字两头写得不一样时（列表里是短标题，详情里是全文）的飞法：两边都有的那几段各自飞到新的位置，
 * 只在一边有的淡出、淡入。字一样的仍旧整行缩放，见 [drawSharedTextFlight]。
 */

/** 两头都有的一段字：在各自那句里从第几个字符起、多长。 */
internal data class SharedRun(val from: Int, val to: Int, val length: Int)

/**
 * 两句话里对得上的段，按先后排，不交叉：先认最长的一段，再到它两边接着找。
 * 单个字对上多半是碰巧，不算；对上的加起来不到短的那句一半，就当是两句不同的话，返回空。
 */
internal fun sharedRuns(from: String, to: String): List<SharedRun> {
    // 按人眼看到的字比，不把表情从中间切开
    val a = graphemes(from)
    val b = graphemes(to)
    val out = ArrayList<SharedRun>()
    val startA = a.runningFold(0) { at, it -> at + it.length }
    val startB = b.runningFold(0) { at, it -> at + it.length }

    fun match(a0: Int, a1: Int, b0: Int, b1: Int) {
        if (a1 - a0 < MinRun || b1 - b0 < MinRun) return
        var best = 0
        var bestA = 0
        var bestB = 0
        var above = IntArray(b1 - b0 + 1)
        for (i in a0 until a1) {
            val row = IntArray(b1 - b0 + 1)
            for (j in b0 until b1) if (a[i] == b[j]) {
                val n = above[j - b0] + 1
                row[j - b0 + 1] = n
                if (n > best) {
                    best = n
                    bestA = i - n + 1
                    bestB = j - n + 1
                }
            }
            above = row
        }
        if (best < MinRun) return
        match(a0, bestA, b0, bestB)
        out += SharedRun(startA[bestA], startB[bestB], startA[bestA + best] - startA[bestA])
        match(bestA + best, a1, bestB + best, b1)
    }
    match(0, a.size, 0, b.size)
    return if (out.sumOf { it.length } * 2 >= minOf(from.length, to.length)) out else emptyList()
}

/** 按两份排版切好的块，都是各自排版里的坐标，每块只在一行里。 */
internal class SharedTextPieces(
    /** 两头都有的：元素那份里的位置、标题那份里的位置。 */
    val both: List<Pair<Rect, Rect>>,
    val fromOnly: List<Rect>,
    val toOnly: List<Rect>,
)

/** 记着上一次切好的块：排版没换就不重切，绘制时每帧来要。 */
internal class SharedTextMatcher {
    private var from: TextLayoutResult? = null
    private var to: TextLayoutResult? = null
    private var pieces: SharedTextPieces? = null

    /** 两头字一样、对不上、或从右往左排的，返回 null，照整行缩放的老办法画。 */
    fun match(from: TextLayoutResult, to: TextLayoutResult): SharedTextPieces? {
        if (this.from !== from || this.to !== to) {
            this.from = from
            this.to = to
            pieces = cut(from, to)
        }
        return pieces
    }

    private fun cut(from: TextLayoutResult, to: TextLayoutResult): SharedTextPieces? {
        if (from.lineCount == 0 || to.lineCount == 0 || from.layoutInput.text.text == to.layoutInput.text.text) return null
        if (from.layoutInput.layoutDirection == LayoutDirection.Rtl || to.layoutInput.layoutDirection == LayoutDirection.Rtl) return null
        val a = from.shownText()
        val b = to.shownText()
        val runs = sharedRuns(a, b)
        if (runs.isEmpty()) return null
        val both = ArrayList<Pair<Rect, Rect>>()
        val fromOnly = ArrayList<Rect>()
        val toOnly = ArrayList<Rect>()
        var atA = 0
        var atB = 0
        for (run in runs) {
            from.eachLine(atA, run.from) { s, e -> from.boxOf(s, e)?.let(fromOnly::add) }
            to.eachLine(atB, run.to) { s, e -> to.boxOf(s, e)?.let(toOnly::add) }
            // 哪一头换行都从那里断开，每块在两头各自都是一行里的
            from.eachLine(run.from, run.from + run.length) { s, e ->
                val shift = run.to - run.from
                to.eachLine(s + shift, e + shift) { ts, te ->
                    val start = from.boxOf(ts - shift, te - shift)
                    val end = to.boxOf(ts, te)
                    if (start != null && end != null) both += start to end
                }
            }
            atA = run.from + run.length
            atB = run.to + run.length
        }
        from.eachLine(atA, a.length) { s, e -> from.boxOf(s, e)?.let(fromOnly::add) }
        to.eachLine(atB, b.length) { s, e -> to.boxOf(s, e)?.let(toOnly::add) }
        from.ellipsisBox(a.length)?.let(fromOnly::add)
        to.ellipsisBox(b.length)?.let(toOnly::add)
        return SharedTextPieces(both, fromOnly, toOnly)
    }
}

/** 真露在外面的字：被省略号吃掉的不算。 */
private fun TextLayoutResult.shownText(): String =
    layoutInput.text.text.let { it.substring(0, getLineEnd(lineCount - 1, visibleEnd = true).coerceIn(0, it.length)) }

private inline fun TextLayoutResult.eachLine(start: Int, end: Int, block: (Int, Int) -> Unit) {
    var at = start
    while (at < end) {
        val line = getLineForOffset(at)
        val stop = if (line >= lineCount - 1) end else getLineEnd(line).coerceIn(at + 1, end)
        block(at, stop)
        at = stop
    }
}

/** 同一行里 [start] 到 [end] 这几个字占的地方，高度取整行；空白、没宽度的返回 null。 */
private fun TextLayoutResult.boxOf(start: Int, end: Int): Rect? {
    val line = getLineForOffset(start)
    val left = getBoundingBox(start).left
    val right = getBoundingBox(end - 1).right
    return if (right > left) Rect(left, getLineTop(line), right, getLineBottom(line)) else null
}

private fun TextLayoutResult.ellipsisBox(shown: Int): Rect? {
    val line = lineCount - 1
    if (!isLineEllipsized(line)) return null
    val left = if (shown > getLineStart(line)) getBoundingBox(shown - 1).right else getLineLeft(line)
    val right = getLineRight(line)
    return if (right > left) Rect(left, getLineTop(line), right, getLineBottom(line)) else null
}

/**
 * 逐段飞：两头都有的从元素里的位置、字号插到标题里的，途中按 [swap] 换手；元素独有的先退，标题独有的等位置让出来再出。
 * [t] 为 0、1 那两帧和两头真正的字重合。
 */
internal fun DrawScope.drawSharedPieces(pieces: SharedTextPieces, from: SharedTextEnd, to: SharedTextEnd, t: Float, swap: Float) {
    val fe = textSizeOf(from.layout)
    val fh = textSizeOf(to.layout)
    val ax = lerp(fe * from.kx, fh * to.kx, t)
    val ay = lerp(fe * from.ky, fh * to.ky, t)
    val leaving = 1f - smooth(t / LeaveEnd)
    for (box in pieces.fromOnly) drawTextPiece(from.layout, box, from.placeOf(box), from.kx, from.ky, leaving * from.alpha)
    val coming = smooth((t - ComeStart) / (ComeEnd - ComeStart))
    for (box in pieces.toOnly) drawTextPiece(to.layout, box, to.placeOf(box), to.kx, to.ky, coming * to.alpha)
    for ((start, end) in pieces.both) {
        val at = lerp(from.placeOf(start), to.placeOf(end), t)
        if (swap < 1f) drawTextPiece(from.layout, start, at, ax / fe, ay / fe, (1f - swap) * from.alpha)
        if (swap > 0f) drawTextPiece(to.layout, end, at, ax / fh, ay / fh, swap * to.alpha)
    }
}

/** 排版里的一块，中心此刻在屏幕上的位置。 */
private fun SharedTextEnd.placeOf(box: Rect): Offset =
    Offset(center.x + (box.center.x - inkLocal.center.x) * kx, center.y + (box.center.y - inkLocal.center.y) * ky)

/** 只画排版里 [box] 那一块，中心贴到 [at]。 */
private fun DrawScope.drawTextPiece(layout: TextLayoutResult, box: Rect, at: Offset, kx: Float, ky: Float, alpha: Float) {
    if (alpha <= 0f) return
    val origin = sharedTextOrigin(box.center, at, kx, ky)
    withTransform({
        translate(origin.x, origin.y)
        scale(kx, ky, pivot = Offset.Zero)
        clipRect(box.left, box.top, box.right, box.bottom)
    }) {
        drawText(layout, alpha = alpha.coerceIn(0f, 1f))
    }
}

/** 对上几个字才算一段。 */
private const val MinRun = 2

// 按整段进度：独有的字退场用掉的、入场的起止。入场晚一点，不和正飞过来的字叠在一起
private const val LeaveEnd = 0.3f
private const val ComeStart = 0.35f
private const val ComeEnd = 0.85f

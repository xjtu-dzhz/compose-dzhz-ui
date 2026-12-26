package io.github.dzhz.ui.schedule

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color

/** 纵轴上的一行：一节课、一个时段。[from]、[to] 是距 0 点的分钟。[optional] 的行平时不画，有东西落到那里才加上。 */
@Immutable
data class WeekRow(val label: String, val from: Int, val to: Int, val optional: Boolean = false)

/**
 * 有几天按另一套时间走，例如换季那一周。
 *
 * @param rows 另一套时间，和正常那套一行对一行
 * @param days 哪几天按它走，0 是第一列
 * @param mark 左轴上写在这套时间前面的字
 */
@Immutable
class WeekShift(val rows: List<WeekRow>, val days: Set<Int>, val mark: String = "")

/** 周表里的一件事。 */
@Immutable
data class WeekItem(
    /** 身份：数据刷新后还是同一个，按压和长出来的面板才跟着它走。 */
    val key: String,
    /** 第几列，0 开始。 */
    val day: Int,
    /** 起止，距 0 点的分钟。 */
    val from: Int,
    val to: Int,
    val title: String,
    val color: Color,
    /** 名字下面一行，例如地点。 */
    val note: String = "",
    /** 再下面一行。 */
    val detail: String = "",
    /** 名字上面的小标签。 */
    val tag: String = "",
    /** 右上角的一颗点；`Color.Unspecified` 用字的颜色，null 不画。 */
    val dot: Color? = null,
    /** 别人的：只垫一层浅底、描虚线，不和自己的抢位置。 */
    val ghost: Boolean = false,
)

/** 再短也按这么多分钟画，不至于缩成一条线点不到；算不算重叠也按这个长度。 */
internal const val MIN_ITEM_MINUTES = 20

/** 两行之间空这么久，就留一条看不见的带，有东西落进去才放开。 */
private const val GAP_MINUTES = 60

/** 纵轴的一条。[row] 是第几行，时段带是 null。 */
internal data class WeekBand(val row: Int?, val label: String, val main: Pair<Int, Int>, val shifted: Pair<Int, Int>)

/** 落好位的一件事，[start]、[end] 是行刻度：第 i 条占 `[i, i+1)`，小数是在里面的比例。 */
internal data class PlacedItem(val item: WeekItem, val start: Float, val end: Float, val key: String = item.key)

/** 一条带里的一段，[taken] 是有东西占着。 */
internal data class BandPiece(val from: Float, val to: Float, val taken: Boolean)

/** 同一天里时间上连着重叠的几件事，合成一格左右翻。 */
internal data class WeekCluster(val items: List<PlacedItem>, val start: Float, val end: Float)

internal class WeekLayout(val bands: List<WeekBand>, val items: List<PlacedItem>) {
    fun taken(index: Int) = items.any { it.start < index + 1 && it.end > index }

    fun position(minute: Int, shifted: Boolean): Float = positionOf(bands.map { if (shifted) it.shifted else it.main }, minute)

    fun pieces(index: Int): List<BandPiece> {
        val spans = items.mapNotNull { p ->
            val from = (p.start - index).coerceAtLeast(0f)
            val to = (p.end - index).coerceAtMost(1f)
            if (to > from) from to to else null
        }.sortedBy { it.first }
        val out = mutableListOf<BandPiece>()
        var at = 0f
        for ((from, to) in spans) {
            if (to <= at) continue
            if (from > at) out += BandPiece(at, from, false)
            val last = out.lastOrNull()
            if (last != null && last.taken) out[out.lastIndex] = last.copy(to = to) else out += BandPiece(maxOf(from, at), to, true)
            at = to
        }
        if (at < 1f) out += BandPiece(at, 1f, false)
        return out
    }

    fun clusters(): List<WeekCluster> = items.filter { !it.item.ghost }.groupBy { it.item.day }.values.flatMap { day ->
        val groups = mutableListOf<MutableList<PlacedItem>>()
        var end = Float.NEGATIVE_INFINITY
        for (p in day.sortedWith(compareBy({ it.start }, { it.end }))) {
            if (groups.isNotEmpty() && p.start < end) groups.last() += p else { groups += mutableListOf(p); end = p.end }
            end = maxOf(end, p.end)
        }
        groups.map { g -> WeekCluster(g, g.minOf { it.start }, g.maxOf { it.end }) }
    }
}

private fun positionOf(times: List<Pair<Int, Int>>, minute: Int): Float {
    times.forEachIndexed { i, (from, to) ->
        // 落在两行之间的小空档里：贴到下一行的上沿
        if (minute < from) return i.toFloat()
        if (minute <= to) return i + (minute - from).toFloat() / (to - from).coerceAtLeast(1)
    }
    return times.size.toFloat()
}

internal fun layoutWeek(days: Int, rows: List<WeekRow>, items: List<WeekItem>, shift: WeekShift?, early: String, late: String): WeekLayout {
    require(rows.isNotEmpty()) { "周表至少要有一行" }
    require(shift == null || shift.rows.size == rows.size) { "两套时间的行数要一样" }
    fun sheet(shifted: Boolean) = if (shifted && shift != null) shift.rows else rows
    val clocks = items.filter { it.day in 0 until days }.map { item ->
        val end = maxOf(item.to, item.from + MIN_ITEM_MINUTES).coerceAtMost(24 * 60)
        Triple(item, shift != null && item.day in shift.days, minOf(item.from, end - MIN_ITEM_MINUTES) to end)
    }
    val last = rows.indices.last { i -> !rows[i].optional || clocks.any { (_, shifted, clock) -> clock.second > sheet(shifted)[i].from } }
    val bands = mutableListOf<WeekBand>()
    if (clocks.any { (_, shifted, clock) -> clock.first < sheet(shifted)[0].from }) {
        val first = clocks.minOf { it.third.first }
        bands += WeekBand(null, early, first to rows[0].from, first to sheet(true)[0].from)
    }
    for (i in 0..last) {
        val other = sheet(true)
        if (i > 0 && rows[i].from - rows[i - 1].to >= GAP_MINUTES) bands += WeekBand(null, "", rows[i - 1].to to rows[i].from, other[i - 1].to to other[i].from)
        bands += WeekBand(i, rows[i].label, rows[i].from to rows[i].to, other[i].from to other[i].to)
    }
    if (clocks.any { (_, shifted, clock) -> clock.second > sheet(shifted)[last].to }) {
        val end = clocks.maxOf { it.third.second }
        bands += WeekBand(null, late, rows[last].to to maxOf(end, rows[last].to), sheet(true)[last].to to maxOf(end, sheet(true)[last].to))
    }
    val main = bands.map { it.main }
    val moved = bands.map { it.shifted }
    // 两条一模一样的（来源重复给了）按先后补个序号：身份撞了，翻页会直接崩
    val seen = HashMap<String, Int>()
    return WeekLayout(bands, clocks.map { (item, shifted, clock) ->
        val times = if (shifted) moved else main
        val same = if (item.ghost) "ghost:" + item.key else item.key
        val n = seen[same] ?: 0
        seen[same] = n + 1
        PlacedItem(item, positionOf(times, clock.first), positionOf(times, clock.second), if (n == 0) same else "$same#$n")
    })
}

package io.github.dzhz.ui.schedule

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.addContinuousRoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.surface.ContinuousCapsule
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.feedback.overScrollVertical
import io.github.dzhz.ui.glass.GlassMenuScope
import io.github.dzhz.ui.glass.ReportScrollOffset
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.overlay.LocalMorphViewport
import io.github.dzhz.ui.overlay.morphViewport
import io.github.dzhz.ui.overlay.rememberMorphViewport
import io.github.dzhz.ui.overlay.rememberTapOrigin
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.CompactTypography
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import androidx.compose.ui.graphics.compositeOver
import io.github.dzhz.ui.background.hasUserWallpaper
import io.github.dzhz.ui.background.pageMutedColor
import io.github.dzhz.ui.theme.readableOn

/** 一列的列头。[note] 是日期，[special] 把它标红（放假）。 */
@Immutable
class WeekDay(val title: String, val note: String = "", val special: Boolean = false)

/** 占一整天或连着几天的事，画成列头下面的横条。[from]、[to] 都含在内。 */
@Immutable
class WeekSpan(val title: String, val from: Int, val to: Int, val color: Color)

/** 长按一格：[preview] 是浮起来的那张大一点的，[items] 是菜单；`open` 等于点这一格。 */
class WeekItemMenu(val preview: @Composable () -> Unit, val items: GlassMenuScope.(open: () -> Unit) -> Unit)

/**
 * 一周的时间格：左边是节次和起止，一列一天，每件事按真实钟点落位。
 *
 * 午休这种大空档平时不占地方，真有事落进去才放开；同一时间撞上几件，合成一格左右翻。
 * 点一格能长出详情：外面放 `LocalMorphSourceTracker`，打开时取它的 `tapping`。
 *
 * @param rows 有哪些节次、几点到几点
 * @param shift 有几天按另一套时间走
 * @param today 今天是第几列，-1 是这一周没有今天
 * @param now 现在几点（距 0 点的分钟），画一条线；-1 不画
 * @param spans 全天的事
 * @param topPadding 上面让给顶栏多少，跟着内容一起滚
 * @param header 排在列头上面、跟着一起滚的内容
 * @param menu 长按一格出什么，null 是这一格不响应长按
 */
@Composable
fun WeekGrid(
    days: List<WeekDay>,
    rows: List<WeekRow>,
    items: List<WeekItem>,
    onClick: (WeekItem) -> Unit,
    modifier: Modifier = Modifier,
    shift: WeekShift? = null,
    today: Int = -1,
    now: Int = -1,
    spans: List<WeekSpan> = emptyList(),
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    scrollState: ScrollState = rememberScrollState(),
    menu: (WeekItem) -> WeekItemMenu? = { null },
    header: (@Composable () -> Unit)? = null,
) {
    // 上面不让位时网格到不了顶栏下面，不用报
    ReportScrollOffset({ if (topPadding > 0.dp) scrollState.value.toFloat() else -1f })
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val layout = remember(days.size, rows, items, shift, words) { layoutWeek(days.size, rows, items, shift, words.early, words.late) }
    val bands = layout.bands
    val density = LocalDensity.current
    val line = with(density) { CompactTypography.lineHeight.toDp() }
    val rowHeight = maxOf(ROW, with(density) { 18.sp.toDp() } + line * 2 + 4.dp)
    val narrow = maxOf(NARROW, line + 4.dp)
    val axis = (if (shift != null) AXIS_WIDE else AXIS) * density.fontScale.coerceIn(1f, 1.4f)
    val base = (rows[0].to - rows[0].from).coerceAtLeast(1)

    // 时段带里有东西的几段按时长画，空着的收成一条窄的
    val pieces = remember(layout, rowHeight, narrow) {
        bands.mapIndexed { i, band ->
            if (band.row != null || !layout.taken(i)) null else {
                val cut = layout.pieces(i)
                val taken = cut.filter { it.taken }.sumOf { (it.to - it.from).toDouble() }.toFloat()
                val whole = minOf(rowHeight * ((band.main.second - band.main.first) / base.toFloat()), rowHeight * BAND_ROWS / taken)
                cut.map { it to if (it.taken) whole * (it.to - it.from) else narrow * ((it.to - it.from) / (1f - taken)) }
            }
        }
    }
    val goals = bands.mapIndexed { i, band -> if (band.row != null) rowHeight else pieces[i]?.fold(0.dp) { sum, (_, h) -> sum + h } ?: if (band.label.isBlank()) 0.dp else narrow }
    val heights = bands.mapIndexed { i, band -> key(band.row ?: "before ${bands.getOrNull(i + 1)?.row}", band.label) { animateDpAsState(goals[i], tween(380)).value } }
    val tops = heights.runningFold(0.dp) { top, h -> top + h }

    // 展开收起停稳以后的样子：放得下几行字按它算，动画途中字不跳
    val goalTops = goals.runningFold(0.dp) { top, h -> top + h }

    fun yOf(position: Float, settled: Boolean = false): Dp {
        val (tall, starts) = if (settled) goals to goalTops else heights to tops
        val i = floor(position).toInt()
        if (i < 0) return 0.dp
        if (i >= bands.size) return starts.last()
        val inside = position - i
        val cut = pieces[i] ?: return starts[i] + tall[i] * inside
        var y = 0.dp
        for ((piece, h) in cut) {
            if (inside >= piece.to) { y += h; continue }
            y += h * ((inside - piece.from) / (piece.to - piece.from))
            break
        }
        return starts[i] + y * (if (goals[i] > 0.dp) tall[i] / goals[i] else 0f)
    }

    /** 够几行高：跨了几节就算几行；落在空档里的只跨一段，按实际高度算。 */
    fun rowsOf(placed: PlacedItem) = maxOf(
        ceil(placed.end - placed.start).toInt(),
        ((yOf(placed.end, settled = true) - yOf(placed.start, settled = true)) / rowHeight + 0.6f).toInt(), 1,
    )

    val viewport = rememberMorphViewport()
    val decor = remember { WeekDecor() }
    Column(modifier.fillMaxWidth().morphViewport(viewport, top = topPadding, bottom = bottomPadding).overScrollVertical().verticalScroll(scrollState)) {
        if (topPadding > 0.dp) Spacer(Modifier.height(topPadding))
        header?.invoke()
        DayHeads(days, today, axis)
        if (spans.isNotEmpty()) SpanStrip(spans, days.size, axis)
        BoxWithConstraints(Modifier.fillMaxWidth().height(tops.last()).onPlaced { decor.grid = it }) {
            val column = (maxWidth - axis) / days.size
            val corner = weekCellCorner(column - GAP * 2)
            Axis(bands, heights, pieces.map { it != null }, shift, axis)

            fun Modifier.at(day: Int, top: Dp, bottom: Dp) = offset(axis + column * day, top).size(column, bottom - top).padding(GAP)
            val ghosts = layout.items.filter { it.item.ghost }
            ghosts.forEach { p -> key(p.key) { GhostCell(p.item, corner, Modifier.at(p.item.day, yOf(p.start), yOf(p.end))) { onClick(p.item) } } }

            CompositionLocalProvider(LocalMorphViewport provides viewport) {
                remember(layout) { layout.clusters() }.forEach { cluster ->
                    key(cluster.items.joinToString("/") { it.key }) {
                        val top = yOf(cluster.start)
                        Box(Modifier.at(cluster.items[0].item.day, top, yOf(cluster.end))) {
                            if (cluster.items.size == 1) PlacedCell(cluster.items[0], top, { yOf(it) }, ::rowsOf, corner, menu, decor.overCell, onClick)
                            else ClusterCell(cluster.items, top, { yOf(it) }, ::rowsOf, corner, menu, decor.overCell, onClick)
                        }
                    }
                }
            }

            // 压在格子上面的都画成一张：格子长成详情时，要带着压在自己身上的那一截
            // 别人的事单独在那儿时一块淡底就够了，和自己的撞上才描出边
            val frames = ghosts.filter { g -> layout.items.any { !it.item.ghost && it.item.day == g.item.day && it.start < g.end && it.end > g.start } }.map { p -> Triple(axis + column * p.item.day, yOf(p.start), yOf(p.end)) }
            val clock = if (now >= 0 && today in days.indices) yOf(layout.position(now, shift != null && today in shift.days)) else null
            val quiet = scheme.muted
            val alarm = scheme.danger
            val paint: DrawScope.() -> Unit = {
                for ((x, y, bottom) in frames) {
                    val size = Size(column.toPx() - GAP.toPx() * 2, (bottom - y).toPx() - GAP.toPx() * 2)
                    if (size.width > 0f && size.height > 0f) drawRoundRect(
                        quiet, Offset(x.toPx() + GAP.toPx(), y.toPx() + GAP.toPx()), size, CornerRadius(corner.toPx()),
                        Stroke(2.5.dp.toPx()), alpha = 0.2f,
                    )
                }
                if (clock != null) {
                    val y = clock.toPx()
                    val left = axis.toPx() + column.toPx() * today
                    // 整周只有一条很淡的光带，今天那列才看得清：一道圆头的粗线，前面一颗亮点
                    val band = 9.dp.toPx()
                    drawRect(Brush.verticalGradient(listOf(alarm.copy(alpha = 0f), alarm.copy(alpha = 0.13f), alarm.copy(alpha = 0f)), y - band, y + band), Offset(axis.toPx(), y - band), Size(column.toPx() * days.size, band * 2f))
                    val inset = 5.dp.toPx()
                    drawLine(alarm, Offset(left + inset, y), Offset(left + column.toPx() - inset, y), 3.dp.toPx(), StrokeCap.Round)
                    drawCircle(alarm, 5.5.dp.toPx(), Offset(left + inset, y))
                    drawCircle(Color.White, 2.dp.toPx(), Offset(left + inset, y))
                }
            }
            decor.paint = paint
            if (frames.isNotEmpty() || clock != null) Spacer(Modifier.matchParentSize().drawBehind(paint))
        }
        if (bottomPadding > 0.dp) Spacer(Modifier.height(bottomPadding))
    }
}

private val ROW = 62.dp
private val AXIS = 56.dp
private val AXIS_WIDE = 68.dp
private val NARROW = 22.dp
private val GAP = 3.dp
private const val BAND_ROWS = 3
private const val SPAN_LANES = 2

private class WeekDecor {
    var grid: LayoutCoordinates? = null
    var paint: DrawScope.() -> Unit = {}

    val overCell: DrawScope.(LayoutCoordinates) -> Unit = { cell ->
        val host = grid?.takeIf { it.isAttached }
        if (host != null && cell.isAttached) {
            val at = host.localPositionOf(cell, Offset.Zero)
            translate(-at.x, -at.y) { paint() }
        }
    }
}

@Composable
private fun Small(text: String, color: Color, modifier: Modifier = Modifier, weight: FontWeight? = null, lines: Int = 1, align: TextAlign = TextAlign.Center) =
    Text(text, modifier, color = color, fontSize = CompactTypography.fontSize, lineHeight = CompactTypography.lineHeight, fontWeight = weight, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis)

@Composable
private fun DayHeads(days: List<WeekDay>, today: Int, axis: Dp) = Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    Spacer(Modifier.width(axis))
    days.forEachIndexed { i, day ->
        val on = i == today
        Column(
            Modifier.weight(1f).padding(horizontal = 2.dp).drawBehind {
                if (!on) return@drawBehind
                val box = Rect(Offset.Zero, size)
                // 这块比格子宽一点，按格子的宽度算，圆角才和下面一样
                val r = weekCellCorner(size.width.toDp() + 4.dp - GAP * 2).toPx()
                drawSolid(Path().apply { addContinuousRoundRect(box, r, r) }, box, scheme.accent, true, dark)
            }.padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(day.title, color = if (on) scheme.onAccent else scheme.ink, fontSize = TextSizes.Note, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            if (day.note.isNotBlank()) Small(day.note, if (on) scheme.onAccent.copy(alpha = 0.86f) else if (day.special && !hasUserWallpaper) scheme.danger else pageMutedColor)
        }
    }
}

@Composable
private fun Axis(bands: List<WeekBand>, heights: List<Dp>, open: List<Boolean>, shift: WeekShift?, axis: Dp) = Column {
    val scheme = DzhzTheme.colors
    val quiet = pageMutedColor
    val onWallpaper = hasUserWallpaper
    bands.forEachIndexed { i, band ->
        val from = clockText(band.main.first)
        val to = clockText(band.main.second)
        val other = if (shift != null && band.shifted != band.main) shift.mark + clockText(band.shifted.first) + "-" + clockText(band.shifted.second) else null
        // 空着的带：有名字的留一条窄的，没名字的不占地方。
        // 两种行要写成 if / else，不能在前一种里提前 return：Compose 1.13 换一周时会数错子节点而崩溃（b/569219194）
        if (band.row == null && !open[i]) Box(Modifier.fillMaxWidth().height(heights[i]), Alignment.Center) { if (band.label.isNotBlank()) Small(band.label, quiet) }
        else Column(Modifier.width(axis).height(heights[i]), Arrangement.Center, Alignment.CenterHorizontally) {
            if (band.row != null) Text(band.label, color = scheme.ink, fontSize = TextSizes.Body, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            else if (band.label.isNotBlank()) Small(band.label, quiet, weight = FontWeight.SemiBold)
            if (band.row != null && other == null) { Small(from, quiet); Small(to, quiet) } else Small("$from-$to", quiet)
            if (other != null) Small(other, if (onWallpaper) quiet else quiet.copy(alpha = 0.75f))
        }
    }
}

internal fun clockText(minute: Int): String = "${(minute / 60).toString().padStart(2, '0')}:${(minute % 60).toString().padStart(2, '0')}"

@Composable
private fun GhostCell(item: WeekItem, corner: Dp, modifier: Modifier, onClick: () -> Unit) {
    val ink = pageMutedColor
    val origin = rememberTapOrigin(corner)
    Column(
        modifier.then(origin.modifier).clip(ContinuousRoundedShape(corner)).background(overWallpaper(DzhzTheme.colors.muted.copy(alpha = 0.10f)))
            .clickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), role = Role.Button, onClick = origin.wrap(onClick)).padding(horizontal = 7.dp, vertical = 8.dp),
    ) {
        Small(item.title, ink, lines = 4, align = TextAlign.Start)
        if (item.note.isNotBlank()) Small(item.note, ink, lines = 2, align = TextAlign.Start)
    }
}

/** 一格在它那一组里的位置。组的四周已经收过 [GAP]，这里只算上下。 */
@Composable
private fun PlacedCell(placed: PlacedItem, top: Dp, yOf: (Float) -> Dp, rowsOf: (PlacedItem) -> Int, corner: Dp, menu: (WeekItem) -> WeekItemMenu?, decoration: DrawScope.(LayoutCoordinates) -> Unit, onClick: (WeekItem) -> Unit) {
    val from = yOf(placed.start)
    Box(Modifier.offset(y = from - top).fillMaxWidth().height(yOf(placed.end) - from - GAP * 2)) {
        WeekCell(placed.item, rowsOf(placed), { onClick(placed.item) }, menu(placed.item), corner, decoration)
    }
}

/** 撞在一起的几件事：左右翻。划到头还在划，剩下的不往外漏，不会带着整张周表翻页。 */
@Composable
private fun ClusterCell(items: List<PlacedItem>, top: Dp, yOf: (Float) -> Dp, rowsOf: (PlacedItem) -> Int, corner: Dp, menu: (WeekItem) -> WeekItemMenu?, decoration: DrawScope.(LayoutCoordinates) -> Unit, onClick: (WeekItem) -> Unit) {
    val pager = rememberPagerState { items.size }
    val current = items[pager.currentPage.coerceIn(items.indices)]
    val bottom = animateDpAsState(yOf(current.end) - top - GAP * 2)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val under by rememberUpdatedState(decoration)
    val over: DrawScope.(LayoutCoordinates) -> Unit = remember(pager, items.size) {
        { cell ->
            val host = place[0]?.takeIf { it.isAttached }
            if (host != null && cell.isAttached) {
                val at = host.localPositionOf(cell, Offset.Zero)
                translate(-at.x, -at.y) { drawPageDots(items.size, pager.currentPage + pager.currentPageOffsetFraction, host.size.width.toFloat(), bottom.value.toPx()) }
            }
            under(this, cell)
        }
    }
    Box(Modifier.fillMaxSize().ownsHorizontalDrag().onPlaced { place[0] = it }.nestedScroll(KeepSideways)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { items.getOrNull(it)?.key ?: it }) { page ->
            Box(Modifier.fillMaxSize()) { PlacedCell(items[page], top, yOf, rowsOf, corner, menu, over, onClick) }
        }
        Spacer(Modifier.matchParentSize().drawBehind { drawPageDots(items.size, pager.currentPage + pager.currentPageOffsetFraction, size.width, bottom.value.toPx()) })
    }
}

private object KeepSideways : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = Offset(available.x, 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = Velocity(available.x, 0f)
}

private fun DrawScope.drawPageDots(count: Int, at: Float, width: Float, bottom: Float) {
    val dot = 4.dp.toPx()
    val step = 6.dp.toPx()
    val wide = step * count + 4.dp.toPx()
    val tall = dot + 4.dp.toPx()
    val left = (width - wide) / 2f
    val top = bottom - 3.dp.toPx() - tall
    drawRoundRect(Color.Black, Offset(left, top), Size(wide, tall), CornerRadius(tall / 2f), alpha = 0.32f)
    for (i in 0 until count) {
        val near = (1f - abs(at - i)).coerceIn(0f, 1f)
        drawCircle(Color.White, dot / 2f, Offset(left + 2.dp.toPx() + step * (i + 0.5f), top + tall / 2f), alpha = 0.42f + 0.58f * near)
    }
}

/** 列头下面的全天一栏；放不下的折成「+n」。 */
@Composable
private fun SpanStrip(spans: List<WeekSpan>, days: Int, axis: Dp) {
    val lanes = remember(spans) { laneSpans(spans) }
    val hidden = (0 until days).associateWith { day -> lanes.count { (span, lane) -> lane >= SPAN_LANES && day in span.from..span.to } }.filterValues { it > 0 }
    val count = minOf(lanes.maxOf { it.second } + 1, SPAN_LANES) + if (hidden.isEmpty()) 0 else 1
    val quiet = pageMutedColor
    val onWallpaper = hasUserWallpaper
    val tall = maxOf(18.dp, with(LocalDensity.current) { CompactTypography.lineHeight.toDp() } + 4.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 4.dp).height(tall * count + 2.dp * (count - 1))) {
        val column = (maxWidth - axis) / days
        Box(Modifier.size(axis, tall), Alignment.Center) { Small(LocalUiWords.current.allDay, quiet) }
        for ((span, lane) in lanes) if (lane < SPAN_LANES) {
            val fill = overWallpaper(span.color.copy(alpha = 0.18f))
            Box(
                Modifier.offset(axis + column * span.from, (tall + 2.dp) * lane).size(column * (span.to - span.from + 1), tall).padding(horizontal = 1.5.dp)
                    .clip(ContinuousCapsule).background(fill).padding(horizontal = 8.dp),
                Alignment.CenterStart,
            ) { Small(span.title, if (onWallpaper) readableOn(fill, DzhzTheme.colors.ink) else span.color, weight = FontWeight.Medium, align = TextAlign.Start) }
        }
        for ((day, n) in hidden) Box(Modifier.offset(axis + column * day, (tall + 2.dp) * SPAN_LANES).size(column, tall), Alignment.Center) { Small("+$n", quiet) }
    }
}

/** 一层淡色。垫着壁纸时先衬一层卡片底，不然图的花纹透上来，字就看不清了。 */
@Composable
private fun overWallpaper(tint: Color): Color = if (hasUserWallpaper) tint.compositeOver(DzhzTheme.colors.card) else tint

/** 给横条排行：不重叠的共用一行，早开始的、长的在上。 */
internal fun laneSpans(spans: List<WeekSpan>): List<Pair<WeekSpan, Int>> {
    val ends = mutableListOf<Int>()
    return spans.sortedWith(compareBy({ it.from }, { -it.to })).map { span ->
        val lane = ends.indexOfFirst { it < span.from }.takeIf { it >= 0 } ?: ends.size.also { ends += -1 }
        ends[lane] = span.to
        span to lane
    }
}

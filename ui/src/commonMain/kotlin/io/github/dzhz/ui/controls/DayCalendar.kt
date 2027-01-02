package io.github.dzhz.ui.controls

import kotlin.math.PI
import kotlin.math.atan2
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Path
import io.github.dzhz.ui.surface.PressGround
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.glass.live.SpotlightPreset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.geometry.Size
import io.github.dzhz.ui.surface.pressCells
import androidx.compose.ui.geometry.Rect
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.lists.shrinkToFit
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.AppFontFamily
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/**
 * 月历：最上面用大字写着选中的那天，下面是一个月。左右滑、点箭头换月；点年月就退远一步，看到一整年的十二个月，挑一个再走近。
 * 换一天时，那颗圆从原来的日子流过去，经过的数字跟着变色。
 *
 * 翻月、换年只是看，点了哪天才算选。[title] 写在大字上面，说明这是在选什么。
 */
@Composable
fun DayCalendar(
    value: LocalDate,
    onValueChange: (LocalDate) -> Unit,
    minDate: LocalDate,
    maxDate: LocalDate,
    today: LocalDate,
    modifier: Modifier = Modifier,
    title: String = "",
) {
    val first = minDate.yearMonth
    val last = maxDate.yearMonth
    val pager = rememberPagerState(initialPage = first.monthsUntil(value.yearMonth)) { first.monthsUntil(last) + 1 }
    val scope = rememberCoroutineScope()
    val mark = remember { DayMark(value) }
    LaunchedEffect(value) {
        launch { mark.moveTo(value) }
        val page = first.monthsUntil(value.yearMonth)
        if (pager.targetPage != page) pager.animateScrollToPage(page, animationSpec = PageSpring)
    }

    // 退远看月份
    var far by remember { mutableStateOf(false) }
    var farYear by remember { mutableIntStateOf(value.year) }
    val zoom = animateFloatAsState(if (far) 1f else 0f, spring(1f, 240f, 0.001f))
    val nearShown by remember { derivedStateOf { zoom.value < 1f } }
    val farShown by remember { derivedStateOf { zoom.value > 0f } }

    val dates = LocalUiWords.current.dates
    val shown by remember(first) { derivedStateOf { first.plus(pager.targetPage, DateTimeUnit.MONTH) } }
    fun turn(by: Int) {
        if (far) farYear += by
        else scope.launch { pager.animateScrollToPage((pager.targetPage + by).coerceIn(0, pager.pageCount - 1), animationSpec = PageSpring) }
    }

    Column(modifier.fillMaxWidth()) {
        val away = today in minDate..maxDate && !far && (value != today || shown != today.yearMonth)
        ChosenDay(value, today, title, away) { onValueChange(today); scope.launch { pager.animateScrollToPage(first.monthsUntil(today.yearMonth), animationSpec = PageSpring) } }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            val turner = rememberTouch(light = SpotlightPreset.OpaqueSmall1, follow = false)
            Box(Modifier.weight(1f)) {
                Box(
                    Modifier.offset(x = (-8).dp).touchable(turner).clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { farYear = shown.year; far = !far }
                        .semantics(mergeDescendants = false) { contentDescription = dates.pickMonth }.heightIn(min = 36.dp),
                    Alignment.Center,
                ) {
                    PressGround(turner, ContinuousCapsule)
                    Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                        RollText(if (far) dates.year(farYear) else dates.yearMonth(shown), Modifier.weight(1f, fill = false).shrinkToFit(), fontWeight = FontWeight.SemiBold, fontSize = TextSizes.Body)
                        Chevron(DzhzTheme.colors.muted, 13.dp) { 90f + 180f * zoom.value }
                    }
                }
            }
            RoundTap(if (far) dates.previousYear else dates.previousMonth, { turn(-1) }, Modifier.size(36.dp), if (far) farYear > minDate.year else shown > first) { Chevron(it, 15.dp) { 180f } }
            RoundTap(if (far) dates.nextYear else dates.nextMonth, { turn(1) }, Modifier.size(36.dp), if (far) farYear < maxDate.year else shown < last) { Chevron(it, 15.dp) { 0f } }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(WeekRow + DaysHeight)) {
            val column = maxWidth / 7
            val monthPill = DpSize(minOf(MonthPill.width, maxWidth / 3 - 8.dp), MonthPill.height)
            if (nearShown) Column(
                Modifier.fillMaxSize().graphicsLayer {
                    // 往这个月在十二宫格里的位置缩过去
                    val month = if (far) shown.month.number - 1 else pager.currentPage.let { first.plus(it, DateTimeUnit.MONTH).month.number - 1 }
                    transformOrigin = TransformOrigin((month % 3 + 0.5f) / 3f, (month / 3 + 0.5f) / 4f)
                    zoomed(1f - 0.55f * zoom.value, zoom.value)
                },
            ) {
                Row(Modifier.fillMaxWidth().height(WeekRow), verticalAlignment = Alignment.CenterVertically) {
                    val small = TextSizes.Note.within(column * 0.34f)
                    dates.weekdays.forEach { Text(it, Modifier.weight(1f), DzhzTheme.colors.muted, fontSize = small, lineHeight = small * 1.3f, textAlign = TextAlign.Center, maxLines = 1) }
                }
                HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !far, pageSpacing = 16.dp) { page ->
                    MonthDays(first.plus(page, DateTimeUnit.MONTH), value, mark, today, minDate, maxDate, !far, column, onValueChange)
                }
            }
            if (farShown) Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val month = shown.month.number - 1
                    transformOrigin = TransformOrigin((month % 3 + 0.5f) / 3f, (month / 3 + 0.5f) / 4f)
                    zoomed(1f + 0.9f * (1f - zoom.value), 1f - zoom.value)
                },
            ) {
                SoftSwap(farYear, Modifier.fillMaxSize(), blur = 6.dp) { year ->
                    YearMonths(year, value, today, first, last, far, monthPill) { month ->
                        far = false
                        scope.launch { pager.scrollToPage(first.monthsUntil(month)) }
                    }
                }
            }
        }
    }
}

/** 糊着退场、对着焦进场，两层在最糊的时候交接。 */
private fun GraphicsLayerScope.zoomed(scale: Float, gone: Float) {
    val away = gone.coerceIn(0f, 1f)
    scaleX = scale
    scaleY = scale
    alpha = (1f - away * 1.7f).coerceIn(0f, 1f)
    val blur = 14.dp.toPx() * away
    renderEffect = if (blur > 0.5f && alpha > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
}

/** 选中的那天：大字写月日，下面一行是周几、离今天多远，[away] 时行尾多一颗「今天」。字比地方宽时整行缩小。 */
@Composable
private fun ChosenDay(value: LocalDate, today: LocalDate, title: String, away: Boolean, backToToday: () -> Unit) = Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
    val muted = DzhzTheme.colors.muted
    val dates = LocalUiWords.current.dates
    if (title.isNotEmpty()) Text(title, color = muted, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium)
    RollText(dates.day(value), Modifier.shrinkToFit(), style = DzhzTheme.type.body.copy(lineHeight = 44.sp), fontSize = TextSizes.Display, fontWeight = FontWeight.Bold)
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { RollText(dates.detail(value, today.daysUntil(value), value.year == today.year), Modifier.shrinkToFit(), color = muted, fontSize = TextSizes.Small) }
        SoftSwap(away, align = Alignment.CenterEnd, blur = 5.dp) { on ->
            if (on) RoundTap(dates.today, backToToday, Modifier.heightIn(min = 36.dp), tips = false) {
                Text(dates.today, Modifier.padding(horizontal = 14.dp), fontSize = TextSizes.Small, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MonthDays(
    month: YearMonth, value: LocalDate, mark: DayMark, today: LocalDate, minDate: LocalDate, maxDate: LocalDate, enabled: Boolean, column: Dp, pick: (LocalDate) -> Unit,
) {
    val colors = DzhzTheme.colors
    val lead = month.firstDay.dayOfWeek.isoDayNumber - 1
    val weeks = (lead + month.numberOfDays + 6) / 7
    val row = minOf(DaysHeight / weeks, RowMax)
    // 窄屏上一列比一行还窄：两边都得收住，不然首尾两列的圆会被翻页的边裁掉
    val dot = minOf(row - 2.dp, column - 2.dp, DotSize)
    val digits = DayText.copy(fontSize = DayText.fontSize.within(dot * 0.58f))
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall1, follow = false, press = false, letGoOnScroll = true)
    Column(
        Modifier.fillMaxSize().touchable(touch).pressCells(touch, dot / 2) { at, size ->
            val col = (at.x / size.width * 7f).toInt()
            val week = (at.y / row.toPx()).toInt()
            val day = week * 7 + col - lead + 1
            if (col !in 0..6 || day !in 1..month.numberOfDays) return@pressCells null
            val date = LocalDate(month.year, month.month, day)
            if (date == value || date !in minDate..maxDate) null
            else Rect(Offset(col.toFloat(), week.toFloat()).inPixels(size.width, row.toPx()), dot.toPx() / 2f)
        }.drawBehind {
            if (mark.date.yearMonth != month) return@drawBehind
            // 圆头走得快、圆尾跟得慢，中间拉长，拉得越长越细
            val head = mark.head.value.inPixels(size.width, row.toPx())
            val tail = mark.tail.value.inPixels(size.width, row.toPx())
            val long = (head - tail).getDistance()
            val wide = dot.toPx() * mark.size.value * (1f - 0.35f * (long / (size.width * 0.5f)).coerceAtMost(1f))
            // 沿着走的方向摆一颗胶囊：和数字格、日期条选中的是同一种底
            val way = head - tail
            rotate(atan2(way.y, way.x) * 180f / PI.toFloat(), (head + tail) / 2f) {
                val box = Rect((head + tail) / 2f, wide / 2f).let { it.copy(left = it.left - long / 2f, right = it.right + long / 2f) }
                drawSolid(Path().apply { addContinuousRoundRect(box, wide / 2f, wide / 2f) }, box, colors.accent, solid = true, dark = touch.dark, touch = touch)
            }
        },
    ) {
        repeat(weeks) { week ->
            Row(Modifier.fillMaxWidth().height(row)) {
                repeat(7) { col ->
                    val day = week * 7 + col - lead + 1
                    // 写成 if / else，不提前 return：见 WeekGrid 的节次栏（b/569219194）
                    if (day !in 1..month.numberOfDays) Spacer(Modifier.weight(1f))
                    else {
                        val date = LocalDate(month.year, month.month, day)
                        DayCell(
                            date, Offset(col.toFloat(), week.toFloat()), mark.takeIf { it.date.yearMonth == month }, date == value, date == today,
                            enabled && date in minDate..maxDate, date in minDate..maxDate, dot, digits, Modifier.weight(1f).fillMaxHeight(),
                        ) { pick(date) }
                    }
                }
            }
        }
    }
}

private fun Offset.inPixels(width: Float, row: Float) = Offset((x + 0.5f) * width / 7f, (y + 0.5f) * row)

@Composable
private fun DayCell(
    date: LocalDate, cell: Offset, mark: DayMark?, selected: Boolean, today: Boolean, enabled: Boolean, inRange: Boolean, dot: Dp, digits: TextStyle, modifier: Modifier, pick: () -> Unit,
) {
    val colors = DzhzTheme.colors
    val source = remember { MutableInteractionSource() }
    val plain = when {
        !inRange -> colors.ink.copy(alpha = 0.24f)
        today -> colors.accent
        else -> colors.ink
    }
    val dates = LocalUiWords.current.dates
    fun ink() = if (mark == null) plain else lerp(plain, colors.onAccent, mark.over(cell))
    Box(
        modifier.selectable(selected, source, null, enabled, Role.RadioButton, pick)
            .semantics { contentDescription = dates.spoken(date, today) }
            .drawBehind {
                if (today) drawCircle(ink(), 2.dp.toPx(), Offset(center.x, center.y + maxOf(dot.toPx() / 2f - 6.dp.toPx(), digits.fontSize.toPx() * 0.62f)))
            },
        Alignment.Center,
    ) { BasicText(date.day.toString(), style = digits, color = { ink() }, maxLines = 1) }
}

/** 选中的那颗圆，位置按“第几列、第几行”记；头尾各一根弹簧，换日子时拉长了流过去。 */
@Stable
private class DayMark(at: LocalDate) {
    var date by mutableStateOf(at)
        private set
    val head = Animatable(at.cell(), Offset.VectorConverter)
    val tail = Animatable(at.cell(), Offset.VectorConverter)
    val size = Animatable(1f)

    suspend fun moveTo(next: LocalDate) {
        if (next == date) return
        val to = next.cell()
        if (next.yearMonth == date.yearMonth) {
            date = next
            coroutineScope {
                launch { head.animateTo(to, spring(0.9f, 620f)) }
                launch { tail.animateTo(to, spring(1f, 230f)) }
                launch { size.animateTo(1f, spring(1f, 400f)) }
            }
        } else {
            // 换了一个月，在新的那天上长出来
            head.snapTo(to)
            tail.snapTo(to)
            size.snapTo(0.4f)
            date = next
            size.animateTo(1f, spring(0.72f, 360f, 0.001f))
        }
    }

    /** 这一格被圆盖住几成，绘制阶段读。 */
    fun over(cell: Offset): Float {
        val a = tail.value
        val b = head.value
        val way = b - a
        val long = way.getDistanceSquared()
        val t = if (long < 1e-4f) 1f else (((cell - a).x * way.x + (cell - a).y * way.y) / long).coerceIn(0f, 1f)
        val near = (cell - (a + way * t)).getDistance()
        return (1f - (near - 0.2f) / 0.4f).coerceIn(0f, 1f)
    }
}

private fun LocalDate.cell(): Offset {
    val index = yearMonth.firstDay.dayOfWeek.isoDayNumber - 1 + day - 1
    return Offset((index % 7).toFloat(), (index / 7).toFloat())
}

@Composable
private fun YearMonths(year: Int, value: LocalDate, today: LocalDate, first: YearMonth, last: YearMonth, enabled: Boolean, pill: DpSize, pick: (YearMonth) -> Unit) {
    val dates = LocalUiWords.current.dates
    val colors = DzhzTheme.colors
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall1, follow = false, press = false, letGoOnScroll = true)
    Column(
        Modifier.fillMaxSize().touchable(touch).pressCells(touch, pill.height / 2) { at, size ->
            val col = (at.x / size.width * 3f).toInt()
            val row = (at.y / size.height * 4f).toInt()
            if (col !in 0..2 || row !in 0..3) return@pressCells null
            val month = YearMonth(year, row * 3 + col + 1)
            if (month == value.yearMonth || month !in first..last) null
            else Rect(Offset((col + 0.5f) * size.width / 3f, (row + 0.5f) * size.height / 4f), Size.Zero).inflate(pill.width.toPx() / 2f).let { it.copy(top = it.center.y - pill.height.toPx() / 2f, bottom = it.center.y + pill.height.toPx() / 2f) }
        },
    ) {
        repeat(4) { row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                repeat(3) { col ->
                    val month = YearMonth(year, row * 3 + col + 1)
                    val on = month == value.yearMonth
                    val usable = month in first..last
                    val source = remember { MutableInteractionSource() }
                    Box(
                        Modifier.weight(1f).fillMaxHeight().selectable(on, source, null, enabled && usable, Role.RadioButton) { pick(month) }
                            .semantics { contentDescription = dates.yearMonth(month) },
                        Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(pill).drawBehind {
                                val box = Rect(Offset.Zero, size)
                                if (on) drawSolid(Path().apply { addContinuousRoundRect(box, size.height / 2f, size.height / 2f) }, box, colors.accent, solid = true, dark = touch.dark, touch = touch)
                            },
                            Alignment.Center,
                        ) {
                            Text(
                                dates.month(month.month), Modifier.padding(horizontal = 6.dp).shrinkToFit(), maxLines = 1, softWrap = false, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium,
                                color = if (on) colors.onAccent else if (!usable) colors.ink.copy(alpha = 0.24f) else if (month == today.yearMonth) colors.accent else colors.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 放大系统字号时，写在格子里的字最多到 [room] 这么大，格子不跟着变，字也不出格。 */
@Composable
private fun TextUnit.within(room: Dp): TextUnit = with(LocalDensity.current) { minOf(this@within.toPx(), room.toPx()).toSp() }

/**
 * 月历上的小圆钮、小胶囊：和大按钮同一种上沿细光。
 *
 * @param primary 主色的底，一处只有一颗
 * @param tips 悬停、长按时写出 [label]；自己写着字的不用
 */
@Composable
internal fun RoundTap(
    label: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean = true, primary: Boolean = false, tips: Boolean = true, content: @Composable (Color) -> Unit,
) {
    val colors = DzhzTheme.colors
    val tip = rememberIconTip()
    if (tips) IconTipLabel(label, tip)
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall1, follow = false)
    Box(
        modifier.showsTip(tip, enabled && tips).touchable(touch) { alpha = if (enabled) 1f else 0.4f }
            .solidSurface(touch, ContinuousCapsule, if (primary) colors.accent else LayerColors.card, solid = primary)
            .clickable(remember { MutableInteractionSource() }, null, enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        Alignment.Center,
    ) {
        content(if (primary) colors.onAccent else colors.ink)
        if (tips) IconTipPopup(tip)
    }
}

/** 朝右的尖角，[turn] 是转了多少度（绘制阶段读）。 */
@Composable
private fun Chevron(ink: Color, size: Dp, turn: () -> Float) = Canvas(Modifier.size(size).graphicsLayer { rotationZ = turn() }) {
    val w = this.size.width
    val tip = Offset(w * 0.68f, w * 0.5f)
    drawLine(ink, Offset(w * 0.34f, w * 0.12f), tip, 2.dp.toPx(), StrokeCap.Round)
    drawLine(ink, Offset(w * 0.34f, w * 0.88f), tip, 2.dp.toPx(), StrokeCap.Round)
}

private fun YearMonth.monthsUntil(to: YearMonth): Int = (to.year - year) * 12 + to.month.number - month.number

private val PageSpring = spring<Float>(1f, 260f)
private val WeekRow = 32.dp
private val DaysHeight = 270.dp
private val RowMax = 54.dp
private val DotSize = 42.dp
private val DayText = TextStyle(fontSize = TextSizes.Title, fontWeight = FontWeight.Medium, fontFamily = AppFontFamily, textAlign = TextAlign.Center)

private val MonthPill = DpSize(76.dp, 44.dp)

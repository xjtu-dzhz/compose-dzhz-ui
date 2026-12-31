package io.github.dzhz.ui.demo

import io.github.dzhz.ui.overlay.rememberElementAnchor
import io.github.dzhz.ui.overlay.elementAnchorSurface
import io.github.dzhz.ui.overlay.elementAnchor
import io.github.dzhz.ui.overlay.PublishSolid
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.overlay.dockMarkTo
import io.github.dzhz.ui.overlay.dockMarkFrom
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.interaction.MutableInteractionSource
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import io.github.dzhz.ui.surface.WallpaperPanel
import io.github.dzhz.ui.controls.PenColor
import io.github.dzhz.ui.controls.PenBar
import io.github.dzhz.ui.controls.SlideTrack
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.Avatar
import io.github.dzhz.ui.controls.ClosableChip
import io.github.dzhz.ui.controls.CornerClose
import io.github.dzhz.ui.controls.CornerMark
import io.github.dzhz.ui.controls.DayStrip
import io.github.dzhz.ui.controls.EmojiRow
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.controls.HoldKey
import io.github.dzhz.ui.controls.HoldPhase
import io.github.dzhz.ui.controls.IconTile
import io.github.dzhz.ui.controls.LikeButton
import io.github.dzhz.ui.controls.PictureChoices
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.ReactionChip
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.StripDay
import io.github.dzhz.ui.controls.VoicePill
import io.github.dzhz.ui.feedback.Bubble
import io.github.dzhz.ui.feedback.BubbleHost
import io.github.dzhz.ui.feedback.TypingDots
import io.github.dzhz.ui.fields.MessageField
import io.github.dzhz.ui.fields.SendKey
import io.github.dzhz.ui.lists.Legend
import io.github.dzhz.ui.lists.LegendItem
import io.github.dzhz.ui.lists.Podium
import io.github.dzhz.ui.lists.PodiumPlace
import io.github.dzhz.ui.lists.QuoteBlock
import io.github.dzhz.ui.lists.RankRow
import io.github.dzhz.ui.lists.RecordRows
import io.github.dzhz.ui.lists.ReorderRows
import io.github.dzhz.ui.lists.Station
import io.github.dzhz.ui.lists.StationLine
import io.github.dzhz.ui.media.BookCover
import io.github.dzhz.ui.media.CodeDots
import io.github.dzhz.ui.media.CodePicture
import io.github.dzhz.ui.media.CodePlate
import io.github.dzhz.ui.media.HeatGrid
import io.github.dzhz.ui.media.MiniBar
import io.github.dzhz.ui.media.MiniBars
import io.github.dzhz.ui.media.PictureBox
import io.github.dzhz.ui.media.PictureState
import io.github.dzhz.ui.media.PictureStrip
import io.github.dzhz.ui.motion.rememberAmbientSeconds
import io.github.dzhz.ui.overlay.DockDetent
import io.github.dzhz.ui.overlay.DockSheet
import io.github.dzhz.ui.overlay.DockSheetState
import io.github.dzhz.ui.overlay.OverlayLayer
import io.github.dzhz.ui.schedule.WeekDay
import io.github.dzhz.ui.schedule.WeekGrid
import io.github.dzhz.ui.schedule.WeekItem
import io.github.dzhz.ui.schedule.WeekRow
import io.github.dzhz.ui.schedule.WeekSpan
import io.github.dzhz.ui.surface.BubbleTail
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 社区、说话、图和行，还有周表和底栏面板。小网页也编它。 */
internal val LastDemos: List<Demo> = listOf(
    Demo("like-button", "点赞", "Like button", DemoGroup.Controls) { LikeDemo() },
    Demo("reactions", "表情回应", "Reactions", DemoGroup.Controls) { ReactionsDemo() },
    Demo("picture-strip", "配图条", "Picture strip", DemoGroup.Media) { PictureStripDemo() },
    Demo("quote-block", "引用块", "Quote", DemoGroup.Lists) { QuoteDemo() },
    Demo("bubble", "气泡和思考点", "Bubble and dots", DemoGroup.Feedback) { BubbleDemo() },
    Demo("hold-key", "按住说话", "Hold to talk", DemoGroup.Fields) { HoldKeyDemo() },
    Demo("picture-choices", "带图单选", "Picture choices", DemoGroup.Controls) { PictureChoicesDemo() },
    Demo("corner-mark", "角标和小叉", "Corner mark", DemoGroup.Controls) { CornerMarkDemo() },
    Demo("closable-chip", "带叉的胶囊", "Closable chip", DemoGroup.Controls) { ClosableChipDemo() },
    Demo("station-line", "站点线", "Station line", DemoGroup.Lists) { StationLineDemo() },
    Demo("mini-bars", "小柱子", "Mini bars", DemoGroup.Media) { MiniBarsDemo() },
    Demo("heat-grid", "热力格", "Heat grid", DemoGroup.Media) { HeatGridDemo() },
    Demo("day-strip", "一排日期", "Day strip", DemoGroup.Controls) { DayStripDemo() },
    Demo("code-plate", "二维码板", "Code plate", DemoGroup.Media) { CodePlateDemo() },
    Demo("book-cover", "书封面", "Book cover", DemoGroup.Media) { BookCoverDemo() },
    Demo("reorder-rows", "拖动排序", "Reorder rows", DemoGroup.Lists) { ReorderDemo() },
    Demo("rank-row", "排名和领奖台", "Ranking", DemoGroup.Lists) { RankDemo() },
    Demo("record-row", "记录行", "Record row", DemoGroup.Lists) { RecordDemo() },
    Demo("week-grid", "周表", "Week grid", DemoGroup.Lists, full = true) { WeekGridDemo() },
    Demo("slide-track", "拖动滑条", "Slide track", DemoGroup.Controls) { SlideTrackDemo() },
    Demo("pen-bar", "画笔栏", "Pen bar", DemoGroup.Controls) { PenBarDemo() },
    Demo("wallpaper-panel", "透壁纸的横条", "Wallpaper panel", DemoGroup.Glass) { WallpaperPanelDemo() },
    Demo("dock-sheet", "底栏面板", "Dock sheet", DemoGroup.Overlay) { DockSheetDemo() },
)

@Composable
private fun LikeDemo() = DemoColumn {
    var liked by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(true) }
    Row(horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) {
        LikeButton(liked, 12 + if (liked) 1 else 0, { liked = !liked })
        LikeButton(side, if (side) 1 else 0, { side = !side }, vertical = true)
    }
}

@Composable
private fun ReactionsDemo() = DemoColumn {
    val all = listOf("👍", "🎉", "❤️", "😄", "🚀", "👀")
    var mine by remember { mutableStateOf(setOf(1)) }
    val base = listOf(3, 2, 0, 5, 0, 1)
    fun flip(i: Int) { mine = if (i in mine) mine - i else mine + i }
    EmojiRow(all, { it in mine }, ::flip)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEachIndexed { i, emoji -> val n = base[i] + if (i in mine) 1 else 0; if (n > 0) ReactionChip(emoji, n, i in mine) { flip(i) } }
    }
}

@Composable
private fun PictureStripDemo() = DemoColumn {
    var count by remember { mutableIntStateOf(7) }
    PictureStrip(count) { i, m -> PictureBox(PictureState.Ready, m) { Box(Modifier.fillMaxSize().placePicture(DemoPlaces[i])) } }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { for (n in listOf(1, 2, 3, 7)) PillButton(tr("$n 张", "$n"), { count = n }, small = true, tonal = n == count) }
}

@Composable
private fun QuoteDemo() = DemoColumn {
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        Text(tr("我也觉得第二天太赶了。", "I also think day two is too rushed."), Modifier.padding(bottom = 12.dp))
        QuoteBlock {
            Text(tr("上午爬山，下午还要赶船，中间只剩四十分钟。", "A hike in the morning and a ferry in the afternoon, with forty minutes between."), fontSize = TextSizes.Small)
            Box(Modifier.fillMaxWidth().height(84.dp).clip(ContinuousRoundedShape(Corners.Block)).placePicture(DemoPlaces[1]))
            QuoteBlock { Text(tr("引用里还能再引用", "Quotes can nest"), fontSize = TextSizes.Small) }
        }
    }
}

@Composable
private fun BubbleDemo() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    var step by remember { mutableIntStateOf(3) }
    LaunchedEffect(step) { if (step == 2) { delay(1700); step = 3 } }
    BubbleHost(step >= 1, BubbleTail.TopEnd, Modifier.align(Alignment.End)) { Bubble(tail = BubbleTail.TopEnd, color = DzhzTheme.colors.accent) { Text(tr("周末去哪儿玩？", "Where to this weekend?")) } }
    BubbleHost(step == 2, BubbleTail.TopStart) { Bubble(tail = BubbleTail.TopStart) { TypingDots() } }
    BubbleHost(step >= 3, BubbleTail.TopStart) { Bubble(tail = BubbleTail.TopStart) { Text(tr("海边不错，两天都是晴的。", "The seaside. Both days look sunny.")) } }
    BubbleHost(step >= 3, BubbleTail.BottomEnd, Modifier.align(Alignment.End)) { Bubble(tail = BubbleTail.BottomEnd, floating = true, onClick = {}) { Text(tr("浮着的，点我", "Floating. Tap me")) } }
    val scope = rememberCoroutineScope()
    PillButton(tr("再说一遍", "Say it again"), { scope.launch { step = 0; delay(400); step = 1; delay(600); step = 2 } }, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), small = true)
}

@Composable
private fun HoldKeyDemo() = DemoColumn {
    var phase by remember { mutableStateOf(HoldPhase.Idle) }
    var armed by remember { mutableStateOf(false) }
    var said by remember { mutableStateOf("") }
    val done = tr("听到了：周末去海边", "Heard: the seaside this weekend")
    val short = tr("要按住说话", "Hold it to talk")
    val gone = tr("取消了", "Cancelled")
    LaunchedEffect(phase) { if (phase == HoldPhase.Working) { delay(1500); said = done; phase = HoldPhase.Idle } }
    Box(Modifier.fillMaxWidth().height(110.dp), Alignment.Center) {
        val seconds = rememberAmbientSeconds()
        BubbleHost(phase != HoldPhase.Idle, BubbleTail.None) { VoicePill(phase, armed, { val t = seconds.floatValue; (0.5f + 0.5f * sin(t * 7f)) * (0.35f + 0.65f * (0.5f + 0.5f * sin(t * 2.3f + 1f))) }) }
        if (phase == HoldPhase.Idle) Hint(said.ifBlank { tr("按住下面的麦克风，往上滑是取消", "Hold the mic below. Slide up to cancel") })
    }
    HoldKey(phase, { said = ""; armed = false; phase = HoldPhase.Listening }, { if (armed) { said = gone; phase = HoldPhase.Idle } else phase = HoldPhase.Working; armed = false }, onArm = { armed = it }, onTap = { said = short })
}

@Composable
private fun PictureChoicesDemo() = DemoColumn {
    var at by remember { mutableIntStateOf(1) }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
        PictureChoices(DemoPlaces.map { tr(it.zh, it.en) }, at, { at = it }, columns = 3) { i -> Box(Modifier.size(60.dp).clip(ContinuousCapsule).placePicture(DemoPlaces[i])) }
    }
}

@Composable
private fun CornerMarkDemo() = DemoColumn(20.dp) {
    var on by remember { mutableStateOf(true) }
    var edit by remember { mutableStateOf(true) }
    var left by remember { mutableStateOf(listOf(0, 1, 2)) }
    Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
        CornerMark(on, mark = { Icon(Glyphs.Spark, null, Modifier.size(12.dp)) }) { Avatar("林晚", size = 56.dp) }
        CornerMark(on, color = Brights.Green, bottom = true, mark = { Icon(Glyphs.Check, null, Modifier.size(13.dp)) }) { IconTile(SoftIcons.Mail.duo, Brights.Blue, size = 56.dp) }
        PillButton(if (on) tr("去掉角标", "Hide") else tr("挂上角标", "Show"), { on = !on }, small = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in left) Box { IconTile(listOf(SoftIcons.Pin, SoftIcons.Photo, SoftIcons.Receipt)[i].duo, Brights.all[i + 1], size = 56.dp); CornerClose({ left = left - i }, tr("移除", "Remove"), shown = edit) }
        PillButton(if (left.size < 3) tr("恢复", "Restore") else if (edit) tr("编辑完了", "Done") else tr("编辑", "Edit"), { if (left.size < 3) left = listOf(0, 1, 2) else edit = !edit }, small = true)
    }
}

@Composable
private fun ClosableChipDemo() = DemoColumn {
    var shown by remember { mutableStateOf(setOf(0, 1)) }
    if (0 in shown) ClosableChip(tr("回复 林晚", "Replying to Lin Wan"), { shown = shown - 0 })
    if (1 in shown) ClosableChip(tr("海边日落.jpg", "Seaside.jpg"), { shown = shown - 1 }, icon = SoftIcons.Photo.duo, floating = true)
    if (shown.size < 2) PillButton(tr("恢复", "Restore"), { shown = setOf(0, 1) }, small = true)
}

@Composable
private fun StationLineDemo() = DemoColumn {
    var at by remember { mutableFloatStateOf(1.6f) }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        StationLine(
            listOf(Station(tr("码头", "Pier"), "9:40", tr("提前一刻钟到", "Arrive 15 minutes early")), Station(tr("灯塔", "Lighthouse"), "10:05"), Station(tr("老城区", "Old town"), "10:30", tr("停二十分钟", "20 minute stop")), Station(tr("海滩", "Beach"), "11:15")), at = at,
        )
    }
    AppSlider(at, { at = it }, Modifier.fillMaxWidth(), valueRange = 0f..3f)
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        StationLine(listOf(Station(tr("东门", "East gate"), "8:00"), Station(tr("湖边", "Lakeside"), "8:20"), Station(tr("山脚", "Foothill"), "8:45")))
    }
}

@Composable
private fun MiniBarsDemo() = DemoColumn(18.dp) {
    var period by remember { mutableIntStateOf(-1) }
    var week by remember { mutableIntStateOf(2) }
    val free = listOf(22, 18, 9, 6, 14, 20, 11, 8, 25, 28)
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Hint(if (period < 0) tr("每节课空几间，按住横着划", "Free rooms per period. Press and slide") else tr("第 ${period + 1} 节空 ${free[period]} 间", "Period ${period + 1}: ${free[period]} free"))
        MiniBars(free.mapIndexed { i, n -> MiniBar(listOf(n.toFloat() to Brights.Blue), "${i + 1}", "${i + 1}: $n") }, 28f, Modifier.padding(top = 12.dp), isPicked = { it == period }, onPick = { period = if (period == it) -1 else it })
    }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        val runs = listOf(2 to 1, 3 to 0, 1 to 2, 4 to 0, 0 to 0, 2 to 2, 3 to 1, 0 to 1, 2 to 0, 1 to 1, 3 to 1, 0 to 0, 0 to 0, 0 to 0)
        MiniBars(runs.mapIndexed { i, (a, b) -> MiniBar(listOf(a.toFloat() to Brights.Teal, b.toFloat() to Brights.Amber), "${i + 1}", known = i < 11) }, 4f, height = 56.dp, columns = 7, isPicked = { it == week }, onPick = { week = it })
        Legend(listOf(LegendItem(tr("跑步", "Runs"), Brights.Teal, "${runs[week].first}"), LegendItem(tr("骑车", "Rides"), Brights.Amber, "${runs[week].second}")), Modifier.fillMaxWidth().padding(top = 10.dp))
    }
}

@Composable
private fun HeatGridDemo() = DemoColumn {
    var at by remember { mutableStateOf(IntRange.EMPTY) }
    val rows = listOf(tr("东楼", "East"), tr("西楼", "West"), tr("主楼", "Main"), tr("图书馆", "Library"))
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        HeatGrid(rows, List(10) { "${it + 1}" }, { r, c -> ((r * 7 + c * 5) * 13 % 29) / 28f }, text = { r, c -> "${(r * 7 + c * 5) * 13 % 29}" }, picked = at, marked = 3, onPick = { at = if (at == it..it) IntRange.EMPTY else it..it })
    }
}

@Composable
private fun DayStripDemo() = DemoColumn {
    var at by remember { mutableIntStateOf(11) }
    val names = listOf(tr("一", "Mon"), tr("二", "Tue"), tr("三", "Wed"), tr("四", "Thu"), tr("五", "Fri"), tr("六", "Sat"), tr("日", "Sun"))
    val may = tr("6 月", "Jun")
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
        DayStrip(List(21) { i -> val d = 24 + i; StripDay(names[i % 7], "${if (d > 31) d - 31 else d}", if (d == 32) may else "") }, at, { at = it }, today = 13)
    }
}

@Composable
private fun CodePlateDemo() = DemoColumn {
    var seed by remember { mutableIntStateOf(1) }
    CodePlate(seed, onRefresh = { seed++ }) { now ->
        val n = now as Int
        CodePicture(
            CodeDots(25, 25) { x, y ->
                fun eye(ox: Int, oy: Int): Boolean? { val a = x - ox; val b = y - oy; return if (a in 0..6 && b in 0..6) (a == 0 || a == 6 || b == 0 || b == 6 || (a in 2..4 && b in 2..4)) else if (a in -1..7 && b in -1..7) false else null }
                eye(0, 0) ?: eye(18, 0) ?: eye(0, 18) ?: ((x * 31 + y * 17 + x * y * 7 + n * 13) % 5 < 2)
            },
            Modifier.size(190.dp),
        )
        Text("6212 4080 ${1000 + seed * 37 % 9000}", fontSize = TextSizes.Small)
    }
    Hint(tr("示意图案，扫不出来；点一下换一张", "A sample pattern that does not scan. Tap for another"))
}

@Composable
private fun BookCoverDemo() = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
    for (title in listOf(tr("海边的一年", "A year by the sea"), tr("怎样种好一盆花", "How to grow a flower"), tr("山里的小屋", "The cabin"))) BookCover(title, Modifier.size(90.dp, 126.dp))
    BookCover(tr("茶园", "Tea hills"), Modifier.size(90.dp, 126.dp), PictureState.Ready) { Box(Modifier.fillMaxSize().placePicture(DemoPlaces[5])) }
}

@Composable
private fun ReorderDemo() = DemoColumn {
    var order by remember { mutableStateOf(listOf(0, 1, 2, 3)) }
    val names = listOf(tr("相册", "Albums"), tr("收件箱", "Inbox"), tr("日程", "Agenda"), tr("账单", "Bills"))
    val icons = listOf(SoftIcons.Photo, SoftIcons.Mail, SoftIcons.Calendar, SoftIcons.Receipt)
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
        ReorderRows(order, { it }, { from, to -> order = order.toMutableList().apply { add(to, removeAt(from)) } }) { i ->
            Icon(icons[i].duo, null, Modifier.size(24.dp), tint = Brights.all[i])
            Text(names[i], Modifier.weight(1f).padding(start = 14.dp))
        }
    }
    Hint(tr("按住右边的把手拖，或者长按整行", "Drag the handle, or long-press a row"))
}

@Composable
private fun RankDemo() = DemoColumn(18.dp) {
    var mine by remember { mutableIntStateOf(5200) }
    val players = listOf("林晚" to 9820, "陈砚" to 8640, "Theo" to 7310, "周屿" to 6980, tr("我", "Me") to mine).withIndex().sortedByDescending { it.value.second }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Podium(listOf(PodiumPlace(tr("巷口面馆", "Noodle bar"), "¥386", tr("21 次", "21 visits")), PodiumPlace(tr("水果店", "Fruit shop"), "¥254", tr("9 次", "9 visits")), PodiumPlace(tr("咖啡角", "Coffee corner"), "¥198", tr("11 次", "11 visits"))))
    }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
        ReorderFree(players.map { it.index }, 64.dp) { index, rank -> val (name, score) = players[rank].value; RankRow(rank + 1, name, "$score", mine = index == 4, leading = { Box(Modifier.size(44.dp), Alignment.Center) { Avatar(name, size = if (rank < 3) 44.dp else 36.dp) } }) }
    }
    PillButton(tr("再来一局", "Play again"), { mine = if (mine > 9000) 5200 else mine + 2100 }, small = true)
}

/** 名次变了，整行滑到新位置。 */
@Composable
private fun ReorderFree(ids: List<Int>, rowHeight: Dp, row: @Composable (Int, Int) -> Unit) = Box(Modifier.fillMaxWidth().height(rowHeight * ids.size)) {
    for (id in ids.sorted()) key(id) { val rank = ids.indexOf(id); val y by animateFloatAsState(rank.toFloat(), spring(0.8f, 180f)); Box(Modifier.graphicsLayer { translationY = y * rowHeight.toPx() }) { row(id, rank) } }
}

@Composable
private fun RecordDemo() = DemoColumn {
    var at by remember { mutableIntStateOf(0) }
    val list = listOf(tr("周末去哪儿玩", "Weekend plans") to tr("今天 14:20", "Today 14:20"), tr("帮我改一封邮件", "Fix an email") to tr("今天 9:05", "Today 9:05"), tr("红烧肉怎么做", "Braised pork recipe") to tr("昨天", "Yesterday"), tr("晨跑计划", "Running plan") to tr("周三", "Wednesday"))
    RecordRows(list, at, { it.first }, { it.second }, { at = list.indexOf(it) })
}

@Composable
private fun DockSheetDemo() = DemoColumn {
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(listOf<String>()) }
    val state = remember { DockSheetState() }
    val scope = rememberCoroutineScope()
    val bar = remember { mutableFloatStateOf(0f) }
    val dock = rememberElementAnchor()
    val touch = rememberTouch()
    val focus = remember { FocusRequester() }
    dock.PublishSolid(LayerColors.card, touch) { Row(Modifier.padding(horizontal = 26.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Spacer(Modifier.size(24.dp)); Text(tr("点这条底栏", "Tap this dock")) } }
    Row(
        Modifier.elementAnchor(dock).elementAnchorSurface(dock).touchable(touch).solidSurface(touch, ContinuousCapsule, LayerColors.card).clickable(remember { MutableInteractionSource() }, null) { open = true }.padding(horizontal = 26.dp, vertical = 16.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) { Icon(SoftIcons.Spark.duo, null, Modifier.size(24.dp).dockMarkFrom(state), tint = DzhzTheme.colors.accent); Text(tr("点这条底栏", "Tap this dock")) }
    Hint(tr("先长成一条；发一句话变大半屏；再往上拉铺满，往下拽收起", "It grows into a bar. Send something for half height, pull up for full, drag down to close"))
    var shown by remember { mutableStateOf(false) }
    if (open) shown = true
    if (shown) OverlayLayer(interactive = open, zIndex = 4f) {
        DockSheet(state, open, { open = false }, dock, { bar.floatValue }, onClosed = { shown = false; sent = emptyList() }, onOpen = { runCatching { focus.requestFocus() } },
            mark = { Icon(SoftIcons.Spark.duo, null, Modifier.size(24.dp), tint = DzhzTheme.colors.accent) },
        ) { small ->
            Column(Modifier.fillMaxSize()) {
                if (!small) Column(Modifier.weight(1f).fillMaxWidth().padding(top = 34.dp, start = 18.dp, end = 18.dp), Arrangement.spacedBy(10.dp)) {
                    for (line in sent) Bubble(Modifier.align(Alignment.End), BubbleTail.TopEnd, DzhzTheme.colors.accent) { Text(line) }
                    if (sent.isNotEmpty()) Bubble(tail = BubbleTail.TopStart) { TypingDots() }
                } else Spacer(Modifier.weight(1f))
                Box(Modifier.onPlaced { bar.floatValue = it.size.height.toFloat() }.padding(if (small) 0.dp else 10.dp)) {
                    MessageField(text, { text = it }, tr("说点什么", "Say something"), focusRequester = focus, leading = { Box(Modifier.size(42.dp), Alignment.Center) { Icon(SoftIcons.Spark.duo, null, Modifier.size(24.dp).dockMarkTo(state), tint = DzhzTheme.colors.accent) } }, fill = if (small) Color.Transparent else Color.Unspecified, trailing = { SendKey({ sent = sent + text; text = ""; scope.launch { state.moveTo(DockDetent.Half) } }, enabled = text.isNotBlank()) })
                }
            }
        }
    }
}

@Composable
private fun WeekGridDemo() {
    val names = if (LocalEnglish.current) listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") else listOf("一", "二", "三", "四", "五", "六", "日")
    val days = names.mapIndexed { i, name -> WeekDay(name, "6/${8 + i}", special = i == 4) }
    val rows = remember {
        fun row(n: Int, h: Int, m: Int, optional: Boolean = false) = WeekRow("$n", h * 60 + m, h * 60 + m + 50, optional)
        listOf(row(1, 8, 0), row(2, 9, 0), row(3, 10, 10), row(4, 11, 10), row(5, 14, 0), row(6, 15, 0), row(7, 16, 10), row(8, 17, 10), row(9, 19, 0, true), row(10, 20, 0, true))
    }
    var lunch by remember { mutableStateOf(false) }
    var hello by remember { mutableStateOf<String?>(null) }
    fun at(h: Int, m: Int = 0) = h * 60 + m
    val items = buildList {
        add(WeekItem("paint", 0, at(8), at(9, 50), tr("水彩", "Watercolour"), Brights.Rose, tr("东楼 201", "East 201")))
        add(WeekItem("swim", 1, at(10, 10), at(12), tr("游泳", "Swimming"), Brights.Blue, tr("泳馆", "Pool"), dot = Color.Unspecified))
        add(WeekItem("cook", 1, at(11, 10), at(12), tr("烘焙", "Baking"), Brights.Amber, tr("厨房", "Kitchen")))
        add(WeekItem("piano", 2, at(14), at(15, 50), tr("钢琴", "Piano"), Brights.Violet, tr("琴房 6", "Room 6")))
        add(WeekItem("talk", 3, at(16, 10), at(18), tr("读书会", "Book club"), Brights.Teal, tr("二楼", "Upstairs"), tag = tr("讨论", "Talk")))
        add(WeekItem("run", 4, at(8), at(9, 50), tr("晨跑", "Morning run"), Brights.Green, tr("河边", "Riverside")))
        add(WeekItem("mei", 3, at(8), at(9, 50), tr("林晚：陶艺", "Lin Wan: pottery"), Brights.Slate, ghost = true))
        if (lunch) add(WeekItem("lunch", 2, at(12, 20), at(13, 10), tr("午饭", "Lunch"), Brights.Violet, tr("面馆", "Noodles")))
    }
    Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page).safeDrawingPadding()) {
        WeekGrid(
            days, rows, items, { hello = it.title }, today = 2, now = at(15, 20), spans = listOf(WeekSpan(tr("海边", "Seaside"), 4, 6, Brights.Teal)), bottomPadding = 72.dp,
            header = {
                Box(Modifier.padding(12.dp)) {
                    Hint(hello?.let { tr("点了$it", "Tapped $it") } ?: tr("周二第三节撞了两件事，左右翻", "Two things clash on Tuesday. Swipe that cell"))
                }
            },
        )
        PillButton(if (lunch) tr("取消午饭", "Cancel lunch") else tr("约一顿午饭", "Plan a lunch"), { lunch = !lunch }, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun SlideTrackDemo() = DemoColumn {
    var at by remember { mutableFloatStateOf(0f) }
    var note by remember { mutableStateOf("") }
    var points by remember { mutableIntStateOf(0) }
    val good = tr("对上了，记了 %d 个点", "Matched, %d points recorded")
    val bad = tr("差一点，再来一次", "Not quite. Try again")
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth
        val far = with(density) { (wide - 48.dp).toPx() }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.fillMaxWidth().height(130.dp).clip(ContinuousRoundedShape(Corners.Menu)).placePicture(DemoPlaces[2])) {
                val size = 46.dp
                Box(Modifier.offset(x = wide * 0.62f, y = 44.dp).size(size).clip(ContinuousRoundedShape(Corners.Block)).background(Color.Black.copy(alpha = 0.4f)))
                Box(Modifier.graphicsLayer { translationX = at / far * (wide - size).toPx(); translationY = 44.dp.toPx() }.size(size).clip(ContinuousRoundedShape(Corners.Block)).background(Color.White.copy(alpha = 0.85f)))
            }
            SlideTrack(
                { at }, tr("向右拖动滑块", "Drag to the right"), { points = 0; note = "" }, { by -> points++; at = (at + by.x).coerceIn(0f, far) },
                { val goal = with(density) { (wide * 0.62f).toPx() / (wide - 46.dp).toPx() } * far; if (kotlin.math.abs(at - goal) < 14f) note = good.replace("%d", "$points") else { note = bad; at = 0f } }, { at = 0f }, Modifier.fillMaxWidth(),
            )
        }
    }
    if (note.isNotBlank()) Hint(note)
}

@Composable
private fun PenBarDemo() = DemoColumn {
    var pen by remember { mutableIntStateOf(0) }
    var wide by remember { mutableFloatStateOf(0.35f) }
    var lines by remember { mutableStateOf(listOf<PenStroke>()) }
    var gone by remember { mutableStateOf(listOf<PenStroke>()) }
    val inks = listOf(PenColor(Brights.Slate, tr("石墨", "Graphite")), PenColor(Brights.Blue, tr("蓝", "Blue")), PenColor(Brights.Rose, tr("玫红", "Rose")), PenColor(Brights.Green, tr("绿", "Green")))
    Box(
        Modifier.fillMaxWidth().height(170.dp).clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card).pointerInput(pen, wide) {
            detectDragGestures({ at -> lines = lines + PenStroke(inks[pen].color, 2f + 12f * wide, listOf(at)); gone = emptyList() }) { change, _ -> change.consume(); lines = lines.dropLast(1) + lines.last().let { PenStroke(it.color, it.width, it.points + change.position) } }
        }.drawBehind {
            for (line in lines) for (i in 1 until line.points.size) drawLine(line.color, line.points[i - 1], line.points[i], line.width.dp.toPx(), StrokeCap.Round)
        },
        Alignment.Center,
    ) { if (lines.isEmpty()) Hint(tr("在这里画几笔", "Draw here")) }
    PenBar(
        inks, pen, { pen = it }, width = wide, onWidth = { wide = it },
        onUndo = { gone = gone + lines.last(); lines = lines.dropLast(1) }, canUndo = lines.isNotEmpty(), onRedo = { lines = lines + gone.last(); gone = gone.dropLast(1) }, canRedo = gone.isNotEmpty(),
    )
}

private class PenStroke(val color: Color, val width: Float, val points: List<Offset>)

@Composable
private fun WallpaperPanelDemo() = DemoColumn {
    WallpaperPanel(Modifier.fillMaxWidth(), DzhzTheme.colors.accent.copy(alpha = 0.1f)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(SoftIcons.Calendar.duo, null, Modifier.size(22.dp), tint = DzhzTheme.colors.accent)
            Text(tr("周六 9:40 上船，还有 2 天", "Ferry on Saturday 9:40, in 2 days"), Modifier.weight(1f), fontSize = TextSizes.Small)
        }
    }
    Hint(tr("页面垫着壁纸时，它会透出壁纸；这里没有壁纸，是淡色的底", "Over a wallpaper it turns to glass. Here it is a plain tint"))
}

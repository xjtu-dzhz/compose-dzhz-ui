package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.Avatar
import io.github.dzhz.ui.controls.FillIcon
import io.github.dzhz.ui.controls.FloatingTool
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.controls.IconTile
import io.github.dzhz.ui.controls.LikeButton
import io.github.dzhz.ui.controls.NamePlate
import io.github.dzhz.ui.controls.NamePlateFigure
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.ReactionChip
import io.github.dzhz.ui.controls.SeatCell
import io.github.dzhz.ui.controls.SeatColors
import io.github.dzhz.ui.controls.SeatState
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Tag
import io.github.dzhz.ui.controls.TagStyle
import io.github.dzhz.ui.controls.VersusBar
import io.github.dzhz.ui.controls.VersusFigure
import io.github.dzhz.ui.controls.VersusSide
import io.github.dzhz.ui.controls.VersusTurn
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.effect.PrivacyVeilPrefs
import io.github.dzhz.ui.lists.Byline
import io.github.dzhz.ui.lists.FieldRow
import io.github.dzhz.ui.lists.Legend
import io.github.dzhz.ui.lists.LegendItem
import io.github.dzhz.ui.lists.ListRow
import io.github.dzhz.ui.lists.QuoteBlock
import io.github.dzhz.ui.lists.SwitchPreference
import io.github.dzhz.ui.media.PictureBox
import io.github.dzhz.ui.media.PictureState
import io.github.dzhz.ui.media.PictureStrip
import io.github.dzhz.ui.media.ScreenPreview
import io.github.dzhz.ui.media.VideoChoice
import io.github.dzhz.ui.media.VideoControls
import io.github.dzhz.ui.media.VideoPane
import io.github.dzhz.ui.media.rememberVideoControls
import io.github.dzhz.ui.motion.SharedAnimatedContent
import io.github.dzhz.ui.motion.sharedContainer
import io.github.dzhz.ui.motion.sharedText
import io.github.dzhz.ui.schedule.WeekDay
import io.github.dzhz.ui.schedule.WeekGrid
import io.github.dzhz.ui.schedule.WeekItem
import io.github.dzhz.ui.schedule.WeekItemMenu
import io.github.dzhz.ui.schedule.WeekPreview
import io.github.dzhz.ui.schedule.WeekRow
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 列表行、署名、对局、名牌、资料、座位、屏幕预览、周表预览，还有拿它们拼的一条评论。小网页也编它。 */
internal val NewDemos: List<Demo> = listOf(
    Demo("list-row", "列表行", "List row", DemoGroup.Lists) { ListRowDemo() },
    Demo("byline", "署名行", "Byline", DemoGroup.Lists) { BylineDemo() },
    Demo("versus-bar", "对局双方", "Versus bar", DemoGroup.Controls) { VersusDemo() },
    Demo("name-plate", "名牌", "Name plate", DemoGroup.Controls) { NamePlateDemo() },
    Demo("field-row", "资料行", "Field row", DemoGroup.Lists) { FieldRowDemo() },
    Demo("seat-cell", "座位格", "Seat cell", DemoGroup.Controls) { SeatDemo() },
    Demo("screen-preview", "屏幕预览", "Screen preview", DemoGroup.Media) { ScreenPreviewDemo() },
    Demo("week-preview", "周表长按预览", "Week preview", DemoGroup.Lists, full = true) { WeekPreviewDemo() },
    Demo("video-controls", "视频控制", "Video controls", DemoGroup.Media, full = true) { VideoDemo() },
    Demo("comment", "示例：评论", "Example: comments", DemoGroup.Lists) { CommentDemo() },
)

@Composable
private fun Picture(i: Int, modifier: Modifier) = PictureBox(PictureState.Ready, modifier) { Box(Modifier.fillMaxSize().placePicture(DemoPlaces[i])) }

@Composable
private fun ListRowDemo() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
    var kept by remember { mutableStateOf(setOf(1)) }
    var said by remember { mutableStateOf("") }
    SolidCard(Modifier.fillMaxWidth()) {
        val rows = listOf(
            Triple(tr("海边民宿", "Seaside inn"), tr("离沙滩两百米，早餐到十点", "200 m from the beach, breakfast until ten"), SoftIcons.Home to Brights.Blue),
            Triple(tr("老街茶馆", "Old street teahouse"), tr("下午两点以后人少", "Quiet after two"), SoftIcons.Pin to Brights.Teal),
            Triple(tr("环岛小火车票，往返都能用，下雨也照常开", "Island train ticket, valid both ways, runs in the rain too"), tr("明天到期", "Expires tomorrow"), SoftIcons.Receipt to Brights.Amber),
        )
        val held = tr("长按了", "Long pressed ")
        val tapped = tr("打开", "Opened ")
        rows.forEachIndexed { i, (title, note, face) ->
            ListRow(
                title, note = note, leading = { IconTile(face.first.duo, face.second) },
                trailing = { AppIconButton({ kept = if (i in kept) kept - i else kept + i }) { FillIcon(SoftIcons.Star, i in kept, tr("收藏", "Save"), tint = Brights.Amber) } },
                onClick = { said = tapped + title }, onLongClick = { said = held + title },
            )
        }
        ListRow(tr("潜水体验", "Diving"), note = tr("今天风大，不开", "Closed today, too windy"), leading = { IconTile(SoftIcons.Photo.duo, Brights.Slate) }, enabled = false, onClick = {})
    }
    if (said.isNotBlank()) Hint(said)
    SolidCard(Modifier.fillMaxWidth()) {
        ListRow(
            tr("带上防晒和一件外套", "Pack sunscreen and a jacket"), overline = tr("行李", "Packing"), overlineAccent = tr("今晚要办", "Tonight"), marker = Brights.Rose,
            note = tr("海边中午很晒，晚上又凉。", "Hot at noon, chilly at night."), chevron = true, onClick = {},
        )
        ListRow(
            tr("去码头的车", "Bus to the pier"), overline = tr("交通", "Transport"), marker = Brights.Teal, chevron = true, onClick = {},
            below = { Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(6.dp)) { Tag(tr("直达", "Direct")); Tag(tr("可带车", "Bikes allowed")) } },
        )
    }
    // 标题飞过去：挂在 titleModifier 上
    var open by remember { mutableStateOf(false) }
    SolidCard(Modifier.fillMaxWidth()) {
        SharedAnimatedContent(open, contentAlignment = Alignment.TopStart) { shown ->
            if (!shown) ListRow(tr("第二天的安排", "Plan for day two"), leading = { Tag(tr("置顶", "Pinned"), color = Brights.Amber) }, chevron = true, titleModifier = Modifier.sharedText("plan"), onClick = { open = true })
            else Column(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) { open = false }.padding(20.dp), Arrangement.spacedBy(8.dp)) {
                Text(tr("第二天的安排", "Plan for day two"), Modifier.sharedText("plan"), fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
                Text(tr("上午看灯塔，中午回老城区吃饭，下午坐船。点一下收起。", "Lighthouse in the morning, lunch in the old town, then the boat. Tap to close."), fontSize = TextSizes.Small)
            }
        }
    }
    // 放进带颜色的卡里，字色跟着卡走
    SolidCard(Modifier.fillMaxWidth(), color = DzhzTheme.colors.accent) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ListRow(tr("行程单", "Itinerary"), note = tr("三天两晚，点开导出", "Three days, two nights. Tap to export"), chevron = true, onClick = {})
        }
    }
}

@Composable
private fun BylineDemo() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
    var open by remember { mutableStateOf(false) }
    SolidCard(Modifier.fillMaxWidth()) {
        SharedAnimatedContent(open) { shown ->
            Column(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) { open = !open }.padding(16.dp), Arrangement.spacedBy(10.dp)) {
                Byline(
                    "林晚", meta = tr("昨天 21:40", "Yesterday 21:40"),
                    avatar = { Avatar("林晚", Modifier.sharedContainer("face", CircleShape), if (shown) 44.dp else 34.dp) },
                    tags = { Tag(tr("领队", "Lead")) }, trailing = { Tag(tr("行程", "Trips"), Modifier.sharedContainer("kind", CircleShape), Brights.Teal) },
                    nameModifier = Modifier.sharedContainer("name", RectangleShape), metaModifier = Modifier.sharedText("when"),
                )
                Text(
                    tr("海边三天怎么走", "Three days by the sea"), Modifier.sharedText("title"), fontSize = if (shown) TextSizes.Title else TextSizes.Body, fontWeight = FontWeight.SemiBold,
                )
                if (shown) Text(tr("第一天只走海岸线，第二天去灯塔，最后一天留给市场。再点一下收回去。", "Coast on day one, lighthouse on day two, market on the last. Tap to go back."), fontSize = TextSizes.Small)
            }
        }
    }
    var said by remember { mutableStateOf("") }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        val reply = tr("正在回复这一条", "Replying")
        Byline(tr("名字特别特别长的一位旅行爱好者和她的小狗", "A traveller with a really long name and her little dog"), meta = tr("3 分钟前", "3 min ago"), tags = { Tag(tr("楼主", "Author"), color = Brights.Teal, style = TagStyle.Tint); Tag(tr("管理员", "Admin"), color = Brights.Blue, style = TagStyle.Tint) }, action = tr("回复", "Reply"), onAction = { said = reply })
        Text(tr("只有字的一种，正文和名字左对齐。", "Text only. The body lines up with the name."), Modifier.padding(top = 8.dp), fontSize = TextSizes.Small)
    }
    if (said.isNotBlank()) Hint(said)
}

@Composable
private fun VersusDemo() = DemoColumn {
    var turn by remember { mutableStateOf<VersusTurn?>(VersusTurn.Left) }
    var busy by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf(2 to 1) }
    val scope = rememberCoroutineScope()
    val serve = tr("该你发球", "Your serve")
    val think = tr("想一想…", "Thinking…")
    fun note(side: VersusTurn, rest: String) = if (turn != side) rest else if (busy) think else serve
    VersusBar(
        VersusSide("林晚", note(VersusTurn.Left, tr("上局赢了", "Won the last")), Brights.Blue) { Avatar("林晚", size = VersusFigure) },
        VersusSide("周野", note(VersusTurn.Right, tr("左手", "Left-handed")), Brights.Rose) { Avatar("周野", size = VersusFigure) },
        turn, busy = busy && turn != null, middle = "${score.first} : ${score.second}",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("换人", "Swap"), { turn = if (turn == VersusTurn.Left) VersusTurn.Right else VersusTurn.Left }, small = true, tonal = true)
        PillButton(tr("想一想", "Think"), { scope.launch { busy = true; delay(1800); busy = false } }, small = true)
        PillButton(if (turn == null) tr("再来一局", "Again") else tr("赢了", "Win"), {
            if (turn == null) turn = VersusTurn.Left else { score = if (turn == VersusTurn.Left) score.first + 1 to score.second else score.first to score.second + 1; turn = null }
        }, small = true)
    }
    VersusBar(
        VersusSide(tr("红队", "Red"), tr("先手", "First"), Color(0xFFE5484D)) { Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFE5484D))) },
        VersusSide(tr("蓝队", "Blue"), tr("后手", "Second"), Brights.Blue) { Box(Modifier.size(28.dp).clip(CircleShape).background(Brights.Blue)) }, turn,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NamePlateDemo() = DemoColumn(18.dp) {
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Text(tr("在平板上登录？", "Sign in on the tablet?"), fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
            Hint(tr("确认后，平板会用这个账号", "The tablet will use this account"))
            NamePlate("林晚", leading = { Avatar("林晚", size = NamePlateFigure) })
            PillButton(tr("确认登录", "Sign in"), {}, Modifier.fillMaxWidth().padding(top = 6.dp), primary = true)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NamePlate(tr("早起的人", "Early bird"), color = Brights.Amber) { Text("🌅", fontSize = 17.sp) }
        NamePlate(tr("面食派", "Noodle fan"), color = Brights.Rose) { Text("🍜", fontSize = 17.sp) }
        NamePlate(tr("周末才出门", "Weekends only"), color = Brights.Violet) { Text("🎧", fontSize = 17.sp) }
    }
}

private val DemoPrivacy = PrivacyKind("demo_identity")

@Composable
private fun FieldRowDemo() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
    var said by remember { mutableStateOf("") }
    var hides by remember { mutableStateOf(PrivacyVeilPrefs.hides(DemoPrivacy)) }
    val copied = tr("复制了：", "Copied: ")
    val copy: (String) -> Unit = remember(copied) { { said = copied + it } }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FieldRow(tr("收件人", "To"), "林晚", Modifier.weight(1f), stacked = true, copy = copy)
                FieldRow(tr("取件码", "Code"), "8-2-3017", Modifier.weight(1f), stacked = true, copy = copy)
            }
            FieldRow(tr("地址", "Address"), tr("海边路 12 号，灯塔旁边的蓝色小楼二层", "12 Seaside Road, second floor of the blue house by the lighthouse"), stacked = true, copy = copy)
            FieldRow(tr("手机号", "Phone"), "138 0000 5678", stacked = true, copy = copy, masked = "138 •••• 5678", veil = DemoPrivacy)
        }
    }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FieldRow(tr("寄件人", "From"), tr("小岛书店", "Island books"))
            FieldRow(tr("邮箱", "Email"), "hello@example.com", selectable = true)
            FieldRow(tr("运单号", "Tracking"), "YT 7300 2218 0045", copy = copy)
            FieldRow(tr("证件号", "ID"), "A1234567", copy = copy, veil = DemoPrivacy)
        }
    }
    SolidCard(Modifier.fillMaxWidth()) {
        SwitchPreference(tr("隐藏手机号和证件号", "Hide phone and ID"), hides, { hides = it; PrivacyVeilPrefs.setHides(DemoPrivacy, it) }, summary = tr("打开后点一下才看得到", "Tap to reveal when on"))
    }
    Hint(said.ifBlank { tr("长按一行复制；邮箱可以拖选", "Long press to copy. The email can be selected") })
}

@Composable
private fun SeatDemo() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
    var picked by remember { mutableIntStateOf(-1) }
    var starred by remember { mutableStateOf(setOf(1, 9)) }
    var mine by remember { mutableStateOf(SeatState.Mine) }
    val base = listOf(0, 0, 1, 1, 0, 1, 2, 0, 0, 1, 0, 0, 1, 0, 0)
    fun state(i: Int) = when (base[i]) { 0 -> SeatState.Free; 1 -> SeatState.Taken; else -> mine }
    val colors = SeatColors.current
    // 上面是自己画的座位图，颜色和下面的格子取自同一套
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Box(
            Modifier.fillMaxWidth().height(96.dp).drawBehind {
                val seat = 22.dp.toPx()
                val gap = (size.width - seat * 5) / 6f
                for (i in base.indices) {
                    val x = gap + (seat + gap) * (i % 5)
                    val y = (size.height - seat * 3) / 2f * (i / 5) + seat * (i / 5)
                    drawRoundRect(if (i == picked) colors.selected else colors.of(state(i)), Offset(x, y), Size(seat, seat), CornerRadius(8.dp.toPx()))
                    if (i in starred) drawCircle(colors.favorite, 3.dp.toPx(), Offset(x + seat, y))
                }
            },
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0..2) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (col in 0..4) { val i = row * 5 + col
                SeatCell("${"ABC"[row]}${col + 1}", state(i), { picked = if (picked == i) -1 else i }, Modifier.weight(1f), i == picked, i in starred, onLongClick = { starred = if (i in starred) starred - i else starred + i })
            }
        }
    }
    Legend(listOf(LegendItem(tr("空着", "Free"), colors.free), LegendItem(tr("有人", "Occupied"), colors.taken), LegendItem(tr("我的", "Yours"), colors.mine)), Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((s, name) in listOf(SeatState.Booked to tr("还没到", "Booked"), SeatState.Mine to tr("坐下", "Sit down"), SeatState.Away to tr("走开一会", "Step out"))) PillButton(name, { mine = s }, small = true, tonal = mine == s)
    }
    Hint(tr("点空着的选中，长按收藏", "Tap a free seat to pick it. Long press to save"))
}

@Composable
private fun ScreenPreviewDemo() = DemoColumn {
    var place by remember { mutableIntStateOf(0) }
    var top by remember { mutableFloatStateOf(0.12f) }
    var scale by remember { mutableFloatStateOf(1f) }
    val phone = DpSize(390.dp, 844.dp)
    ScreenPreview(Modifier.fillMaxWidth().height(400.dp), phone) {
        // 里面按真机的尺寸写，外框自己缩小
        Box(Modifier.fillMaxSize().placePicture(DemoPlaces[place]).pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ -> top = (top + pan.y / size.height).coerceIn(0.04f, 0.6f); scale = (scale * zoom).coerceIn(0.7f, 1.4f) }
        }) {
            Column(Modifier.fillMaxWidth().offset(y = 844.dp * top), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("9:41", color = Color.White, fontSize = (76 * scale).sp, fontWeight = FontWeight.Medium)
                Text(tr("6 月 10 日 星期三", "Wednesday, June 10"), color = Color.White, fontSize = (18 * scale).sp)
            }
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp), Arrangement.spacedBy(26.dp)) {
                for ((icon, color) in listOf(SoftIcons.Mail to Brights.Blue, SoftIcons.Calendar to Brights.Rose, SoftIcons.Photo to Brights.Green, SoftIcons.Settings to Brights.Slate)) {
                    Box(Modifier.size(60.dp).clip(ContinuousRoundedShape(Corners.Menu)).background(Color.White.copy(alpha = 0.88f)), Alignment.Center) { Icon(icon.duo, null, Modifier.size(32.dp), tint = color) }
                }
            }
        }
    }
    Hint(tr("拖动调位置，双指缩放时钟", "Drag to move, pinch to resize the clock"))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        for (i in 0..3) Box(Modifier.width(70.dp).clickable(remember { MutableInteractionSource() }, null) { place = i }) {
            ScreenPreview(Modifier.fillMaxWidth(), phone, description = tr(DemoPlaces[i].zh, DemoPlaces[i].en)) {
                Box(Modifier.fillMaxSize().placePicture(DemoPlaces[i])) { Text("9:41", Modifier.align(Alignment.TopCenter).padding(top = 100.dp), color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Medium) }
            }
        }
    }
}

@Composable
private fun WeekPreviewDemo() {
    fun at(h: Int, m: Int = 0) = h * 60 + m
    val rows = remember { listOf(8, 9, 10, 11, 14, 15, 16).mapIndexed { i, h -> WeekRow("${i + 1}", at(h), at(h, 50)) } }
    val names = if (LocalEnglish.current) listOf("Mon", "Tue", "Wed", "Thu", "Fri") else listOf("一", "二", "三", "四", "五")
    var said by remember { mutableStateOf("") }
    var gone by remember { mutableStateOf(setOf<String>()) }
    val details = mapOf(
        "paint" to listOf(tr("周一 8:00–9:50", "Monday 8:00–9:50"), tr("东楼 201", "East 201"), tr("苏禾老师", "with Su He"), tr("第 1–8 周", "Weeks 1–8")),
        "swim" to listOf(tr("周二 10:00–11:50", "Tuesday 10:00–11:50"), tr("泳馆", "Pool"), tr("带泳帽", "Bring a cap")),
        "piano" to listOf(tr("周三 14:00–15:50", "Wednesday 14:00–15:50"), tr("琴房 6", "Room 6")),
        "talk" to listOf(tr("周四 15:00–16:50", "Thursday 15:00–16:50"), tr("二楼，靠窗的长桌", "Upstairs, the long table by the window"), tr("这周读第三章", "Chapter three this week")),
    )
    val items = listOf(
        WeekItem("paint", 0, at(8), at(9, 50), tr("水彩入门：从天空和海开始", "Watercolour: start with sky and sea"), Brights.Rose, tr("东楼 201", "East 201")),
        WeekItem("swim", 1, at(10), at(11, 50), tr("游泳", "Swimming"), Brights.Blue, tr("泳馆", "Pool")),
        WeekItem("piano", 2, at(14), at(15, 50), tr("钢琴", "Piano"), Brights.Violet, tr("琴房 6", "Room 6")),
        WeekItem("talk", 3, at(15), at(16, 50), tr("读书会", "Book club"), Brights.Teal, tr("二楼", "Upstairs"), tag = tr("讨论", "Talk")),
    ).filter { it.key !in gone }
    val open = tr("查看", "Open")
    val drop = tr("这周不去", "Skip this week")
    val hint = tr("长按一格，电脑上是右键", "Long press a cell, or right-click")
    val seen = tr("看了", "Opened ")
    Column(Modifier.fillMaxSize().background(DzhzTheme.colors.page).safeDrawingPadding()) {
        Box(Modifier.padding(12.dp)) { Hint(said.ifBlank { hint }) }
        WeekGrid(
            names.mapIndexed { i, name -> WeekDay(name, "6/${8 + i}") }, rows, items, { said = seen + it.title }, today = 1,
            menu = { item -> WeekItemMenu({ WeekPreview(item, details[item.key].orEmpty()) }) { show -> option(open, icon = Glyphs.Info, onClick = show); option(drop, icon = SoftIcons.Trash.outline) { gone = gone + item.key } } },
        )
    }
}

private class Remark(val name: String, val time: String, val body: String, val tag: String = "", val quote: String = "", val pictures: Int = 0, val likes: Int = 0)

/** 不是控件：拿现成的零件拼一条评论，给人看怎么摆。 */
@Composable
private fun CommentDemo() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    val remarks = listOf(
        Remark("周野", tr("昨天 21:52", "Yesterday 21:52"), tr("灯塔那段路早上走最好，太阳在背后，拍照不逆光。", "Walk to the lighthouse in the morning. The sun is behind you."), pictures = 3, likes = 12),
        Remark("林晚", tr("昨天 22:10", "Yesterday 22:10"), tr("记下了，那就第二天早点出门。", "Noted. We will leave early on day two."), tr("楼主", "Author"), tr("灯塔那段路早上走最好", "Walk to the lighthouse in the morning"), likes = 3),
        Remark("苏禾", tr("3 分钟前", "3 min ago"), tr("市场周一不开，别排在最后一天。", "The market is closed on Mondays."), likes = 0),
    )
    var liked by remember { mutableStateOf(setOf(0)) }
    var cheers by remember { mutableStateOf(setOf("0🎉")) }
    var said by remember { mutableStateOf("") }
    val to = tr("回复 ", "Replying to ")
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 8.dp)) {
        remarks.forEachIndexed { i, remark ->
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
                Avatar(remark.name, size = 34.dp)
                Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    Byline(remark.name, meta = remark.time, tags = { if (remark.tag.isNotBlank()) Tag(remark.tag) }, action = tr("回复", "Reply"), onAction = { said = to + remark.name })
                    if (remark.quote.isNotBlank()) QuoteBlock { Text(remark.quote, fontSize = TextSizes.Small) }
                    Text(remark.body, fontSize = TextSizes.Body, lineHeight = 24.sp)
                    if (remark.pictures > 0) PictureStrip(remark.pictures) { n, m -> Picture(n + 1, m) }
                    if (i == 0) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((emoji, n) in listOf("🎉" to 2, "👀" to 1)) { val key = "$i$emoji"; val on = key in cheers; ReactionChip(emoji, n + if (on) 1 else 0, on) { cheers = if (on) cheers - key else cheers + key } }
                    }
                }
                LikeButton(i in liked, remark.likes + if (i in liked) 1 else 0, { liked = if (i in liked) liked - i else liked + i }, vertical = true)
            }
        }
    }
    if (said.isNotBlank()) Hint(said)
}

/** 画出来的「录像」：太阳从左走到右，云跟着飘。 */
@Composable
private fun Footage(place: DemoPlace, at: () -> Float) = Canvas(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
    drawPlace(DemoPlace(place.zh, place.en, "", "", place.sky, place.glow, place.far, place.near, 0.08f + 0.84f * at()))
    for (i in 0..2) drawOval(Color.White.copy(alpha = 0.5f), Offset(size.width * ((0.2f + i * 0.37f + at() * (1.4f + i)) % 1.3f - 0.2f), size.height * (0.12f + 0.09f * i)), Size(size.width * 0.17f, size.height * 0.07f))
}

@Composable
private fun VideoDemo() {
    val whole = 185_000L
    var at by remember { mutableLongStateOf(42_000L) }
    var playing by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var view by remember { mutableIntStateOf(0) }
    var sound by remember { mutableIntStateOf(0) }
    var turned by remember { mutableStateOf(false) }
    var mode by remember { mutableIntStateOf(0) }
    var said by remember { mutableStateOf("") }
    val state = rememberVideoControls()
    LaunchedEffect(playing, speed, mode, state.scrubbing) {
        if (!playing || mode >= 2 || state.scrubbing) return@LaunchedEffect
        while (at < whole) { delay(50); at = (at + 50 * speed).toLong().coerceAtMost(whole) }
        playing = false
        state.show()
    }
    val left = tr("海边", "Beach")
    val right = tr("雪山", "Mountain")
    val lost = tr("网络断了", "Connection lost")
    val gone = tr("这里会回到上一页", "This would go back")
    Column(Modifier.fillMaxSize().background(DzhzTheme.colors.page)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds().background(Color.Black), Alignment.Center) {
            VideoControls(
                state, tr("海边三天，第二天的录像", "Three days by the sea, day two"), playing, { playing = it; if (at >= whole) at = 0 }, at, whole, { at = it },
                if (turned) Modifier.requiredSize(maxHeight, maxWidth).rotate(90f) else Modifier.fillMaxSize(),
                buffered = (at + 30_000L).coerceAtMost(whole), live = mode == 1, playable = mode != 3, speed = speed, onSpeed = { speed = it },
                choices = listOf(
                    VideoChoice(tr("画面", "Picture"), listOf(left, right, tr("两个一起", "Both")), view) { view = it },
                    VideoChoice(tr("声音", "Sound"), listOf(left, right, tr("静音", "Muted")), sound) { sound = it },
                ),
                tools = listOf(FloatingTool(SoftIcons.Rotate.outline, tr("旋转屏幕", "Rotate")) { turned = !turned }), onBack = { said = gone },
            ) {
                val part = { at.toFloat() / whole }
                @Composable
                fun pane(i: Int, modifier: Modifier, name: String = "") = VideoPane(modifier, name, buffering = mode == 2, error = lost.takeIf { mode == 3 }, onRetry = { mode = 2 }) { if (mode != 3) Footage(DemoPlaces[if (i == 0) 0 else 2], part) }
                if (view < 2) pane(view, Modifier.fillMaxSize())
                else if (turned) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(2.dp)) { pane(0, Modifier.weight(1f).fillMaxHeight(), left); pane(1, Modifier.weight(1f).fillMaxHeight(), right) }
                else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(2.dp)) { pane(0, Modifier.weight(1f).fillMaxWidth(), left); pane(1, Modifier.weight(1f).fillMaxWidth(), right) }
            }
        }
        Row(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            listOf(tr("录像", "Video"), tr("直播", "Live"), tr("缓冲", "Buffering"), tr("断网", "Offline")).forEachIndexed { i, name -> PillButton(name, { mode = i; state.show() }, small = true, tonal = mode == i) }
        }
        if (said.isNotBlank()) Box(Modifier.padding(start = 16.dp, bottom = 10.dp)) { Hint(said) }
    }
}

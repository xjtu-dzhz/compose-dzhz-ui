package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.SilkLight
import io.github.dzhz.ui.background.SilkPalettes
import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.AppTile
import io.github.dzhz.ui.controls.Avatar
import io.github.dzhz.ui.controls.AvatarStack
import io.github.dzhz.ui.controls.ButtonPhase
import io.github.dzhz.ui.controls.FillIcon
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.controls.IconTile
import io.github.dzhz.ui.controls.MiniIcon
import io.github.dzhz.ui.controls.NumberGrid
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.PollOption
import io.github.dzhz.ui.controls.SlotPicker
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.SwatchRow
import io.github.dzhz.ui.controls.Tag
import io.github.dzhz.ui.controls.TagStyle
import io.github.dzhz.ui.controls.TextLink
import io.github.dzhz.ui.feedback.NoticeBar
import io.github.dzhz.ui.feedback.NoticeTone
import io.github.dzhz.ui.fields.MessageField
import io.github.dzhz.ui.fields.SearchField
import io.github.dzhz.ui.fields.SendKey
import io.github.dzhz.ui.fields.TextField
import io.github.dzhz.ui.lists.AgendaRow
import io.github.dzhz.ui.lists.ArrowPreference
import io.github.dzhz.ui.lists.CoverCard
import io.github.dzhz.ui.lists.Dot
import io.github.dzhz.ui.lists.ExpandItem
import io.github.dzhz.ui.lists.ExpandList
import io.github.dzhz.ui.lists.Legend
import io.github.dzhz.ui.lists.LegendItem
import io.github.dzhz.ui.lists.MessageRow
import io.github.dzhz.ui.lists.PreferenceItem
import io.github.dzhz.ui.lists.SettingsCard
import io.github.dzhz.ui.lists.SettingsIcon
import io.github.dzhz.ui.lists.SmallTitle
import io.github.dzhz.ui.lists.StatItem
import io.github.dzhz.ui.lists.StatTiles
import io.github.dzhz.ui.lists.SwitchPreference
import io.github.dzhz.ui.lists.WallWord
import io.github.dzhz.ui.lists.WordWall
import io.github.dzhz.ui.media.PictureBox
import io.github.dzhz.ui.media.PictureState
import io.github.dzhz.ui.media.PictureViewer
import io.github.dzhz.ui.media.RingChart
import io.github.dzhz.ui.media.RingPart
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.overlay.AppDropdownPreference
import io.github.dzhz.ui.overlay.BannerHost
import io.github.dzhz.ui.overlay.BannerState
import io.github.dzhz.ui.overlay.elementAnchor
import io.github.dzhz.ui.overlay.rememberElementAnchor
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** 小零件、输入、提示和内容行。小网页（`demo-lite`）只编它，快得多。 */
internal val PartDemos: List<Demo> = listOf(
    Demo("icon-button", "图标按钮", "Icon button", DemoGroup.Controls) { IconButtonDemo() },
    Demo("number-grid", "数字格子", "Number grid", DemoGroup.Controls) { NumberGridDemo() },
    Demo("slot-picker", "场次格", "Slot picker", DemoGroup.Controls) { SlotPickerDemo() },
    Demo("swatch-row", "取色点", "Swatch row", DemoGroup.Controls) { SwatchRowDemo() },
    Demo("poll-option", "投票选项", "Poll option", DemoGroup.Controls) { PollOptionDemo() },
    Demo("tag", "标签", "Tag", DemoGroup.Controls) { TagDemo() },
    Demo("icon-tile", "图标底板", "Icon tile", DemoGroup.Controls) { IconTileDemo() },
    Demo("avatar", "头像", "Avatar", DemoGroup.Controls) { AvatarDemo() },
    Demo("app-tile", "功能格", "App tile", DemoGroup.Controls) { AppTileDemo() },
    Demo("text-link", "文字按钮", "Text link", DemoGroup.Controls) { TextLinkDemo() },
    Demo("text-field", "输入框", "Text field", DemoGroup.Fields) { TextFieldDemo() },
    Demo("message-field", "输入条", "Message field", DemoGroup.Fields) { MessageFieldDemo() },
    Demo("notice-bar", "提示条", "Notice bar", DemoGroup.Feedback) { NoticeBarDemo() },
    Demo("banner", "消息条", "Banner", DemoGroup.Overlay) { BannerDemo() },
    Demo("expand-row", "展开收起", "Expand list", DemoGroup.Lists) { ExpandRowDemo() },
    Demo("stat-tiles", "数据格", "Stat tiles", DemoGroup.Lists) { StatTilesDemo() },
    Demo("legend", "圆点和图例", "Dot and legend", DemoGroup.Lists) { LegendDemo() },
    Demo("message-row", "消息行", "Message row", DemoGroup.Lists) { MessageRowDemo() },
    Demo("agenda-row", "日程行", "Agenda row", DemoGroup.Lists) { AgendaRowDemo() },
    Demo("cover-card", "封面卡", "Cover card", DemoGroup.Lists) { CoverCardDemo() },
    Demo("word-wall", "名字墙", "Word wall", DemoGroup.Lists) { WordWallDemo() },
    Demo("settings", "设置行", "Settings rows", DemoGroup.Lists) { SettingsDemo() },
    Demo("ring-chart", "圆环图", "Ring chart", DemoGroup.Media) { RingChartDemo() },
    Demo("picture-box", "图片框和看大图", "Pictures", DemoGroup.Media) { PictureBoxDemo() },
)

@Composable
internal fun Hint(text: String) = Text(text, color = DzhzTheme.colors.muted, style = DzhzTheme.type.note)

@Composable
private fun IconButtonDemo() = DemoColumn {
    var stars by remember { mutableStateOf(setOf(1)) }
    var left by remember { mutableStateOf(listOf(0, 1, 2)) }
    val names = listOf(tr("晨跑路线", "Morning run"), tr("海边三日", "Three days by the sea"), tr("周末菜单", "Weekend menu"))
    SettingsCard {
        for (i in left) PreferenceItem(names[i], trailing = {
            Row {
                AppIconButton({ stars = if (i in stars) stars - i else stars + i }) { FillIcon(SoftIcons.Star, i in stars, tr("收藏", "Favourite"), tint = Brights.Amber) }
                AppIconButton({ left = left - i }, danger = true) { Icon(SoftIcons.Trash.outline, tr("删除", "Delete"), Modifier.size(24.dp)) }
            }
        })
    }
    if (left.size < 3) PillButton(tr("恢复", "Restore"), { left = listOf(0, 1, 2) }, small = true)
}

@Composable
private fun NumberGridDemo() = DemoColumn(18.dp) {
    var weeks by remember { mutableStateOf(setOf(1, 2, 3, 5, 9, 10)) }
    var day by remember { mutableIntStateOf(2) }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
        NumberGrid(listOf(tr("一", "M"), tr("二", "T"), tr("三", "W"), tr("四", "T"), tr("五", "F"), tr("六", "S"), tr("日", "S")), { it == day }, { day = it }, single = true)
    }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
        NumberGrid(List(18) { "${it + 1}" }, { it in weeks }, { weeks = if (it in weeks) weeks - it else weeks + it }, columns = 6, marked = 6, faded = { it > 13 })
    }
    Hint(tr("上面选一个；下面按住横着划，能一片一片地选", "Pick one above. Below, press and sweep to pick a run"))
}

@Composable
private fun SlotPickerDemo() = DemoColumn {
    var picked by remember { mutableStateOf(setOf(2)) }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text("19:00–20:00", fontSize = TextSizes.Body, fontWeight = FontWeight.Medium)
            Hint(tr("余 5", "5 left"))
            Spacer(Modifier.weight(1f))
            Hint("¥20")
        }
        SlotPicker(List(8) { tr("${it + 1} 号场", "Court ${it + 1}") }, { it in picked }, { picked = if (it in picked) picked - it else picked + it }, { it == 1 || it == 4 || it == 5 }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SwatchRowDemo() = DemoColumn(18.dp) {
    var color by remember { mutableStateOf<Color?>(Brights.Teal) }
    IconTile(SoftIcons.Pin.duo, color ?: DzhzTheme.colors.accent, size = 72.dp)
    SwatchRow(Brights.all, color, { color = it }, onAuto = { color = null }, more = {})
}

@Composable
private fun PollOptionDemo() = DemoColumn(10.dp) {
    val options = listOf(tr("海边", "Seaside"), tr("山里", "Mountains"), tr("哪儿也不去", "Stay home"))
    val votes = listOf(14, 9, 4)
    var mine by remember { mutableIntStateOf(-1) }
    val now = votes.mapIndexed { i, n -> n + if (i == mine) 1 else 0 }
    options.forEachIndexed { i, name -> PollOption(name, i == mine, { mine = i }, share = if (mine < 0) null else now[i] / now.sum().toFloat(), leading = mine >= 0 && now[i] == now.max()) }
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(start = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Hint(tr("${now.sum()} 人投过", "${now.sum()} votes"))
        if (mine >= 0) TextLink(tr("撤回", "Take it back"), { mine = -1 })
    }
}

@Composable
private fun TagDemo() = DemoColumn {
    var step by remember { mutableIntStateOf(0) }
    val good = Brights.Green
    val (word, hue) = listOf(tr("排队中", "Queued") to Brights.Amber, tr("打印中", "Printing") to DzhzTheme.colors.accent, tr("可以取了", "Ready") to good, tr("打印失败", "Failed") to DzhzTheme.colors.danger)[step]
    SettingsCard {
        PreferenceItem(tr("周末音乐会", "Weekend concert"), trailing = { Tag(tr("直播中", "Live"), color = DzhzTheme.colors.danger, style = TagStyle.Solid) })
        PreferenceItem(tr("海报打印", "Poster printing"), trailing = { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Tag(tr("3 份", "3 copies")); Tag(word, color = hue) } })
        PreferenceItem(tr("借阅的书", "Borrowed books"), trailing = { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Tag(tr("5 本", "5 books")); Tag(tr("已还", "Returned"), color = good) } })
        PreferenceItem(tr("周日聚餐", "Sunday dinner"), trailing = { Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Tag(tr("家人", "Family"), color = Brights.Teal, style = TagStyle.Tint); Tag(tr("发起人", "Host"), color = Brights.Amber, style = TagStyle.Tint) } })
    }
    PillButton(tr("海报打印走到下一步", "Next printing step"), { step = (step + 1) % 4 }, small = true)
}

@Composable
private fun IconTileDemo() = DemoColumn(20.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
        IconTile(SoftIcons.Pin.duo, Brights.Teal, size = 28.dp)
        IconTile(SoftIcons.Photo.duo, Brights.Rose, size = 40.dp)
        IconTile(SoftIcons.Receipt.duo, Brights.Amber, size = 52.dp)
        IconTile(SoftIcons.Mail.duo, Brights.Blue, size = 64.dp)
        IconTile(Brights.Violet, size = 76.dp) { Text("7", color = Brights.Violet, fontSize = TextSizes.Title, fontWeight = FontWeight.Medium) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((i, icon) in listOf(SoftIcons.Calendar, SoftIcons.Bell, SoftIcons.Idea, SoftIcons.Cloud, SoftIcons.Folder, SoftIcons.Home).withIndex()) IconTile(icon.duo, Brights.all[i])
    }
}

@Composable
private fun AvatarDemo() = DemoColumn(18.dp) {
    val people = listOf("林晚", "林一舟", "周屿", "Theo", "Mina")
    var here by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        people.forEachIndexed { i, name -> if (i == 0) Avatar(name, size = 52.dp, loaded = here) { Box(Modifier.matchParentSize().placePicture(DemoPlaces[0])) } else Avatar(name, size = 52.dp) }
    }
    AvatarStack(people + "苏禾", size = 40.dp)
    PillButton(if (here) tr("收回照片", "Remove the photo") else tr("让第一个人的照片到", "Load the first photo"), { here = !here }, small = true)
}

@Composable
private fun AppTileDemo() = DemoColumn {
    var unread by remember { mutableIntStateOf(3) }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
        Row {
            AppTile(SoftIcons.Photo.duo, tr("相册", "Albums"), {}, Modifier.weight(1f), Brights.Rose)
            AppTile(SoftIcons.Mail.duo, tr("收件箱", "Inbox"), { unread = 0 }, Modifier.weight(1f), Brights.Blue, badge = unread)
            AppTile(SoftIcons.Calendar.duo, tr("日程", "Agenda"), {}, Modifier.weight(1f), Brights.Amber)
            AppTile(
                SoftIcons.Folder.duo, tr("更多", "More"), {}, Modifier.weight(1f),
                inside = listOf(MiniIcon(SoftIcons.Pin.duo, Brights.Teal), MiniIcon(SoftIcons.Receipt.duo, Brights.Violet), MiniIcon(SoftIcons.Cloud.duo, Brights.Blue), MiniIcon(SoftIcons.Bell.duo, Brights.Amber)),
            )
        }
    }
    PillButton(tr("来几条新消息", "Get new messages"), { unread += 2 }, small = true)
}

@Composable
private fun TextLinkDemo() = DemoColumn {
    val bills = listOf(tr("水费", "Water") to "46.20", tr("电费", "Electricity") to "128.75", tr("宽带", "Internet") to "99.00")
    var opened by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(ButtonPhase.Idle) }
    LaunchedEffect(phase) { if (phase == ButtonPhase.Busy) { delay(1500); phase = ButtonPhase.Done } else if (phase == ButtonPhase.Done) { delay(1200); phase = ButtonPhase.Idle } }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("本月账单", "Bills this month"), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            TextLink(if (opened == 0) tr("全部", "All") else tr("全部（$opened）", "All ($opened)"), { opened++ }, chevron = true)
        }
        for ((name, amount) in bills) Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp)) { Text(name, Modifier.weight(1f)); Text(amount) }
    }
    Hint(tr("要动手的操作用小号按钮", "Use a small button for real actions"))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("重新加载", "Reload"), { phase = ButtonPhase.Busy }, tonal = true, small = true, phase = phase, busyText = tr("加载中", "Loading"), doneText = tr("好了", "Done"))
        PillButton(tr("用浏览器打开", "Open in browser"), {}, small = true)
    }
}

@Composable
private fun TextFieldDemo() = DemoColumn {
    var find by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(TITLE) }
    var place by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val tooShort = tr("密码至少 6 位", "Use at least 6 characters")
    SearchField(find, { find = it }, label = tr("搜索", "Search"))
    TextField(name, { name = it }, Modifier.fillMaxWidth(), label = tr("名称", "Name"), singleLine = true, maxCount = 20)
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextField(place, { place = it }, Modifier.fillMaxWidth(), label = tr("地点", "Place"), singleLine = true)
            TextField(password, { password = it; error = null }, Modifier.fillMaxWidth(), label = tr("查看密码", "Album password"), singleLine = true, password = true, error = error)
            TextField(note, { note = it }, Modifier.fillMaxWidth(), label = tr("备注", "Notes"), minLines = 3)
        }
    }
    PillButton(tr("保存", "Save"), { error = if (password.length < 6) tooShort else null }, Modifier.fillMaxWidth(), primary = true)
}

private const val TITLE = "海边三日"

@Composable
private fun MessageFieldDemo() = DemoColumn(12.dp) {
    var text by remember { mutableStateOf("") }
    var file by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(sending) { if (sending) { delay(1600); sent = text; text = ""; file = false; sending = false } }
    sent?.let { Hint(tr("已发送：$it", "Sent: $it")) }
    MessageField(
        text, { text = it }, tr("写点什么，可以换行", "Write something, line breaks are fine"),
        above = if (!file) null else ({
            Row(Modifier.fillMaxWidth().padding(start = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Icon(SoftIcons.Photo.duo, null, Modifier.size(20.dp), tint = Brights.Rose)
                Text(tr("海边日落.jpg", "Seaside.jpg"), Modifier.weight(1f), fontSize = TextSizes.Small)
                AppIconButton({ file = false }) { Icon(Glyphs.Close, tr("移除", "Remove"), Modifier.size(18.dp)) }
            }
        }),
        leading = { AppIconButton({ file = true }) { Icon(Glyphs.Add, tr("附件", "Attach"), Modifier.size(24.dp)) } },
        trailing = { SendKey({ sending = !sending }, enabled = text.isNotBlank(), busy = sending) },
    )
}

@Composable
private fun NoticeBarDemo() = DemoColumn {
    var offline by remember { mutableStateOf(true) }
    var tip by remember { mutableStateOf(true) }
    var wrong by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        NoticeBar(
            if (wrong) tr("登录已失效，请重新登录", "Your session has expired. Sign in again") else tr("没有网络，显示的是昨天的内容", "Offline. Showing yesterday's content"),
            Modifier.padding(bottom = 10.dp), offline, if (wrong) NoticeTone.Danger else NoticeTone.Warning,
        )
        NoticeBar(tr("长按一张照片可以多选，再一起移动。", "Long-press a photo to select several and move them together."), Modifier.padding(bottom = 10.dp), tip, title = tr("一次整理多张", "Tidy up in one go"), onClose = { tip = false })
        SettingsCard { PreferenceItem(tr("海边三日", "Three days by the sea")); PreferenceItem(tr("周末菜单", "Weekend menu")) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(if (offline) tr("恢复网络", "Go online") else tr("断开网络", "Go offline"), { offline = !offline }, small = true)
        PillButton(if (wrong) tr("换成断网", "Show offline") else tr("换成出错", "Show an error"), { wrong = !wrong }, small = true)
        PillButton(tr("再看说明", "Show the tip"), { tip = true }, small = true, enabled = !tip)
    }
}

@Composable
private fun BannerDemo() = DemoColumn {
    val banner = remember { BannerState() }
    val photos = remember { mutableStateListOf(1, 2, 3, 4, 5) }
    var opened by remember { mutableIntStateOf(0) }
    val copied = tr("已复制", "Copied")
    val deleted = tr("已删除", "Deleted")
    val offline = tr("上传失败，请检查网络", "Upload failed. Check your connection.")
    val again = tr("再按一次退出", "Press again to exit")
    val link = tr("剪贴板里有一个相册链接", "There is an album link in your clipboard")
    val go = tr("打开", "Open")
    Hint(tr("带按钮的从底下来，不带的从顶上来；左右一滑就走", "With a button it comes from the bottom, without one from the top. Swipe it away"))
    PillButton(tr("复制一段文字", "Copy some text"), { banner.show(copied) }, Modifier.fillMaxWidth())
    PillButton(tr("上传失败", "Fail an upload"), { banner.fail(offline) }, Modifier.fillMaxWidth())
    PillButton(tr("按返回", "Press back"), { banner.countdown(again, 2000) }, Modifier.fillMaxWidth())
    PillButton(tr("删除一张，还剩 ${photos.size} 张", "Delete one of ${photos.size}"), { val photo = photos.removeAt(photos.lastIndex); banner.undoable(deleted) { photos.add(photo) } }, Modifier.fillMaxWidth(), enabled = photos.isNotEmpty())
    PillButton(if (opened == 0) tr("剪贴板里有链接", "Copy a link") else tr("剪贴板里有链接，打开过 $opened 次", "Copy a link, opened $opened times"), { banner.offer(link, go, Glyphs.Info) { opened++ } }, Modifier.fillMaxWidth())
    BannerHost(banner)
}

@Composable
private fun ExpandRowDemo() {
    var open by remember { mutableIntStateOf(0) }
    val days = listOf(tr("第一天", "Day one"), tr("第二天", "Day two"), tr("第三天", "Day three"))
    val plans = listOf(
        listOf("09:40" to tr("坐船", "Ferry"), "13:00" to tr("海鲜大排档", "Seafood lunch"), "18:20" to tr("看日落", "Sunset")),
        listOf("08:30" to tr("早饭", "Breakfast"), "10:00" to tr("爬山", "Hike"), "16:00" to tr("下山", "Way down")),
        listOf("10:00" to tr("集市", "Market"), "14:30" to tr("返程", "Way home")),
    )
    ExpandList(
        days.mapIndexed { i, day ->
            ExpandItem(day, tr(DemoPlaces[i].zh, DemoPlaces[i].en), { IconTile(SoftIcons.Pin.duo, Brights.all[i]) }, { Hint(tr("${plans[i].size} 处", "${plans[i].size} stops")) }) {
                for ((time, name) in plans[i]) Row(Modifier.fillMaxWidth().padding(start = 72.dp, end = 18.dp, top = 5.dp, bottom = 5.dp)) { Text(name, Modifier.weight(1f)); Hint(time) }
                Spacer(Modifier.height(10.dp))
            }
        },
        setOf(open), { open = if (open == it) -1 else it },
    )
}

@Composable
private fun StatTilesDemo() = DemoColumn(18.dp) {
    var at by remember { mutableIntStateOf(-1) }
    var ideas by remember { mutableIntStateOf(12) }
    StatTiles(
        listOf(StatItem(tr("想法", "Ideas"), "$ideas", Brights.Amber), StatItem(tr("问题", "Issues"), "5", Brights.Rose), StatItem(tr("提问", "Questions"), "0", Brights.Blue)),
        selected = at, onSelect = { at = it },
    )
    PillButton(tr("多一个想法", "Add an idea"), { ideas++ }, small = true)
    StatTiles(listOf(StatItem(tr("早餐", "Breakfast"), "¥6.5"), StatItem(tr("午餐", "Lunch"), "¥18"), StatItem(tr("晚餐", "Dinner"), "¥22"), StatItem(tr("合计", "Total"), "¥46.5", emphasized = true)))
}

@Composable
private fun LegendDemo() = DemoColumn {
    var at by remember { mutableIntStateOf(-1) }
    val items = listOf(LegendItem(tr("步行", "Walking"), Brights.Teal, "21 km"), LegendItem(tr("骑行", "Cycling"), Brights.Amber, "48 km"), LegendItem(tr("公交", "Bus"), Brights.Violet, "35 km"))
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Row(Modifier.fillMaxWidth().height(120.dp), Arrangement.spacedBy(7.dp), Alignment.Bottom) {
            repeat(12) { i ->
                val kind = i * 7 % 3
                val on = at < 0 || at == kind
                val seen by animateFloatAsState(if (on) 1f else 0.2f)
                val tall by animateFloatAsState(if (at == kind) 1.08f else 1f, spring(0.6f, 420f))
                val hue = items[kind].color
                Box(Modifier.weight(1f).height((38 + i * 53 % 72).dp).graphicsLayer { alpha = seen; scaleY = tall; transformOrigin = TransformOrigin(0.5f, 1f) }.clip(ContinuousRoundedShape(8.dp)).background(Brush.verticalGradient(listOf(hue, hue.copy(alpha = 0.62f)))))
            }
        }
        Legend(items, Modifier.fillMaxWidth().padding(top = 8.dp), at, { at = it })
    }
    Hint(tr("点一下图例，或者按住横着划", "Tap the legend, or press and slide along it"))
}

@Composable
private fun MessageRowDemo() = DemoColumn {
    var unread by remember { mutableStateOf(setOf(0, 1, 2)) }
    var done by remember { mutableStateOf(false) }
    fun flip(i: Int) { unread = if (i in unread) unread - i else unread + i }
    val fresh = List(4) { it in unread && !(it == 1 && done) }
    fun above(i: Int) = i > 0 && fresh[i - 1]
    fun below(i: Int) = i < 3 && fresh[i + 1]
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
        MessageRow(tr("周六的船票已出票", "Your ferry tickets are ready"), tr("行程", "Trips"), tr("刚刚", "Now"), SoftIcons.Pin, Brights.Teal, { flip(0) }, note = tr("9:40 在 3 号码头上船，提前一刻钟到", "Boards at 9:40 from pier 3. Arrive early"), unread = fresh[0], joinAbove = above(0), joinBelow = below(0))
        MessageRow(
            tr("电费还没交", "Electricity bill is due"), tr("账单", "Bills"), if (done) tr("已办完", "Done") else tr("今天截止", "Due today"), SoftIcons.Receipt, Brights.Amber, { if (!done) flip(1) },
            note = tr("这个月用了 86 度，一共 47.3 元", "86 kWh this month, 47.30 in total"), unread = fresh[1], joinAbove = above(1), joinBelow = below(1), done = done, urgent = !done, onLongClick = { done = !done },
        )
        MessageRow(tr("林晚给你留了言", "Lin Wan left you a note"), tr("消息", "Messages"), tr("昨天", "Yesterday"), SoftIcons.Mail, Brights.Blue, { flip(2) }, note = tr("周末一起去看海吗？我查了天气，两天都是晴的，风也不大", "Shall we go to the sea this weekend? It looks sunny both days"), unread = fresh[2], joinAbove = above(2), joinBelow = below(2))
        MessageRow(tr("上个月的照片整理好了", "Last month's photos are sorted"), tr("相册", "Albums"), tr("12 月 2 日", "2 Dec"), SoftIcons.Photo, Brights.Rose, { flip(3) }, unread = fresh[3], joinAbove = above(3), joinBelow = below(3))
    }
    PillButton(if (done) tr("撤回", "Undo") else tr("把电费标成办完", "Mark the bill as done"), { done = !done }, small = true)
}

@Composable
private fun AgendaRowDemo() = DemoColumn(18.dp) {
    var now by remember { mutableFloatStateOf(848f) }
    val clock = now.roundToInt()
    fun text(m: Int) = "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
    val plans = listOf(
        Plan(780, 40, tr("吃午饭", "Lunch"), tr("巷口面馆", "Noodle bar"), Brights.Amber), Plan(870, 60, tr("取画框", "Pick up the frame"), tr("东街 18 号", "18 East Street"), Brights.Rose),
        Plan(960, 45, tr("和林晚打电话", "Call Lin Wan"), tr("线上", "Online"), Brights.Blue), Plan(1110, 60, tr("给阳台的花换盆", "Repot the plants"), tr("土在楼下", "Soil is downstairs"), Brights.Green),
    )
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
        for (p in plans) {
            val end = p.from + p.long
            val going = clock in p.from until end
            AgendaRow(
                p.name, text(p.from), p.color, note = p.where, progress = if (going) (now - p.from) / p.long else null, past = clock >= end,
                hint = if (going) tr("还剩 ${end - clock} 分", "${end - clock} min left") else if (p.from - clock in 1..60) tr("${p.from - clock} 分后", "in ${p.from - clock} min") else "",
            )
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Hint(tr("现在 ${text(clock)}", "Now ${text(clock)}"))
        AppSlider(now, { now = it }, Modifier.weight(1f), valueRange = 770f..1190f)
    }
}

private class Plan(val from: Int, val long: Int, val name: String, val where: String, val color: Color)

@Composable
private fun CoverCardDemo() = DemoColumn(12.dp) {
    var spent by remember { mutableIntStateOf(1286) }
    CoverCard(tr("十月账单", "October bills"), { spent += 37 }, note = tr("比九月少花 214 元", "214 less than September"), figure = "¥$spent")
    CoverCard(tr("海边的一年", "A year by the sea"), {}, note = tr("12 次出发，38 顿海鲜", "12 trips, 38 seafood meals"), figure = "2026")
    CoverCard(tr("松林步道", "Pine trail"), {}, note = tr("没有数字时，右边就空着", "Without a figure the right side stays empty"))
    CoverCard(tr("换成流光", "With silk light"), {}, Modifier.height(170.dp), note = tr("背景可以换，流光留给大块的地方", "Swap the background. Keep silk light for large areas"), background = { SilkLight(if (LocalIsDarkTheme.current) SilkPalettes.Dusk else SilkPalettes.Dawn, speed = 0.6f) })
}

@Composable
private fun WordWallDemo() = DemoColumn {
    var at by remember { mutableIntStateOf(-1) }
    var over by remember { mutableIntStateOf(-1) }
    val names = remember {
        listOf(
            "苏禾" to 0.5f, "Arlo" to 0.05f, "陈砚" to 0.85f, "Mina" to 0.15f, "林晚" to 1f, "Theo" to 0.35f, "江野" to 0.1f, "周屿" to 0.7f, "Ines" to 0.25f, "许棠" to 0.4f, "Noor" to 0.6f, "Juno" to 0.3f, "沈青" to 0.2f, "Kai" to 0.12f, "顾南" to 0.55f, "Lena" to 0.08f,
        ).map { WallWord(it.first, it.second) }
    }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
        WordWall(names, Modifier.padding(vertical = 12.dp), at, { over = it }) { at = it }
        val shown = if (over >= 0) over else at
        SoftSwap(shown, Modifier.fillMaxWidth().height(40.dp), blur = 6.dp) { i ->
            if (i < 0) Hint(tr("横着划过去看看", "Slide across the names")) else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(names[i].text, fontWeight = FontWeight.Medium)
                Hint(tr("写了 ${(names[i].weight * 80).toInt() + 3} 篇", "${(names[i].weight * 80).toInt() + 3} entries"))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(1 + (names[i].weight * 3).toInt()) { Dot(Brights.all[it]) } }
            }
        }
    }
}

@Composable
private fun SettingsDemo() = Column(Modifier.fillMaxWidth()) {
    val tint = DzhzTheme.colors.accent
    var remind by remember { mutableStateOf(true) }
    var backup by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var sort by remember { mutableIntStateOf(0) }
    var opened by remember { mutableIntStateOf(0) }
    LaunchedEffect(saving) { if (saving) { delay(1200); backup = !backup; saving = false } }
    SmallTitle(tr("提醒", "Reminders"))
    SettingsCard {
        SwitchPreference(tr("到期提醒", "Due reminders"), remind, { remind = it }, summary = tr("到期前一小时通知", "One hour before"), startAction = { SettingsIcon(SoftIcons.Bell.duo, tint) })
        AppDropdownPreference(tr("排序方式", "Sort by"), listOf(tr("到期时间", "Due date"), tr("创建时间", "Created"), tr("标题", "Title")), sort, { sort = it }, startAction = { SettingsIcon(SoftIcons.Sort.duo, tint) })
    }
    SmallTitle(tr("账户", "Account"))
    SettingsCard {
        SwitchPreference(tr("自动备份", "Automatic backup"), backup, { saving = true }, summary = tr("等服务器确认后才切换", "Changes once the server confirms"), startAction = { SettingsIcon(SoftIcons.Cloud.duo, tint) }, loading = saving)
        ArrowPreference(tr("个人资料", "Profile"), { opened++ }, summary = if (opened == 0) tr("名字和头像", "Name and photo") else tr("点了 $opened 次", "Tapped $opened times"), startAction = { SettingsIcon(SoftIcons.Person.duo, tint) })
    }
}

@Composable
private fun RingChartDemo() = DemoColumn {
    var at by remember { mutableIntStateOf(-1) }
    var over by remember { mutableIntStateOf(-1) }
    val names = listOf(tr("吃饭", "Food"), tr("交通", "Transport"), tr("门票", "Tickets"), tr("其他", "Other"))
    val parts = remember(names) { listOf(1380f to Brights.Teal, 720f to Brights.Amber, 540f to Brights.Rose, 360f to Brights.Violet).mapIndexed { i, (v, c) -> RingPart(v, c, names[i]) } }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        RingChart(
            parts, tr("这趟花了 3000 元，吃饭最多", "3,000 spent, mostly on food"), Modifier.align(Alignment.CenterHorizontally), title = tr("一共", "Total"), format = { "¥${it.roundToInt()}" }, size = 220.dp,
            picked = at, onPick = { at = it }, onLook = { over = it },
        )
        Legend(parts.map { LegendItem(it.label, it.color, "${(it.value / 30f).roundToInt()}%") }, Modifier.fillMaxWidth().padding(top = 12.dp), if (over >= 0) over else at, { at = it })
    }
    RingChart(listOf(RingPart(72f, DzhzTheme.colors.accent)), tr("已完成 72%", "72% done"), total = 100f, size = 84.dp) { Text("72%", fontWeight = FontWeight.Medium, fontSize = TextSizes.Small) }
}

@Composable
private fun PictureBoxDemo() = DemoColumn {
    var state by remember { mutableStateOf(PictureState.Loading) }
    var open by remember { mutableStateOf(false) }
    var at by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(state) { if (state == PictureState.Loading) { delay(1400); state = PictureState.Ready } }
    LaunchedEffect(saving) { if (saving) { delay(1200); saving = false } }
    val anchors = List(3) { rememberElementAnchor() }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        repeat(3) { i ->
            PictureBox(state, Modifier.weight(1f).aspectRatio(1f).elementAnchor(anchors[i]).clickable(remember { MutableInteractionSource() }, null, enabled = state == PictureState.Ready) { at = i; open = true }, tint = DemoPlaces[i].glow, onRetry = { state = PictureState.Loading }) {
                Box(Modifier.fillMaxSize().placePicture(DemoPlaces[i]))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("重来一遍", "Load again"), { state = PictureState.Loading }, small = true)
        PillButton(tr("加载失败", "Fail"), { state = PictureState.Failed }, small = true)
    }
    Hint(tr("点开以后双击放大，往下拖收回", "Open one, double-tap to zoom, drag down to close"))
    PictureViewer(open, { open = false }, tr("风景", "Scenery"), 3, at, { anchors[it] }, { 1f }, { saving = true }, saving) { i, zoom ->
        Box(zoom, Alignment.Center) { Box(Modifier.fillMaxWidth().aspectRatio(1f).placePicture(DemoPlaces[i])) }
    }
}

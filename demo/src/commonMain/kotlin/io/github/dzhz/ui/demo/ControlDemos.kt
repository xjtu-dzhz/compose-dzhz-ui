package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.AppCheckLine
import io.github.dzhz.ui.controls.AppCheckRow
import io.github.dzhz.ui.controls.AppCheckbox
import io.github.dzhz.ui.controls.AppChipTabRow
import io.github.dzhz.ui.controls.AppColorPicker
import io.github.dzhz.ui.controls.AppDatePickerDialog
import io.github.dzhz.ui.controls.AppFilterChip
import io.github.dzhz.ui.controls.AppMultiChipTabRow
import io.github.dzhz.ui.controls.AppOptionGroup
import io.github.dzhz.ui.controls.AppRadio
import io.github.dzhz.ui.controls.AppRangeSlider
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.AppWheelPicker
import io.github.dzhz.ui.controls.ButtonPhase
import io.github.dzhz.ui.controls.ChoiceList
import io.github.dzhz.ui.controls.CountBadge
import io.github.dzhz.ui.controls.DayCalendar
import io.github.dzhz.ui.controls.FloatingTool
import io.github.dzhz.ui.controls.FloatingTools
import io.github.dzhz.ui.controls.LetterIndex
import io.github.dzhz.ui.controls.LocalTextDecorator
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.ChoiceTile
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Switch
import io.github.dzhz.ui.controls.TranslatableBlock
import io.github.dzhz.ui.controls.TranslatableText
import io.github.dzhz.ui.controls.TranslationState
import io.github.dzhz.ui.controls.rememberChoiceState
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Accents
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes
import io.github.dzhz.ui.theme.readableOn
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

internal val ControlDemos: List<Demo> = listOf(
    Demo("button", "按钮", "Button", DemoGroup.Controls) { ButtonDemo() },
    Demo("translatable", "内容翻译", "Translatable content", DemoGroup.Controls) { TranslatableDemo() },
    Demo("checkbox", "勾选框", "Checkbox", DemoGroup.Controls) { CheckboxDemo() },
    Demo("radio", "单选", "Radio", DemoGroup.Controls) { RadioDemo() },
    Demo("switch", "开关", "Switch", DemoGroup.Controls) { SwitchDemo() },
    Demo("chip", "胶囊", "Chips", DemoGroup.Controls) { ChipDemo() },
    Demo("segmented-tabs", "分段切换条", "Segmented tabs", DemoGroup.Controls) { SegmentedTabsDemo() },
    Demo("slider", "滑杆", "Slider", DemoGroup.Controls) { SliderDemo() },
    Demo("wheel-picker", "滚轮", "Wheel picker", DemoGroup.Controls) { WheelPickerDemo() },
    Demo("date-picker", "日期选择", "Date picker", DemoGroup.Controls) { DatePickerDemo() },
    Demo("color-picker", "取色器", "Color picker", DemoGroup.Controls) { ColorPickerDemo() },
    Demo("choice-list", "问卷选项", "Choice list", DemoGroup.Controls) { ChoiceListDemo() },
    Demo("option-group", "选项组", "Option group", DemoGroup.Controls) { OptionGroupDemo() },
    Demo("letter-index", "字母索引", "Letter index", DemoGroup.Controls, full = true) { LetterIndexDemo() },
    Demo("count-badge", "数量角标", "Count badge", DemoGroup.Controls) { CountBadgeDemo() },
    Demo("floating-tools", "浮动工具栏", "Floating tools", DemoGroup.Controls) { FloatingToolsDemo() },
    Demo("text-decorator", "文字装饰", "Text decoration", DemoGroup.Controls) { TextDecoratorDemo() },
)

@Composable
private fun ButtonDemo() = DemoColumn {
    var taps by remember { mutableIntStateOf(0) }
    PillButton(if (taps == 0) tr("主要按钮", "Primary") else tr("点了 $taps 下", "Tapped $taps times"), { taps++ }, Modifier.fillMaxWidth(), primary = true)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(tr("次要", "Secondary"), {}, Modifier.weight(1f))
        PillButton(tr("不可用", "Disabled"), {}, Modifier.weight(1f), enabled = false)
    }
    var phase by remember { mutableStateOf(ButtonPhase.Idle) }
    LaunchedEffect(phase) {
        if (phase == ButtonPhase.Busy) { delay(1500); phase = ButtonPhase.Done }
        if (phase == ButtonPhase.Done) { delay(1600); phase = ButtonPhase.Idle }
    }
    PillButton(tr("提交", "Submit"), { phase = ButtonPhase.Busy }, Modifier.fillMaxWidth(), primary = true, phase = phase)
    PillButton(tr("按住删除", "Hold to delete"), {}, Modifier.fillMaxWidth(), danger = true, holdToConfirm = true)
}

@Composable
private fun TranslatableDemo() = DemoColumn {
    val source = tr("离线词典", "Offline dictionary")
    val arrival = tr("我到车站了，在南门等你。", "I'm at the station. I'll wait by the south entrance.")
    var message by remember(arrival) { mutableStateOf<TranslationState<String>>(TranslationState.Idle) }
    LaunchedEffect(message, arrival) {
        if (message == TranslationState.Translating) {
            delay(650)
            message = TranslationState.Translated(arrival, source)
        }
    }
    TranslatableText(
        text = tr("I'm at the station. I'll wait by the south entrance.", "我到车站了，在南门等你。"),
        state = message,
        onTranslate = { message = TranslationState.Translating },
        modifier = Modifier.fillMaxWidth(),
    )

    val title = tr("站台变更", "Platform change")
    val departure = tr("开往海边的列车改从 6 号站台发车。", "The train to the coast now leaves from platform 6.")
    val timeout = tr("上次翻译超时", "Translation timed out")
    var notice by remember(title) {
        mutableStateOf<TranslationState<Pair<String, String>>>(TranslationState.Error(timeout))
    }
    LaunchedEffect(notice, title) {
        if (notice == TranslationState.Translating) {
            delay(650)
            notice = TranslationState.Translated(title to departure, source)
        }
    }
    TranslatableBlock(
        state = notice,
        onTranslate = { notice = TranslationState.Translating },
        modifier = Modifier.fillMaxWidth(),
        original = {
            Text(tr("Platform change", "站台变更"), fontWeight = FontWeight.Bold)
            Text(tr("The train to the coast now leaves from platform 6.", "开往海边的列车改从 6 号站台发车。"))
        },
    ) { (heading, body) ->
        Text(heading, fontWeight = FontWeight.Bold)
        Text(body)
    }
}

/** 卡片里的一行：左边是字，右边放控件。 */
@Composable
private fun ControlRow(text: String, modifier: Modifier = Modifier, end: @Composable () -> Unit) =
    Row(modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        end()
    }

/** 控件上面的一行小字：左边是名字，右边是此刻的值。 */
@Composable
private fun ValueLine(name: String, value: String) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
    Text(name, fontWeight = FontWeight.Medium)
    Text(value, color = DzhzTheme.colors.muted)
}

@Composable
private fun CheckboxDemo() = DemoColumn {
    val todos = listOf(tr("买牛奶", "Buy milk"), tr("给花浇水", "Water the plants"), tr("取快递", "Pick up the parcel"))
    var done by remember { mutableStateOf(setOf(0)) }
    AppOptionGroup {
        todos.forEachIndexed { i, todo ->
            ControlRow(todo, Modifier.toggleable(i in done, role = Role.Checkbox) { done = if (it) done + i else done - i }) { AppCheckbox(i in done, null) }
        }
    }
    Text(tr("完成 ${done.size} / ${todos.size}", "${done.size} of ${todos.size} done"), color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)
    var alone by remember { mutableStateOf(true) }
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        AppCheckbox(alone, { alone = it })
        AppCheckbox(true, {}, enabled = false)
        AppCheckbox(false, {}, enabled = false)
    }
}

@Composable
private fun RadioDemo() = DemoColumn {
    val ways = listOf(tr("步行", "Walk"), tr("骑车", "Bike"), tr("地铁", "Subway"))
    var way by remember { mutableIntStateOf(1) }
    AppOptionGroup {
        ways.forEachIndexed { i, name ->
            ControlRow(name, Modifier.selectable(way == i, role = Role.RadioButton) { way = i }) { AppRadio(way == i, null) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        AppRadio(true, {}, enabled = false)
        AppRadio(false, {}, enabled = false)
    }
}

@Composable
private fun SwitchDemo() = DemoColumn {
    var remind by remember { mutableStateOf(true) }
    var backup by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) {
        if (waiting) { delay(1400); backup = !backup; waiting = false }
    }
    AppOptionGroup {
        ControlRow(tr("行程提醒", "Trip reminders")) { Switch(remind, { remind = it }) }
        ControlRow(tr("自动备份照片", "Back up photos")) { Switch(backup, { waiting = true }, loading = waiting) }
        ControlRow(tr("不可用", "Disabled")) { Switch(true, {}, enabled = false) }
    }
}

@Composable
private fun ChipDemo() = DemoColumn(18.dp) {
    val kinds = listOf(tr("全部", "All"), tr("餐饮", "Food"), tr("交通", "Transport"), tr("购物", "Shopping"), tr("娱乐", "Fun"), tr("医疗", "Health"), tr("旅行", "Travel"))
    var kind by remember { mutableIntStateOf(0) }
    AppChipTabRow(kinds.indices.toList(), kind, { kind = it }, { kinds[it] }, bleed = 20.dp)

    val days = listOf(tr("周一", "Mon"), tr("周二", "Tue"), tr("周三", "Wed"), tr("周四", "Thu"), tr("周五", "Fri"), tr("周六", "Sat"), tr("周日", "Sun"))
    var picked by remember { mutableStateOf(setOf(0, 2)) }
    AppMultiChipTabRow(days.indices.toList(), picked, { picked = if (it in picked) picked - it else picked + it }, { days[it] }, bleed = 20.dp)

    var month by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFilterChip(!month, { month = false }, tr("本周", "This week"))
        AppFilterChip(month, { month = true }, tr("本月", "This month"))
    }

    var plan by remember { mutableStateOf("") }
    val park = tr("去公园", "Go to the park")
    val coffee = tr("喝咖啡", "Get coffee")
    val ride = tr("骑车", "Ride a bike")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PillButton(park, { plan = park }, small = true, icon = SoftIcons.Tree.outline)
        PillButton(coffee, { plan = coffee }, small = true, icon = SoftIcons.Cup.outline)
        PillButton(ride, { plan = ride }, small = true)
    }
    Text(plan.ifEmpty { tr("点一个建议", "Tap a suggestion") }, color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)
}

@Composable
private fun SmallIcon(icon: ImageVector) = Icon(icon, null, Modifier.size(14.dp))

@Composable
private fun SegmentedTabsDemo() = DemoColumn(18.dp) {
    val spans = listOf(tr("日", "Day"), tr("周", "Week"), tr("月", "Month"), tr("年", "Year"))
    var span by remember { mutableIntStateOf(1) }
    AppSegmentedTabs(spans, span, { span = it })
    val steps = listOf("6,204", "41,380", "182,750", "2,034,100")[span]
    Text(steps, fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
    Text(tr("步数", "Steps"), color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)

    var side by remember { mutableIntStateOf(0) }
    AppOptionGroup {
        AppSegmentedTabs(listOf(tr("支出", "Spent"), tr("收入", "Earned")), side, { side = it }, embedded = true)
        ControlRow(if (side == 0) tr("午饭", "Lunch") else tr("退款", "Refund")) { Text(if (side == 0) "-28.00" else "+65.00") }
    }

    var size by remember { mutableIntStateOf(1) }
    AppSegmentedTabs(listOf(tr("小", "S"), tr("中", "M"), tr("大", "L")), size, { size = it }, Modifier.padding(horizontal = 60.dp), compact = true)
}

@Composable
private fun SliderDemo() = DemoColumn {
    var volume by remember { mutableFloatStateOf(0.6f) }
    ValueLine(tr("音量", "Volume"), "${(volume * 100).roundToInt()}%")
    AppSlider(volume, { volume = it })

    var people by remember { mutableFloatStateOf(3f) }
    ValueLine(tr("人数", "Guests"), "${people.roundToInt()}")
    AppSlider(people, { people = it }, valueRange = 1f..6f, steps = 4)

    var price by remember { mutableStateOf(200f..600f) }
    ValueLine(tr("价格", "Price"), "${price.start.roundToInt()} – ${price.endInclusive.roundToInt()}")
    AppRangeSlider(price, { price = it }, valueRange = 0f..1000f)

    var periods by remember { mutableStateOf(3f..6f) }
    ValueLine(tr("节次", "Periods"), "${periods.start.roundToInt()} – ${periods.endInclusive.roundToInt()}")
    AppRangeSlider(periods, { periods = it }, valueRange = 1f..11f, steps = 9)

    var place by remember { mutableIntStateOf(0) }
    AppSlider(
        listOf(tr("靠窗", "Window"), tr("中间", "Middle"), tr("过道", "Aisle")), place, { place = it },
        title = tr("座位", "Seat"), filled = false,
    )

    var played by remember { mutableFloatStateOf(75f) }
    val seconds = played.roundToInt()
    ValueLine(tr("播放进度", "Playback"), "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}")
    AppSlider(played, { played = it }, valueRange = 0f..240f, precise = true)

    AppSlider(0.4f, {}, enabled = false)
}

@Composable
private fun WheelPickerDemo() = DemoColumn {
    val days = listOf(tr("周一", "Mon"), tr("周二", "Tue"), tr("周三", "Wed"), tr("周四", "Thu"), tr("周五", "Fri"), tr("周六", "Sat"), tr("周日", "Sun"))
    var day by remember { mutableIntStateOf(0) }
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(30) }
    val time = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    Text("${days[day]} $time", fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
    AppOptionGroup {
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            AppWheelPicker(day, { day = it }, days.indices, tr("星期", "Day"), Modifier.weight(1f), formatter = { days[it] })
            AppWheelPicker(hour, { hour = it }, 0..23, tr("小时", "Hour"), Modifier.weight(1f))
            AppWheelPicker(minute, { minute = it }, 0..59, tr("分钟", "Minute"), Modifier.weight(1f))
        }
    }
}

@Composable
private fun DatePickerDemo() = DemoColumn(20.dp) {
    val dates = LocalUiWords.current.dates
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val first = LocalDate(today.year, 1, 1)
    val last = LocalDate(today.year + 1, 12, 31)
    var date by remember { mutableStateOf(today) }
    var asking by remember { mutableStateOf(false) }
    DayCalendar(date, { date = it }, first, last, today, title = tr("出发日期", "Departure"))
    PillButton(tr("在对话框里选：${dates.day(date)}", "Pick in a dialog: ${dates.day(date)}"), { asking = true }, Modifier.fillMaxWidth())
    AppDatePickerDialog(asking, tr("出发日期", "Departure"), date, first, last, { asking = false }, { date = it; asking = false })
}

@Suppress("DEPRECATION")
@Composable
private fun ColorPickerDemo() = DemoColumn(18.dp) {
    var color by remember { mutableStateOf(Color(0xFF3E7BD6)) }
    Box(
        Modifier.fillMaxWidth().height(84.dp).clip(ContinuousRoundedShape(Corners.Card)).background(color).padding(20.dp),
        Alignment.CenterStart,
    ) { Text(tr("周末行程", "Weekend trip"), color = readableOn(color, Color.White), fontSize = TextSizes.Title, fontWeight = FontWeight.Bold) }
    AppColorPicker(color, { color = it }, Modifier.fillMaxWidth(), showPreview = false)
}

@Composable
private fun ChoiceListDemo() = DemoColumn {
    val options = listOf(tr("爬山，路程长一点也可以", "Hiking, even if it is a long way"), tr("看展", "An exhibition"), tr("在家做饭", "Cooking at home"))
    var mode by remember { mutableIntStateOf(0) }
    var sent by remember { mutableStateOf<List<String>>(emptyList()) }
    val state = rememberChoiceState(mode, options, multiple = mode == 1)
    AppSegmentedTabs(listOf(tr("单选", "Pick one"), tr("多选", "Pick several")), mode, { mode = it; sent = emptyList() }, compact = true)
    ChoiceList(state, options, allowOther = true, Modifier.fillMaxWidth())
    PillButton(tr("提交", "Submit"), { sent = state.answers }, Modifier.fillMaxWidth(), primary = true, enabled = state.answers.isNotEmpty() && !state.otherMissing)
    if (sent.isNotEmpty()) Text(tr("已提交：", "Submitted: ") + sent.joinToString(tr("、", ", ")), color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)
}

@Composable
private fun OptionGroupDemo() = DemoColumn(20.dp) {
    val notices = listOf(tr("账单到期", "Bills due"), tr("行程变动", "Trip changes"), tr("照片整理好了", "Photo albums ready"))
    var on by remember { mutableStateOf(setOf(0, 1)) }
    AppOptionGroup {
        notices.forEachIndexed { i, name -> AppCheckRow(name, i in on) { on = if (i in on) on - i else on + i } }
    }
    val calendars = listOf(
        tr("本机日历", "On this device") to tr("只在这台手机上看得到", "Visible on this phone only"),
        tr("家庭", "Family") to tr("三个人共用", "Shared by three people"),
        tr("节假日", "Holidays") to tr("只能看，不能写入", "Read only"),
    )
    var target by remember { mutableIntStateOf(0) }
    AppOptionGroup(Modifier.selectableGroup()) {
        calendars.forEachIndexed { i, (name, note) -> AppCheckRow(name, i == target, note = note, multiple = false, enabled = i != 2) { target = i } }
    }
    var keep by remember { mutableStateOf(true) }
    AppCheckLine(tr("以后都写进这个日历", "Always use this calendar"), keep, { keep = it })
    val rooms = listOf(tr("客厅", "Living room"), tr("厨房", "Kitchen"), tr("卧室", "Bedroom"), tr("书房", "Study"))
    var picked by remember { mutableStateOf(setOf(1)) }
    rooms.indices.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            pair.forEach { i -> ChoiceTile(rooms[i], i in picked, true, { picked = if (i in picked) picked - i else picked + i }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun LetterIndexDemo() {
    val text = tr(
        "A 安康 安庆\nB 宝鸡 保定 北京\nC 长沙 成都 重庆\nD 大理 大连\nF 福州 佛山\nG 广州 贵阳 桂林\nH 哈尔滨 杭州 合肥\nJ 济南 嘉兴\nK 昆明 开封\nL 兰州 洛阳\nN 南京 南宁 宁波\nQ 青岛 泉州\nS 上海 深圳 苏州\nT 太原 天津\nW 武汉 无锡\nX 西安 厦门 西宁\nY 银川 扬州\nZ 郑州 珠海",
        "A Amsterdam Athens\nB Barcelona Berlin Boston\nC Cairo Chicago Copenhagen\nD Denver Dublin\nE Edinburgh\nF Florence Frankfurt\nG Geneva Glasgow\nH Hamburg Helsinki\nI Istanbul\nK Kyoto\nL Lisbon London Lyon\nM Madrid Milan Munich\nN Naples Nairobi\nO Osaka Oslo\nP Paris Porto Prague\nR Rome Rotterdam\nS Seattle Seoul Sydney\nT Tokyo Toronto\nV Vancouver Vienna\nW Warsaw\nZ Zurich",
    )
    // 每组第一个是字母，后面是这一组的城市；starts 是各组在列表里从第几行开始
    val groups = remember(text) { text.lines().map { it.split(" ") } }
    val starts = remember(groups) { groups.runningFold(0) { at, group -> at + group.size } }
    val letters = remember(groups) { groups.map { it.first() }.toSet() }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val current by remember(groups) { derivedStateOf { groups[starts.indexOfLast { it <= list.firstVisibleItemIndex }.coerceIn(0, groups.lastIndex)].first() } }
    val colors = DzhzTheme.colors
    val inset = WindowInsets.safeDrawing.asPaddingValues()
    Box(Modifier.fillMaxSize().background(colors.page)) {
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = inset) {
            groups.forEach { group ->
                item { Text(group.first(), Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp), color = colors.muted, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium) }
                items(group.drop(1)) { Text(it, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) }
            }
        }
        LetterIndex(
            letters, current, { letter -> scope.launch { list.scrollToItem(starts[groups.indexOfFirst { it.first() == letter }]) } },
            Modifier.align(Alignment.CenterEnd).padding(inset),
        )
    }
}

@Composable
private fun CountBadgeDemo() = DemoColumn(24.dp) {
    var mails by remember { mutableIntStateOf(8) }
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        BadgedIcon(SoftIcons.Mail.outline, mails)
        BadgedIcon(SoftIcons.Bag.outline, 3, Accents.Rose.color)
        BadgedIcon(SoftIcons.Chats.outline, 128, Accents.Teal.color)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(tr("来一封信", "New mail"), { mails++ }, Modifier.weight(1f))
        PillButton(tr("全部已读", "Mark all read"), { mails = 0 }, Modifier.weight(1f), enabled = mails > 0)
    }
}

@Composable
private fun BadgedIcon(icon: ImageVector, count: Int, accent: Color = Color.Unspecified) = Box(Modifier.size(48.dp), Alignment.Center) {
    Icon(icon, null, Modifier.size(28.dp))
    if (count > 0) CountBadge(count, Modifier.align(Alignment.TopEnd), accent)
}

@Composable
private fun FloatingToolsDemo() = DemoColumn {
    var parks by remember { mutableStateOf(false) }
    var traffic by remember { mutableStateOf(true) }
    var locating by remember { mutableStateOf(false) }
    var unread by remember { mutableStateOf(true) }
    LaunchedEffect(locating) {
        if (locating) { delay(1400); locating = false }
    }
    val road = DzhzTheme.colors.ink.copy(alpha = 0.12f)
    val busy = Accents.Amber.color
    val green = Accents.Green.color.copy(alpha = 0.22f)
    Box(Modifier.fillMaxWidth().height(230.dp).clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card)) {
        Canvas(Modifier.fillMaxSize()) {
            if (parks) {
                drawCircle(green, size.height * 0.2f, Offset(size.width * 0.2f, size.height * 0.24f))
                drawCircle(green, size.height * 0.16f, Offset(size.width * 0.62f, size.height * 0.78f))
            }
            val wide = 9.dp.toPx()
            drawLine(road, Offset(0f, size.height * 0.52f), Offset(size.width, size.height * 0.4f), wide)
            drawLine(road, Offset(size.width * 0.42f, 0f), Offset(size.width * 0.36f, size.height), wide)
            if (traffic) drawLine(busy, Offset(size.width * 0.1f, size.height * 0.508f), Offset(size.width * 0.6f, size.height * 0.448f), wide / 2f, StrokeCap.Round)
        }
        FloatingTools(
            listOf(
                FloatingTool(SoftIcons.Layers.outline, tr("绿地", "Parks"), on = parks) { parks = !parks },
                FloatingTool(SoftIcons.Traffic.outline, tr("路况", "Traffic"), on = traffic, tint = busy) { traffic = !traffic },
                FloatingTool(SoftIcons.Locate.outline, tr("定位", "Locate"), busy = locating) { locating = true },
                FloatingTool(SoftIcons.Bell.outline, tr("提醒", "Alerts"), dot = unread) { unread = false },
            ),
            Modifier.align(Alignment.CenterEnd).padding(end = 14.dp), vertical = true,
        )
    }

    var picked by remember { mutableStateOf(setOf(1)) }
    var starred by remember { mutableStateOf(setOf<Int>()) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        Accents.all.take(4).forEachIndexed { i, accent ->
            Box(
                Modifier.weight(1f).aspectRatio(1f).clip(ContinuousRoundedShape(Corners.Block)).background(accent.color.copy(alpha = 0.32f))
                    .toggleable(i in picked, role = Role.Checkbox) { picked = if (it) picked + i else picked - i }.padding(6.dp),
            ) {
                AppCheckbox(i in picked, null, Modifier.align(Alignment.TopEnd))
                if (i in starred) Icon(SoftIcons.Star.solid, tr("已收藏", "Starred"), Modifier.align(Alignment.BottomStart).size(18.dp), accent.color)
            }
        }
    }
    val one = picked.singleOrNull()
    Box(Modifier.fillMaxWidth().height(56.dp), Alignment.Center) {
        FloatingTools(
            listOfNotNull(
                FloatingTool(SoftIcons.Share.outline, tr("分享", "Share")) {},
                if (one == null) null
                else FloatingTool(SoftIcons.Star.outline, tr("收藏", "Star"), on = one in starred) { starred = if (one in starred) starred - one else starred + one },
                FloatingTool(SoftIcons.Close.outline, tr("取消选择", "Clear selection")) { picked = emptySet() },
            ),
            visible = picked.isNotEmpty(), title = tr("已选 ${picked.size} 张", "${picked.size} selected"),
        )
    }
}

@Composable
private fun TextDecoratorDemo() = DemoColumn {
    var width by remember { mutableFloatStateOf(1f) }
    var singleLine by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    val route = tr(
        "周六先去[?湖畔花园?]，再到[?旧城集市?]。",
        "Visit [?Lakeside Gardens?] and [?Old Town Market?] on Saturday. ",
    )
    val action = if (details) tr("收起", "Hide details") else tr("集合时间", "Meeting time")
    val message = remember(route, action) {
        buildAnnotatedString {
            append(route)
            withLink(LinkAnnotation.Clickable("details") { details = !details }) { append(action) }
        }
    }
    Text(tr("两处地点都还没定，暂用问号标出。", "Both stops are tentative, as the question marks show."), color = DzhzTheme.colors.muted)
    CompositionLocalProvider(LocalTextDecorator provides DraftTerms) {
        Text(message, Modifier.fillMaxWidth(width), maxLines = if (singleLine) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
    }
    if (details) Text(tr("上午九点在车站集合。", "Meet at the station at 9 am."))
    ValueLine(tr("文字区域宽度", "Text width"), "${(width * 100).roundToInt()}%")
    AppSlider(width, { width = it }, valueRange = 0.5f..1f)
    AppCheckRow(tr("只显示一行", "Limit to one line"), singleLine) { singleLine = !singleLine }
}


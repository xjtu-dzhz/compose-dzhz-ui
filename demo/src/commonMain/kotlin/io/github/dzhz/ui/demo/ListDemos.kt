package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.lists.ListRow
import io.github.dzhz.ui.controls.AppFilterChip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppCheckbox
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.glass.tabContentPadding
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.lists.AppSelectionBarHost
import io.github.dzhz.ui.lists.CardPager
import io.github.dzhz.ui.lists.InsightChipFlow
import io.github.dzhz.ui.lists.InsightComposer
import io.github.dzhz.ui.lists.InsightContextLine
import io.github.dzhz.ui.lists.InsightIconAction
import io.github.dzhz.ui.lists.InsightList
import io.github.dzhz.ui.lists.InsightPanel
import io.github.dzhz.ui.lists.InsightSummary
import io.github.dzhz.ui.lists.InsightTip
import io.github.dzhz.ui.lists.KeepTopOnInsert
import io.github.dzhz.ui.lists.NewsRow
import io.github.dzhz.ui.lists.SectionDivider
import io.github.dzhz.ui.lists.SelectionAction
import io.github.dzhz.ui.lists.SwipeAction
import io.github.dzhz.ui.lists.SwipeActionRow
import io.github.dzhz.ui.lists.SwipeRow
import io.github.dzhz.ui.lists.SwipeSpec
import io.github.dzhz.ui.lists.VerticalSectionDivider
import io.github.dzhz.ui.lists.rememberRetainedLazyListState
import io.github.dzhz.ui.lists.rememberSwipeRowsState
import io.github.dzhz.ui.lists.rowGroup
import io.github.dzhz.ui.overlay.PreviewMenu
import io.github.dzhz.ui.overlay.previewMenuAnchor
import io.github.dzhz.ui.overlay.rememberPreviewMenu
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val ListDemos: List<Demo> = listOf(
    Demo("grouped-list", "分组列表", "Grouped list", DemoGroup.Lists, full = true) { GroupedListDemo() },
    Demo("section-divider", "分隔线", "Section divider", DemoGroup.Lists) { SectionDividerDemo() },
    Demo("swipe-row", "滑开露出按钮", "Swipe to reveal", DemoGroup.Lists) { SwipeRowDemo() },
    Demo("swipe-action-row", "滑过线就执行", "Swipe to act", DemoGroup.Lists) { SwipeActionRowDemo() },
    Demo("card-pager", "翻页卡片", "Card pager", DemoGroup.Lists) { CardPagerDemo() },
    Demo("selection-bar", "多选操作条", "Selection bar", DemoGroup.Lists, full = true) { SelectionBarDemo() },
    Demo("insight-panel", "生成结果", "Insight panel", DemoGroup.Lists) { InsightPanelDemo() },
    Demo("scroll-helpers", "滚动位置", "Scroll helpers", DemoGroup.Lists, full = true) { ScrollHelpersDemo() },
)

/** 占满整屏的演示：铺底色，让开系统栏，内容从上往下排。 */
@Composable
private fun ListStage(content: @Composable BoxScope.() -> Unit) = Box(
    Modifier.fillMaxSize().background(DzhzTheme.colors.page).windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
    content = content,
)

@Composable
private fun ListCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card), content = content)

private class ListNews(val id: Int, val title: String, val note: String)

@Composable
private fun GroupedListDemo() = ListStage {
    val read = remember { mutableStateListOf(3, 5) }
    val today = tr("今天", "Today")
    val earlier = tr("更早", "Earlier")
    val fresh = listOf(
        ListNews(1, tr("快递已放在门口", "Your parcel is at the door"), tr("快递 · 10:24", "Delivery · 10:24")),
        ListNews(2, tr("周六的徒步改到早上八点集合，记得带雨衣", "Saturday's hike now meets at 8 am. Bring a raincoat"), tr("徒步小组 · 09:10", "Hiking group · 09:10")),
        ListNews(3, tr("本月电费账单", "This month's electricity bill"), tr("账单 · 08:00", "Bills · 08:00")),
    )
    val old = listOf(
        ListNews(4, tr("借的两本书还有三天到期", "Two books are due in three days"), tr("图书馆 · 周二", "Library · Tue")),
        ListNews(5, tr("相册里新加了 24 张照片", "24 photos added to the album"), tr("家庭相册 · 周一", "Family album · Mon")),
    )
    val row: @Composable (ListNews) -> Unit = { news ->
        NewsRow(
            news.title, news.note,
            onClick = { if (news.id !in read) read.add(news.id) },
            unread = news.id !in read,
            onLongClick = { read.remove(news.id) },
        )
    }
    LazyColumn(Modifier.widthIn(max = 560.dp).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        rowGroup(today, fresh, { it.id }) { news, _ -> row(news) }
        rowGroup(earlier, old, { it.id }) { news, _ -> row(news) }
    }
}

private class ListBill(val icon: ImageVector, val name: String, val amount: Int)

@Composable
private fun SectionDividerDemo() = DemoColumn {
    var count by remember { mutableIntStateOf(3) }
    val all = listOf(
        ListBill(Icons.Default.Restaurant, tr("午餐", "Lunch"), 28),
        ListBill(Icons.Default.DirectionsBus, tr("公交", "Bus"), 4),
        ListBill(Icons.Default.LocalCafe, tr("咖啡", "Coffee"), 19),
        ListBill(Icons.Default.ShoppingCart, tr("超市", "Groceries"), 86),
        ListBill(Icons.Default.Movie, tr("电影", "Cinema"), 45),
    )
    val shown = all.take(count)
    ListCard {
        Row(Modifier.height(IntrinsicSize.Min)) {
            BillFigure(tr("笔数", "Entries"), shown.size.toString(), Modifier.weight(1f))
            VerticalSectionDivider(Modifier.padding(vertical = 16.dp))
            BillFigure(tr("合计", "Total"), shown.sumOf { it.amount }.toString(), Modifier.weight(1f))
        }
    }
    ListCard {
        shown.forEachIndexed { i, bill ->
            if (i > 0) SectionDivider()
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Icon(bill.icon, null, Modifier.size(24.dp), tint = DzhzTheme.colors.accent)
                Text(bill.name, Modifier.weight(1f), fontSize = TextSizes.Body)
                Text(bill.amount.toString(), color = DzhzTheme.colors.muted, fontSize = TextSizes.Body)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(tr("少一笔", "Remove one"), { count-- }, Modifier.weight(1f), enabled = count > 1)
        PillButton(tr("加一笔", "Add one"), { count++ }, Modifier.weight(1f), enabled = count < all.size)
    }
}

@Composable
private fun BillFigure(label: String, value: String, modifier: Modifier) =
    Column(modifier.padding(vertical = 16.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        Text(value, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
        Text(label, color = DzhzTheme.colors.muted, fontSize = TextSizes.Note)
    }

@Composable
private fun SwipeRowDemo() = DemoColumn {
    val names = listOf(
        tr("买牛奶和鸡蛋", "Buy milk and eggs"), tr("给阳台的花浇水", "Water the balcony plants"),
        tr("订周末的车票", "Book weekend train tickets"), tr("把相机电池充满", "Charge the camera battery"),
    )
    val todos = remember { mutableStateListOf(0, 1, 2, 3) }
    val pinned = remember { mutableStateListOf(1) }
    val rows = rememberSwipeRowsState()
    val pinIcon = Icons.Default.PushPin
    val deleteIcon = Icons.Default.Delete
    val pinLabel = tr("置顶", "Pin")
    val unpinLabel = tr("取消置顶", "Unpin")
    val deleteLabel = tr("删除", "Delete")
    val error = DzhzTheme.colors.danger
    if (todos.isNotEmpty()) ListCard {
        todos.toList().forEachIndexed { i, id ->
            key(id) {
                val isPinned = id in pinned
                val label = if (isPinned) unpinLabel else pinLabel
                val pin = { if (id in pinned) pinned.remove(id) else pinned.add(id); Unit }
                val delete = { todos.remove(id); Unit }
                val menu = rememberPreviewMenu()
                if (i > 0) SectionDivider(20.dp, 20.dp)
                SwipeRow(
                    listOf(SwipeAction(deleteLabel, deleteIcon, danger = true, run = delete), SwipeAction(label, pinIcon, run = pin)),
                    rows,
                ) {
                    PreviewMenu(menu, containerColor = LayerColors.card) {
                        option(label, icon = pinIcon, onClick = pin)
                        option(deleteLabel, icon = deleteIcon, danger = true, onClick = delete)
                    }
                    Row(
                        Modifier.previewMenuAnchor(menu).appCombinedClickable(onLongClick = menu::open) {}.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Text(names[id], Modifier.weight(1f), fontSize = TextSizes.Body)
                        if (isPinned) Icon(pinIcon, pinLabel, Modifier.size(16.dp), tint = DzhzTheme.colors.accent)
                    }
                }
            }
        }
    }
    ListHint(tr("手指左滑。鼠标用右键打开同样的操作。", "Swipe left with a finger. With a mouse, right-click for the same actions."))
    if (todos.size < names.size) PillButton(tr("全部恢复", "Restore all"), { todos.clear(); todos.addAll(names.indices) })
}

@Composable
private fun ListHint(text: String) =
    Text(text, color = DzhzTheme.colors.muted, fontSize = TextSizes.Small, textAlign = TextAlign.Center)

@Composable
private fun SwipeActionRowDemo() = DemoColumn {
    val mails = listOf(
        tr("酒店预订已确认", "Hotel booking confirmed") to tr("周五入住，两晚", "Check in Friday, two nights"),
        tr("航班时刻有变动", "Your flight time has changed") to tr("改为 14:35 起飞", "Now departing at 14:35"),
        tr("旅行保险单", "Travel insurance policy") to tr("附件里是电子保单", "The policy is attached"),
        tr("行李额度说明", "Baggage allowance") to tr("每人一件托运行李", "One checked bag each"),
    )
    val inbox = remember { mutableStateListOf(0, 1, 2, 3) }
    val read = remember { mutableStateListOf(2) }
    val archive = tr("归档", "Archive")
    val markRead = tr("标为已读", "Mark read")
    val markUnread = tr("标为未读", "Mark unread")
    if (inbox.isNotEmpty()) ListCard {
        inbox.toList().forEach { id ->
            key(id) {
                SwipeActionRow(
                    swipeLeft = SwipeSpec(archive, Icons.Default.Archive, Color(0xFF2E9E5B)) { inbox.remove(id) },
                    swipeRight = SwipeSpec(if (id in read) markUnread else markRead, Icons.Default.MarkEmailRead, Color(0xFF3478F6), removesRow = false) {
                        if (id in read) read.remove(id) else read.add(id)
                    },
                ) {
                    NewsRow(mails[id].first, mails[id].second, onClick = { if (id !in read) read.add(id) }, unread = id !in read)
                }
            }
        }
    }
    ListHint(tr("往左归档，往右切换已读。鼠标停在行上会露出按钮。", "Left archives, right toggles read. Hover with a mouse to show buttons."))
    if (inbox.size < mails.size) PillButton(tr("放回收件箱", "Move back to inbox"), { inbox.clear(); inbox.addAll(mails.indices) })
}

@Composable
private fun CardPagerDemo() = DemoColumn {
    val pages = listOf(
        Triple(Icons.Default.PhotoCamera, tr("拍下票据", "Snap a receipt"), tr("金额和日期会自动填好。", "Amount and date are filled in for you.")),
        Triple(Icons.Default.Map, tr("按地点查看", "Browse by place"), tr("同一趟旅行的花费排在一起。", "Spending from one trip stays together.")),
        Triple(Icons.Default.Share, tr("一起记账", "Share a ledger"), tr("邀请同行的人，各记各的。", "Invite companions and track costs together.")),
    )
    val state = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    CardPager(pages.size, 210.dp, state = state) { index ->
        val (icon, title, text) = pages[index]
        Column(Modifier.padding(horizontal = 28.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(48.dp), tint = DzhzTheme.colors.accent)
            Text(title, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
            Text(text, color = DzhzTheme.colors.muted, fontSize = TextSizes.Small, textAlign = TextAlign.Center)
        }
    }
    PillButton(tr("下一页", "Next"), { scope.launch { state.animateScrollToPage((state.currentPage + 1) % pages.size) } }, Modifier.fillMaxWidth())
}

@Composable
private fun ListNames(vararg names: String) = names.forEachIndexed { i, name ->
    if (i > 0) SectionDivider(20.dp, 20.dp)
    Text(name, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 17.dp), fontSize = TextSizes.Body)
}

private enum class ListPick { Star, Share, Delete }

@Composable
private fun SelectionBarDemo() = ListStage {
    val names = listOf(
        tr("日出", "Sunrise"), tr("码头", "The pier"), tr("午餐", "Lunch"), tr("灯塔", "Lighthouse"),
        tr("合影", "Group photo"), tr("集市", "Market"), tr("晚霞", "Sunset"), tr("夜景", "City lights"),
    )
    val photos = remember { mutableStateListOf(0, 1, 2, 3, 4, 5, 6, 7) }
    val starred = remember { mutableStateListOf(3) }
    val picked = remember { mutableStateListOf<Int>() }
    var selecting by remember { mutableStateOf(false) }
    var shared by remember { mutableIntStateOf(0) }
    fun finish() { selecting = false; picked.clear() }
    fun toggle(id: Int) { if (id in picked) picked.remove(id) else picked.add(id) }
    val some = picked.isNotEmpty()
    AppSelectionBarHost(
        selecting = selecting,
        status = tr("已选 ${picked.size} 张", "${picked.size} selected"),
        actions = listOf(
            SelectionAction(ListPick.Star, tr("收藏", "Star"), Icons.Default.Star, enabled = some),
            SelectionAction(ListPick.Share, tr("分享", "Share"), Icons.Default.Share, enabled = some),
            SelectionAction(ListPick.Delete, tr("删除", "Delete"), Icons.Default.Delete, enabled = some, danger = true),
        ),
        onAction = { action ->
            when (action) {
                ListPick.Star -> starred.addAll(picked.filter { it !in starred })
                ListPick.Share -> shared += picked.size
                ListPick.Delete -> photos.removeAll(picked.toList())
            }
            finish()
        },
        modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = tabContentPadding(PaddingValues(16.dp)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    ListHint(if (shared == 0) tr("长按一张开始多选", "Long-press to start selecting") else tr("分享过 $shared 张", "$shared shared"))
                    PillButton(if (selecting) tr("完成", "Done") else tr("选择", "Select"), { if (selecting) finish() else selecting = true })
                }
            }
            items(photos, key = { it }) { id ->
                Row(
                    Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(LayerColors.card)
                        .appCombinedClickable(onLongClick = { selecting = true; toggle(id) }) { if (selecting) toggle(id) }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    Text(names[id], Modifier.weight(1f), fontSize = TextSizes.Body)
                    if (id in starred) Icon(Icons.Default.Star, tr("已收藏", "Starred"), Modifier.size(18.dp), tint = DzhzTheme.colors.accent)
                    if (selecting) AppCheckbox(id in picked, null)
                }
            }
            if (photos.size < names.size) item {
                PillButton(tr("全部恢复", "Restore all"), { photos.clear(); photos.addAll(names.indices) }, Modifier.fillMaxWidth())
            }
        }
    }
}

private class ListPlace(val title: String, val area: String, val detail: String)

@Composable
private fun InsightPanelDemo() = DemoColumn {
    val places = listOf(
        ListPlace(tr("湿地公园", "Wetland park"), tr("城北 · 40 分钟", "North · 40 min"), tr("木栈道平坦，适合慢慢走。", "Flat boardwalks, good for a slow walk.")),
        ListPlace(tr("旧厂房市集", "Old mill market"), tr("城东 · 25 分钟", "East · 25 min"), tr("周末有手作摊位和咖啡。", "Craft stalls and coffee on weekends.")),
        ListPlace(tr("山顶观景台", "Hilltop lookout"), tr("城西 · 55 分钟", "West · 55 min"), tr("傍晚去，能看到整座城市。", "Go at dusk for a view of the whole city.")),
        ListPlace(tr("河边植物园", "Riverside garden"), tr("城南 · 30 分钟", "South · 30 min"), tr("温室里雨天也能逛。", "The greenhouse works on rainy days too.")),
    )
    val moods = listOf(tr("安静", "Quiet"), tr("户外", "Outdoors"), tr("能吃饭", "Food nearby"))
    val wanted = remember { mutableStateListOf(0, 1) }
    val saved = remember { mutableStateListOf<Int>() }
    var question by remember { mutableStateOf("") }
    var round by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(busy) {
        if (busy) { delay(1800); round++; busy = false }
    }
    val shown = List(3) { (it + round) % places.size }
    InsightPanel(
        title = tr("周末去哪", "Weekend ideas"),
        status = when {
            busy -> tr("正在整理…", "Working on it…")
            round == 0 -> tr("说说想要什么样的一天", "Describe the day you want")
            else -> tr("找到 3 个去处", "3 places found")
        },
        busy = busy,
        onRefresh = if (round > 0) ({ busy = true }) else null,
        controls = {
            InsightContextLine(tr("两个人 · 想要 ", "Two people · "), if (wanted.isEmpty()) tr("都可以", "Open to anything") else wanted.sorted().joinToString(" · ") { moods[it] }) {
                InsightChipFlow {
                    moods.forEachIndexed { i, mood ->
                        AppFilterChip(i in wanted, { if (i in wanted) wanted.remove(i) else wanted.add(i) }, mood, multi = true)
                    }
                }
            }
            InsightComposer(
                question, { question = it }, tr("例如：不想开车", "For example: no driving"), { busy = true }, busy = busy,
                suggestions = listOf(tr("半天能来回", "Half a day"), tr("带着孩子", "With kids")), showSuggestions = round == 0,
            )
        },
        primary = {
            PillButton(tr("全部加入行程", "Add all to trip"), { saved.addAll(shown.filter { it !in saved }) }, icon = Icons.Default.Explore, small = true, primary = true)
        },
        content = if (round == 0) null else ({
            InsightSummary(tr("都在一小时以内，先去最近的那个。", "All within an hour. Start with the closest."))
            InsightList(shown) { index ->
                val place = places[index]
                ListRow(
                    place.title, note = place.detail, noteLines = Int.MAX_VALUE, overline = place.area, marker = DzhzTheme.colors.accent,
                    trailing = { InsightIconAction(Icons.Default.BookmarkBorder, tr("加入行程", "Add to trip"), { saved.add(index) }, done = index in saved) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                )
            }
            InsightTip(tr("周日有雨，户外的安排在周六。", "Rain on Sunday. Plan outdoor stops for Saturday."))
        }),
    )
}

@Composable
private fun ScrollHelpersDemo() = ListStage {
    var newest by remember { mutableIntStateOf(20) }
    var shown by remember { mutableStateOf(true) }
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
            PillButton(tr("顶上插入一条", "Insert on top"), { newest++ }, Modifier.weight(1f), primary = true)
            PillButton(if (shown) tr("离开列表", "Leave list") else tr("回到列表", "Return to list"), { shown = !shown }, Modifier.weight(1f))
        }
        ListHint(tr("停在顶上时新的一条会露出来；往下翻过以后，眼前的位置不动。", "At the top, the new entry appears. Scrolled down, what you are reading stays put."))
        if (shown) JournalList(newest)
    }
}

@Composable
private fun ColumnScope.JournalList(newest: Int) {
    val state = rememberRetainedLazyListState("demo-journal")
    KeepTopOnInsert(state, newest)
    val entries = remember(newest) { (newest downTo 1).toList() }
    var opened by remember { mutableIntStateOf(0) }
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f), state, contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(entries, key = { it }) { number ->
            Column(
                Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(LayerColors.card)
                    .clickable { opened = if (opened == number) 0 else number }.padding(18.dp),
                Arrangement.spacedBy(4.dp),
            ) {
                Text(tr("第 $number 篇日记", "Journal entry $number"), fontSize = TextSizes.Body, fontWeight = FontWeight.Medium)
                if (opened == number) Text(
                    tr("早上沿着河走了一圈，回来煮了咖啡。", "Walked along the river in the morning, then made coffee."),
                    color = DzhzTheme.colors.muted, fontSize = TextSizes.Small,
                )
            }
        }
    }
}

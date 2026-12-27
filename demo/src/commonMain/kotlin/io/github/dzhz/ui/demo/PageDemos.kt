package io.github.dzhz.ui.demo

import io.github.dzhz.ui.lists.ListRow
import io.github.dzhz.ui.controls.Avatar
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.lists.PageList
import androidx.compose.foundation.lazy.items
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.adaptive.AdaptiveCardGrid
import io.github.dzhz.ui.adaptive.AdaptivePanes
import io.github.dzhz.ui.adaptive.AdaptiveTwoColumns
import io.github.dzhz.ui.adaptive.LocalIsWideLayout
import io.github.dzhz.ui.adaptive.TwoPane
import io.github.dzhz.ui.adaptive.fullLineItem
import io.github.dzhz.ui.adaptive.readableWidth
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.feedback.DropRefresh
import io.github.dzhz.ui.glass.GlassSideBar
import io.github.dzhz.ui.glass.GlassSideBarWidth
import io.github.dzhz.ui.glass.GlassTab
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.LocalTabBottomPadding
import io.github.dzhz.ui.glass.LocalTabRoot
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.rememberGlassBarBackdrop
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.glass.rememberReportedLazyGridState
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.glass.tabContentPadding
import io.github.dzhz.ui.glass.toPaddingValues
import io.github.dzhz.ui.lists.ArrowPreference
import io.github.dzhz.ui.lists.PreferenceItem
import io.github.dzhz.ui.lists.SettingsCard
import io.github.dzhz.ui.lists.SmallTitle
import io.github.dzhz.ui.lists.SwitchPreference
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.PageHost
import io.github.dzhz.ui.nav.PageRoute
import io.github.dzhz.ui.nav.RecedingContent
import io.github.dzhz.ui.nav.page
import io.github.dzhz.ui.nav.rememberZoomOrigin
import io.github.dzhz.ui.nav.rootPage
import io.github.dzhz.ui.page.AppTabPager
import io.github.dzhz.ui.page.DockedPageTabs
import io.github.dzhz.ui.page.PageLevelContent
import io.github.dzhz.ui.page.SideDock
import io.github.dzhz.ui.page.SinkingDock
import io.github.dzhz.ui.page.StretchHeader
import io.github.dzhz.ui.page.TabPageHost
import io.github.dzhz.ui.page.rememberDockState
import io.github.dzhz.ui.page.rememberPageLevel
import io.github.dzhz.ui.page.rememberStretchHeaderState
import io.github.dzhz.ui.page.sideDockInsets
import io.github.dzhz.ui.page.stretchesHeader
import io.github.dzhz.ui.page.underPageLevel
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.delay
import io.github.dzhz.ui.nav.pageStackOf

internal val PageDemos: List<Demo> = listOf(
    Demo("page-scaffold", "页面骨架", "Page scaffold", DemoGroup.Page, full = true) { PageScaffoldDemo() },
    Demo("page-list", "页面列表", "Page list", DemoGroup.Page, full = true) { PageListDemo() },
    Demo("page-host", "页面转场", "Page host", DemoGroup.Page, full = true) { PageHostDemo() },
    Demo("sinking-dock", "底栏进出", "Sinking dock", DemoGroup.Page, full = true) { SinkingDockDemo() },
    Demo("side-dock", "侧栏", "Side dock", DemoGroup.Page, full = true) { SideDockDemo() },
    Demo("tab-page-host", "底栏换页", "Tab page host", DemoGroup.Page, full = true) { TabPageHostDemo() },
    Demo("docked-tabs", "顶栏切换条", "Docked tabs", DemoGroup.Page, full = true) { DockedTabsDemo() },
    Demo("stretch-header", "弹性头图", "Stretch header", DemoGroup.Page, full = true) { StretchHeaderDemo() },
    Demo("page-level", "页内二级", "Page level", DemoGroup.Page, full = true) { PageLevelDemo() },
    Demo("adaptive", "宽屏排布", "Adaptive layouts", DemoGroup.Page, full = true) { AdaptiveDemo() },
)

@Composable
private fun PageScaffoldDemo() {
    val bar = rememberGlassTopAppBarScrollBehavior()
    val names = listOf(
        tr("身份证", "Passport"), tr("充电器", "Charger"), tr("雨衣", "Raincoat"), tr("水壶", "Water bottle"), tr("常用药", "Medicine"), tr("相机", "Camera"),
        tr("防晒霜", "Sunscreen"), tr("袜子", "Socks"), tr("手电", "Torch"), tr("零食", "Snacks"), tr("纸巾", "Tissues"), tr("地图", "Map"),
    )
    var packed by remember { mutableStateOf(setOf(0, 1)) }
    var refreshing by remember { mutableStateOf(false) }
    var more by remember { mutableIntStateOf(0) }
    LaunchedEffect(refreshing) {
        if (!refreshing) return@LaunchedEffect
        delay(900)
        more++
        refreshing = false
    }
    val count = names.size + more
    PageScaffold(
        title = tr("行李清单", "Packing list"),
        subtitle = tr("已备好 ${packed.size} / $count", "${packed.size} of $count ready"),
        scrollBehavior = bar,
        actions = {
            GlassToolbarActionButton({ packed = (0 until count).toSet() }) { Icon(Icons.Default.DoneAll, tr("全部备好", "Mark all ready")) }
        },
        bottomBar = {
            Box(Modifier.fillMaxWidth().background(DzhzTheme.colors.page).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                PillButton(tr("清空勾选", "Clear all"), { packed = emptySet() }, Modifier.fillMaxWidth(), primary = true, enabled = packed.isNotEmpty())
            }
        },
    ) { padding ->
        DropRefresh(refreshing, { refreshing = true }, scrollBehavior = bar, topPadding = padding.top) {
            PageList(contentPadding = padding.toPaddingValues()) {
                item {
                    SettingsCard {
                        for (index in 0 until count) SwitchPreference(
                            names.getOrNull(index) ?: tr("新添的 ${index - names.size + 1}", "New item ${index - names.size + 1}"),
                            index in packed,
                            { on -> packed = if (on) packed + index else packed - index },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PageListDemo() {
    val bar = rememberGlassTopAppBarScrollBehavior()
    var added by remember { mutableIntStateOf(0) }
    val people = listOf(tr("林舟", "Lin"), tr("陈屿", "Chen"), tr("苏禾", "Su"), tr("顾言", "Gu"), tr("江晚", "Jiang"), tr("许知", "Xu"))
    val rows = (added + 60 downTo 1).toList()
    PageScaffold(
        title = tr("来信", "Letters"), subtitle = tr("甩快一点看看，停在顶上时再添一封", "Fling it fast, or add one while at the top"), scrollBehavior = bar,
        actions = { GlassToolbarActionButton({ added++ }) { Icon(Glyphs.Add, tr("添一封", "Add one")) } },
    ) { page ->
        PageList(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = page.top + 8.dp, bottom = 24.dp), topKey = rows.first()) {
            items(rows, key = { it }) { n ->
                val who = people[n % people.size]
                SolidCard(Modifier.animateItem().padding(bottom = 10.dp).fillMaxWidth()) {
                    ListRow(who, note = tr("第 $n 封，周末一起去河边走走吗", "Letter $n: a walk by the river this weekend?"), leading = { Avatar(who) })
                }
            }
        }
    }
}

private sealed class AlbumPage(override val id: String) : PageRoute {
    data object Album : AlbumPage("demo-album")
    data class Place(val index: Int) : AlbumPage("demo-album/$index")
    data object Notes : AlbumPage("demo-album/notes")
}

@Composable
private fun PageHostDemo() {
    val stack = remember { pageStackOf(AlbumPage.Album) }
    fun push(to: AlbumPage) {
        ExpandOrigins.onPush(to, aboveRoot = stack.size == 1)
        stack.add(to)
    }
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
    PageHost(stack, ::back) { expand ->
        rootPage<AlbumPage.Album>(stack) { RecedingContent(Modifier.fillMaxSize(), DzhzTheme.colors.page) { AlbumGrid(::push) } }
        page<AlbumPage.Place>(expand(AlbumPage.Place::class)) { route -> PlacePage(DemoPlaces[route.index], ::back) { push(AlbumPage.Notes) } }
        page<AlbumPage.Notes>(expand(AlbumPage.Notes::class)) { NotesPage(::back) }
    }
}

@Composable
private fun AlbumGrid(push: (AlbumPage) -> Unit) {
    val bar = rememberGlassTopAppBarScrollBehavior()
    PageScaffold(tr("旅行相册", "Travel album"), scrollBehavior = bar) { padding ->
        LazyVerticalGrid(
            GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(horizontal = 16.dp), rememberReportedLazyGridState(), padding.toPaddingValues(),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(DemoPlaces.size) { index ->
                val zoom = rememberZoomOrigin(Corners.Card)
                val route = AlbumPage.Place(index)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .then(zoom.modifier)
                        .clip(RoundedCornerShape(Corners.Card))
                        .placePicture(DemoPlaces[index])
                        .clickable { zoom.open(route) { push(route) } }
                        .padding(16.dp),
                    Alignment.BottomStart,
                ) { PlaceName(DemoPlaces[index]) }
            }
        }
    }
}

@Composable
private fun PlacePage(place: DemoPlace, onBack: () -> Unit, openNotes: () -> Unit) {
    val bar = rememberGlassTopAppBarScrollBehavior()
    PageScaffold(tr(place.zh, place.en), onBack = onBack, scrollBehavior = bar) { padding ->
        LazyColumn(Modifier.fillMaxSize(), rememberReportedLazyListState(), padding.toPaddingValues()) {
            item { Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(230.dp).clip(RoundedCornerShape(Corners.Card)).placePicture(place)) }
            item {
                Text(
                    tr("从左往右滑，或点左上角返回，页面会缩回原来那张卡片。", "Swipe right or tap the back button and the page shrinks into the card it came from."),
                    Modifier.padding(horizontal = 24.dp, vertical = 20.dp), color = DzhzTheme.colors.muted,
                )
            }
            item {
                val zoom = rememberZoomOrigin(ContinuousCapsule, fill = DzhzTheme.colors.accent)
                PillButton(
                    tr("查看备注", "Open notes"), { zoom.open(AlbumPage.Notes, open = openNotes) },
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().then(zoom.modifier), primary = true,
                )
            }
        }
    }
}

@Composable
private fun NotesPage(onBack: () -> Unit) = PageScaffold(tr("备注", "Notes"), onBack = onBack) { padding ->
    Column(Modifier.fillMaxSize().padding(padding.toPaddingValues()).padding(top = 8.dp)) {
        SettingsCard {
            PreferenceItem(tr("集合时间", "Meet at"), value = "08:30")
            PreferenceItem(tr("住宿", "Stay"), value = tr("湖边小屋", "Lake cabin"))
            PreferenceItem(tr("人数", "People"), value = "4")
        }
    }
}

@Composable
private fun SinkingDockDemo() {
    var selected by remember { mutableIntStateOf(0) }
    var away by remember { mutableStateOf(false) }
    val dock = rememberDockState()
    val source = rememberGlassBarBackdrop()
    val surface = DzhzTheme.colors.page
    Box(Modifier.fillMaxSize()) {
        Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) {
            PlaceFeed(PaddingValues(top = 60.dp, bottom = DemoBarRoom), from = selected)
        }
        PillButton(
            if (away) tr("叫回底栏", "Bring it back") else tr("收起底栏", "Send it away"),
            { away = !away }, Modifier.align(Alignment.Center), primary = true,
        )
        SinkingDock(
            away, Modifier.align(Alignment.BottomCenter), dock,
            perch = {
                Text(
                    tr("今天 3 处", "3 stops today"),
                    Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 8.dp)
                        .graphicsLayer { alpha = (1f - dock.sunk).coerceIn(0f, 1f) }
                        .clip(CircleShape)
                        .background(DzhzTheme.colors.accent)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    color = DzhzTheme.colors.onAccent, fontSize = TextSizes.Note,
                )
            },
        ) { DemoBottomBar(source, selected, { selected = it }) }
    }
}

@Composable
private fun SideDockDemo() {
    var selected by remember { mutableIntStateOf(0) }
    var right by remember { mutableStateOf(false) }
    var away by remember { mutableStateOf(false) }
    val source = rememberGlassPageBackdrop()
    Box(Modifier.fillMaxSize()) {
        // 背景铺到侧栏底下，只有正文让开
        Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().placePicture(DemoPlaces[selected])) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(sideDockInsets(right, GlassSideBarWidth))) {
                Text(
                    tr(DemoTabs[selected].zh, DemoTabs[selected].en), Modifier.padding(start = 24.dp, top = 20.dp, bottom = 12.dp),
                    color = Color.White, style = DzhzTheme.type.large,
                )
                SettingsCard {
                    SwitchPreference(tr("停在右侧", "Dock on the right"), right, { right = it })
                    SwitchPreference(tr("收起侧栏", "Hide the bar"), away, { away = it })
                }
            }
        }
        SideDock(away, right) {
            GlassSideBar(
                tabs = DemoTabs.mapIndexed { index, tab -> GlassTab(index) { on -> DemoTabFace(tab, on) } },
                selectedIndex = selected,
                onTabSelected = { selected = it },
                pageBackdrop = source,
            )
        }
    }
}

@Composable
private fun TabPageHostDemo() {
    var selected by remember { mutableIntStateOf(0) }
    val source = rememberGlassBarBackdrop()
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalTabRoot provides true, LocalTabBottomPadding provides DemoBarRoom) {
            TabPageHost(DemoTabs.size, selected, { selected = it }, source?.recordInto(Modifier) ?: Modifier) { index -> TabPage(index) }
        }
        DemoBottomBar(source, selected, { selected = it }, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun TabPage(index: Int) {
    val tab = DemoTabs[index]
    val bar = rememberGlassTopAppBarScrollBehavior()
    var visits by remember { mutableIntStateOf(0) }
    PageScaffold(tr(tab.zh, tab.en), scrollBehavior = bar) { padding ->
        LazyColumn(Modifier.fillMaxSize(), rememberReportedLazyListState(), tabContentPadding(padding.toPaddingValues()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingsCard {
                    PreferenceItem(tr("点一下加一", "Tap to add one"), summary = tr("换页再回来，数字和滚动位置都还在。", "The count and scroll position survive switching tabs."), value = "$visits", onClick = { visits++ })
                }
            }
            items(8) { row ->
                val place = DemoPlaces[(row + index) % DemoPlaces.size]
                Box(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(130.dp).clip(RoundedCornerShape(Corners.Card)).placePicture(place).padding(16.dp),
                    Alignment.BottomStart,
                ) { PlaceName(place) }
            }
        }
    }
}

@Composable
private fun DockedTabsDemo() {
    var tab by remember { mutableIntStateOf(0) }
    val bar = rememberGlassTopAppBarScrollBehavior()
    val tabs = listOf(tr("待付", "Due"), tr("已付", "Paid"), tr("全部", "All"))
    PageScaffold(
        tr("账单", "Bills"),
        scrollBehavior = bar,
        bottomContent = { DockedPageTabs(tabs, tab, { tab = it }, Modifier.padding(bottom = 8.dp)) },
    ) { padding ->
        AppTabPager(tabs.size, tab, { tab = it }, Modifier.fillMaxSize()) { page -> BillList(page, padding.toPaddingValues()) }
    }
}

/** 0 = 待付，1 = 已付，2 = 全部。 */
@Composable
private fun BillList(kind: Int, padding: PaddingValues) {
    val names = listOf(tr("水费", "Water"), tr("电费", "Electricity"), tr("燃气", "Gas"), tr("宽带", "Internet"), tr("话费", "Phone"), tr("物业", "Building"), tr("停车", "Parking"))
    val rows = List(24) { it }.filter { kind == 2 || it % 2 == kind }
    LazyColumn(Modifier.fillMaxSize(), rememberReportedLazyListState(), padding) {
        item {
            SettingsCard {
                for (row in rows) PreferenceItem(
                    names[row % names.size],
                    summary = tr("${12 - row / 2} 月", "Month ${12 - row / 2}"),
                    value = "¥${36 + row * 17 % 90}.${10 + row * 7 % 80}",
                )
            }
        }
        item { Box(Modifier.navigationBarsPadding().height(12.dp)) }
    }
}

@Composable
private fun StretchHeaderDemo() {
    val list = rememberLazyListState()
    val header = rememberStretchHeaderState(list)
    val place = DemoPlaces[0]
    var barPx by remember { mutableFloatStateOf(0f) }
    val surface = DzhzTheme.colors.page
    Box(Modifier.fillMaxSize().background(surface)) {
        LazyColumn(Modifier.fillMaxSize().stretchesHeader(header), list) {
            item {
                StretchHeader(
                    header, 280.dp,
                    overlay = {
                        Column(Modifier.align(Alignment.BottomStart).padding(24.dp)) {
                            Text(tr(place.zh, place.en), color = Color.White, fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
                            Text(tr("往下拉，图会变高；往上滑，图走得慢一些。", "Pull down to stretch the picture. Scroll up and it lags behind."), color = Color.White, fontSize = TextSizes.Small)
                        }
                    },
                ) { Box(Modifier.fillMaxSize().placePicture(place)) }
            }
            item { SmallTitle(tr("行程", "Schedule"), Modifier.padding(top = 12.dp)) }
            item {
                SettingsCard {
                    for (hour in 8..21) PreferenceItem("$hour:00", summary = tr(DemoPlaces[hour % DemoPlaces.size].zh, DemoPlaces[hour % DemoPlaces.size].en))
                }
            }
            item { Box(Modifier.navigationBarsPadding().height(20.dp)) }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { barPx = it.height.toFloat() }
                .graphicsLayer { alpha = header.titleProgress(barPx) }
                .background(surface)
                .statusBarsPadding()
                .height(56.dp),
            Alignment.Center,
        ) { Text(tr(place.zh, place.en), fontSize = TextSizes.Title, fontWeight = FontWeight.Medium) }
    }
}

@Composable
private fun PageLevelDemo() {
    val groups = listOf(tr("通知", "Notifications"), tr("显示", "Display"), tr("存储", "Storage"))
    var open by remember { mutableStateOf(false) }
    var which by remember { mutableIntStateOf(0) }
    var on by remember { mutableStateOf(setOf(0, 4)) }
    val level = rememberPageLevel(open)
    Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page)) {
        Box(Modifier.fillMaxSize().underPageLevel(level)) {
            PageScaffold(tr("设置", "Settings"), scrollBehavior = rememberGlassTopAppBarScrollBehavior()) { padding ->
                Column(Modifier.fillMaxSize().padding(padding.toPaddingValues())) {
                    SettingsCard {
                        groups.forEachIndexed { index, name -> ArrowPreference(name, { which = index; open = true }, summary = tr("已开 ${(0..2).count { index * 3 + it in on }} 项", "${(0..2).count { index * 3 + it in on }} on")) }
                    }
                }
            }
        }
        PageLevelContent(level, { open = false }) {
            PageScaffold(groups[which], onBack = { open = false }) { padding ->
                Column(Modifier.fillMaxSize().padding(padding.toPaddingValues())) {
                    SettingsCard {
                        for (row in 0..2) {
                            val id = which * 3 + row
                            SwitchPreference(tr("选项 ${row + 1}", "Option ${row + 1}"), id in on, { checked -> on = if (checked) on + id else on - id })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveDemo() {
    var wide by remember { mutableStateOf(true) }
    var kind by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(DzhzTheme.colors.page).windowInsetsPadding(WindowInsets.safeDrawing), Arrangement.spacedBy(12.dp)) {
        AppSegmentedTabs(listOf(tr("窄屏", "Narrow"), tr("宽屏", "Wide")), if (wide) 1 else 0, { wide = it == 1 }, Modifier.padding(top = 12.dp))
        AppSegmentedTabs(listOf(tr("分栏", "Panes"), tr("卡片流", "Cards"), tr("两列", "Columns"), tr("限宽", "Text")), kind, { kind = it })
        CompositionLocalProvider(LocalIsWideLayout provides wide) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (kind) {
                    0 -> PanesSample()
                    1 -> CardsSample()
                    2 -> ColumnsSample()
                    else -> ReadableSample()
                }
            }
        }
    }
}

@Composable
private fun PanesSample() {
    var picked by remember { mutableStateOf<Int?>(0) }
    AdaptivePanes(paneWidth = 220.dp, minMainWidth = 220.dp, modifier = Modifier.fillMaxSize()) { twoPane ->
        val shown = picked
        if (!twoPane && shown != null) PlaceDetail(DemoPlaces[shown]) { picked = null }
        else TwoPane(
            twoPane,
            list = {
                Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState())) {
                    SettingsCard { DemoPlaces.forEachIndexed { index, place -> ArrowPreference(tr(place.zh, place.en), { picked = index }) } }
                }
            },
            detail = { PlaceDetail(DemoPlaces[shown ?: 0], null) },
            listWidth = 220.dp,
        )
    }
}

@Composable
private fun PlaceDetail(place: DemoPlace, onBack: (() -> Unit)?) = Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(12.dp)) {
    Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(Corners.Card)).placePicture(place))
    Text(tr(place.zh, place.en), style = DzhzTheme.type.large)
    if (onBack != null) PillButton(tr("回到列表", "Back to the list"), onBack, Modifier.fillMaxWidth())
}

@Composable
private fun CardsSample() = AdaptiveCardGrid(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp), minColumnWidth = 180.dp) {
    fullLineItem { Text(tr("这一行横跨所有列", "This line spans every column"), color = DzhzTheme.colors.muted, fontSize = TextSizes.Small) }
    items(12) { index ->
        val place = DemoPlaces[index % DemoPlaces.size]
        Box(
            Modifier.fillMaxWidth().height((110 + index * 37 % 90).dp).clip(RoundedCornerShape(Corners.Card)).placePicture(place).padding(16.dp),
            Alignment.BottomStart,
        ) { PlaceName(place) }
    }
}

@Composable
private fun ColumnsSample() = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    AdaptiveTwoColumns(
        first = { SettingsCard { for (index in 0..3) PreferenceItem(tr(DemoPlaces[index].zh, DemoPlaces[index].en), value = tr(DemoPlaces[index].dayZh, DemoPlaces[index].dayEn)) } },
        second = {
            SettingsCard {
                PreferenceItem(tr("门票", "Tickets"), value = "¥240")
                PreferenceItem(tr("交通", "Transport"), value = "¥86")
            }
        },
        spacing = 0.dp,
        verticalSpacing = 8.dp,
        minColumnWidth = 220.dp,
    )
}

@Composable
private fun ReadableSample() = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).readableWidth(380.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(14.dp)) {
    repeat(4) {
        Text(tr(
            "早上沿湖走一圈，雾还没散。中午在码头边吃饭，下午坐船去对岸，看完日落再回来。一行字太长时，眼睛很难找到下一行的开头，宽屏上把正文限住并居中就好读得多。",
            "Walk around the lake before the mist clears, eat by the pier at noon, then take the boat across and come back after sunset. When a line runs too long it is hard to find where the next one starts, so on wide screens the text is capped and centered.",
        ))
    }
}

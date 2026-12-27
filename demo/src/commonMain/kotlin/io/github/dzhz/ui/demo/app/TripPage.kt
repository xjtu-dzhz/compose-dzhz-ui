package io.github.dzhz.ui.demo.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import io.github.dzhz.ui.controls.BackButton
import io.github.dzhz.ui.controls.ChoiceTile
import io.github.dzhz.ui.controls.LikeButton
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.demo.DemoPlaces
import io.github.dzhz.ui.demo.DemoPlace
import io.github.dzhz.ui.demo.placePicture
import io.github.dzhz.ui.demo.tr
import io.github.dzhz.ui.glass.LocalTabBottomPadding
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.menu.Menu
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.glass.rememberReportedLazyGridState
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.glass.tabContentPadding
import io.github.dzhz.ui.glass.toPaddingValues
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.lists.AgendaRow
import io.github.dzhz.ui.lists.StatItem
import io.github.dzhz.ui.lists.StatTiles
import io.github.dzhz.ui.lists.SwipeAction
import io.github.dzhz.ui.lists.SwipeRow
import io.github.dzhz.ui.lists.rememberSwipeRowsState
import io.github.dzhz.ui.nav.page
import io.github.dzhz.ui.nav.rememberHeaderZoomOrigin
import io.github.dzhz.ui.overlay.BannerHost
import io.github.dzhz.ui.overlay.BannerState
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.page.AppTabPager
import io.github.dzhz.ui.page.DockedPageTabs
import io.github.dzhz.ui.page.StretchHeader
import io.github.dzhz.ui.page.rememberStretchHeaderState
import io.github.dzhz.ui.page.stretchesHeader
import io.github.dzhz.ui.schedule.WeekDay
import io.github.dzhz.ui.schedule.WeekGrid
import io.github.dzhz.ui.schedule.WeekItem
import io.github.dzhz.ui.schedule.WeekItemMenu
import io.github.dzhz.ui.schedule.WeekRow
import io.github.dzhz.ui.schedule.WeekSpan
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.TextSizes
/** 行程：一周的格子、要带的东西、去过的地方，在顶栏下沿切换。 */
@Composable
internal fun TripPage(push: (ShowRoute) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val bar = rememberGlassTopAppBarScrollBehavior()
    val tabs = listOf(tr("这周", "Week"), tr("行李", "Packing"), tr("相册", "Album"))
    PageScaffold(tr("行程", "Trip"), scrollBehavior = bar, bottomContent = { DockedPageTabs(tabs, tab, { tab = it }, Modifier.padding(bottom = 8.dp)) }) { padding ->
        AppTabPager(tabs.size, tab, { tab = it }, Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> WeekPart(padding.toPaddingValues())
                1 -> PackingPart(padding.toPaddingValues())
                else -> AlbumPart(padding.toPaddingValues(), push)
            }
        }
    }
}

@Composable
private fun WeekPart(padding: PaddingValues) {
    val names = listOf(tr("一", "Mon"), tr("二", "Tue"), tr("三", "Wed"), tr("四", "Thu"), tr("五", "Fri"), tr("六", "Sat"), tr("日", "Sun"))
    val days = names.mapIndexed { i, name -> WeekDay(name, "6/${8 + i}", special = i > 3) }
    fun at(h: Int, m: Int = 0) = h * 60 + m
    val rows = remember { listOf(8 to 0, 9 to 0, 10 to 10, 11 to 10, 14 to 0, 15 to 0, 16 to 10, 17 to 10, 19 to 0, 20 to 0).mapIndexed { i, (h, m) -> WeekRow("${i + 1}", at(h, m), at(h, m) + 50, optional = i > 7) } }
    var picked by remember { mutableStateOf<WeekItem?>(null) }
    val items = listOf(
        WeekItem("paint", 0, at(8), at(9, 50), tr("水彩", "Watercolour"), Brights.Rose, tr("东楼 201", "East 201")),
        WeekItem("swim", 1, at(10, 10), at(12), tr("游泳", "Swimming"), Brights.Blue, tr("泳馆", "Pool")),
        WeekItem("cook", 1, at(11, 10), at(12), tr("烘焙", "Baking"), Brights.Amber, tr("厨房", "Kitchen")),
        WeekItem("piano", 2, at(14), at(15, 50), tr("钢琴", "Piano"), Brights.Violet, tr("琴房 6", "Room 6")),
        WeekItem("ferry", 4, at(9), at(10, 50), tr("坐船", "Ferry"), Brights.Teal, tr("二号码头", "Pier 2")),
        WeekItem("tower", 5, at(14), at(15, 50), tr("灯塔", "Lighthouse"), Brights.Amber, tr("往东 4 公里", "4 km east")),
        WeekItem("sunset", 6, at(17, 10), at(18), tr("日落", "Sunset"), Brights.Rose, tr("沙滩", "Beach")),
    )
    WeekGrid(
        days, rows, items, { picked = it }, today = 4, now = at(9, 30), spans = listOf(WeekSpan(tr("海边", "Seaside"), 4, 6, Brights.Teal)),
        topPadding = padding.calculateTopPadding(), bottomPadding = padding.calculateBottomPadding() + LocalTabBottomPadding.current,
        menu = { item -> WeekItemMenu({ Text(item.title, Modifier.padding(20.dp), style = DzhzTheme.type.title) }) { open -> option("${item.title}  ${item.note}", onClick = open) } },
    )
    RoundDialog(picked, { picked = null }, title = { it.title }, summary = { it.note }) { DialogButtons(tr("好", "OK"), { picked = null }) }
}

@Composable
private fun PackingPart(padding: PaddingValues) {
    val names = listOf(tr("身份证", "Passport"), tr("充电器", "Charger"), tr("雨衣", "Raincoat"), tr("水壶", "Water bottle"), tr("常用药", "Medicine"), tr("相机", "Camera"), tr("防晒霜", "Sunscreen"), tr("手电", "Torch"))
    var left by rememberSaveable { mutableStateOf(names.indices.toList()) }
    var packed by rememberSaveable { mutableStateOf(setOf(0, 1)) }
    val rows = rememberSwipeRowsState()
    val banner = remember { BannerState() }
    val removed = tr("拿掉了", "Removed")
    val undo = tr("撤销", "Undo")
    val drop = tr("不带了", "Leave it")
    LazyColumn(Modifier.fillMaxSize(), rememberReportedLazyListState(), tabContentPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            StatTiles(
                listOf(StatItem(tr("要带", "To pack"), "${left.size}"), StatItem(tr("备好了", "Ready"), "${left.count { it in packed }}"), StatItem(tr("还差", "Missing"), "${left.count { it !in packed }}")),
                Modifier.padding(horizontal = 16.dp),
            )
        }
        items(left, key = { it }) { index ->
            Box(Modifier.animateItem().padding(horizontal = 16.dp).clip(ContinuousRoundedShape(Corners.Menu))) {
                SwipeRow(listOf(SwipeAction(drop, SoftIcons.Trash.outline, danger = true) {
                    val before = left
                    left = left - index
                    banner.undoable("$removed ${names[index]}", undo) { left = before }
                }), rows) { ChoiceTile(names[index], index in packed, multiple = true, { packed = if (index in packed) packed - index else packed + index }) }
            }
        }
        item { Text(tr("往左滑可以拿掉一样", "Swipe left to drop an item"), Modifier.fillMaxWidth().padding(8.dp), DzhzTheme.colors.muted, style = DzhzTheme.type.note, textAlign = TextAlign.Center) }
    }
    BannerHost(banner)
}

@Composable
private fun AlbumPart(padding: PaddingValues, push: (ShowRoute) -> Unit) = LazyVerticalGrid(
    GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), rememberReportedLazyGridState(),
    tabContentPadding(PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())),
    verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    items(DemoPlaces.size) { index ->
        val shape = ContinuousRoundedShape(Corners.Card)
        val place = DemoPlaces[index]
        val zoom = rememberHeaderZoomOrigin(shape, PlaceHeaderHeight) { modifier, progress ->
            Box(modifier.placePicture(place), Alignment.BottomStart) { PlaceLabel(place, progress) }
        }
        val to = ShowRoute.Place(index)
        Box(
            Modifier.fillMaxWidth().height(180.dp).then(zoom.modifier).clip(shape).placePicture(place)
                .clickable(remember { MutableInteractionSource() }, appSinkFeedback(), role = Role.Button) { zoom.open(to) { push(to) } },
            Alignment.BottomStart,
        ) { PlaceLabel(place, 0f) }
    }
}

private val PlaceHeaderHeight = 320.dp

@Composable
private fun PlaceLabel(place: DemoPlace, progress: Float, modifier: Modifier = Modifier) {
    val type = DzhzTheme.type
    Column(modifier.padding(lerp(16.dp, 24.dp, progress))) {
        Text(
            tr(place.zh, place.en), color = Color.White, maxLines = 1,
            style = androidx.compose.ui.text.lerp(
                type.body.copy(fontSize = TextSizes.Body, fontWeight = FontWeight.SemiBold),
                type.large.copy(fontWeight = FontWeight.Bold), progress,
            ),
        )
        Text(
            tr(place.dayZh, place.dayEn), color = Color.White.copy(alpha = 0.8f + 0.2f * progress), maxLines = 1,
            style = androidx.compose.ui.text.lerp(type.body.copy(fontSize = TextSizes.Note), type.small, progress),
        )
    }
}

/** 一处地方：往下拉头图会变高，往上滑它慢半拍。 */
@Composable
internal fun PlacePage(index: Int, onBack: () -> Unit) {
    val place = DemoPlaces[index]
    val list = rememberLazyListState()
    val header = rememberStretchHeaderState(list)
    var liked by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page)) {
        LazyColumn(Modifier.fillMaxSize().stretchesHeader(header), list) {
            item {
                StretchHeader(header, PlaceHeaderHeight, overlay = {
                    PlaceLabel(place, 1f, Modifier.align(Alignment.BottomStart))
                }) { Box(Modifier.fillMaxSize().placePicture(place)) }
            }
            item {
                Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
                    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 8.dp)) {
                        for ((i, hour) in listOf(8, 11, 15, 18).withIndex()) AgendaRow(
                            listOf(tr("出发", "Set off"), tr("歇脚", "Rest"), tr("拍照", "Photos"), tr("看日落", "Sunset"))[i], "$hour:00", Brights.all[i], past = i == 0, progress = if (i == 1) 0.4f else null,
                        )
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(tr("想再去一次", "Would go again"), color = DzhzTheme.colors.muted)
                        LikeButton(liked, 12 + if (liked) 1 else 0, { liked = !liked })
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(24.dp)) }
        }
        BackButton(onBack, Modifier.statusBarsPadding().padding(4.dp))
    }
}

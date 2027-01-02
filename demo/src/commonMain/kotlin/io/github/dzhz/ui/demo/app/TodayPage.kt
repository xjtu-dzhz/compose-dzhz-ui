package io.github.dzhz.ui.demo.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.board.BOARD_BAR_HEIGHT
import io.github.dzhz.ui.board.BoardCodec
import io.github.dzhz.ui.board.BoardLook
import io.github.dzhz.ui.board.BoardScaffold
import io.github.dzhz.ui.board.BoardTopBar
import io.github.dzhz.ui.board.CardFace
import io.github.dzhz.ui.board.rememberBoard
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.IconTile
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.demo.DuskHero
import io.github.dzhz.ui.demo.HillsHero
import io.github.dzhz.ui.demo.prepareDemoCatalog
import io.github.dzhz.ui.demo.firstLayout
import io.github.dzhz.ui.demo.lifeFace
import io.github.dzhz.ui.demo.lifeFaces
import io.github.dzhz.ui.demo.tr
import io.github.dzhz.ui.feedback.DropRefresh
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.head.HeadCard
import io.github.dzhz.ui.head.HeadContent
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.HeadLead
import io.github.dzhz.ui.head.HeadLine
import io.github.dzhz.ui.head.rememberHead
import io.github.dzhz.ui.lists.CoverCard
import io.github.dzhz.ui.lists.Legend
import io.github.dzhz.ui.lists.LegendItem
import io.github.dzhz.ui.lists.ListRow
import io.github.dzhz.ui.lists.SwitchPreference
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.media.ChartPoint
import io.github.dzhz.ui.media.RingChart
import io.github.dzhz.ui.media.RingPart
import io.github.dzhz.ui.media.TouchChart
import io.github.dzhz.ui.nav.ExperimentalOpeningCardScrollApi
import io.github.dzhz.ui.nav.openingCardScroll
import io.github.dzhz.ui.overlay.AppDropdownMenu
import io.github.dzhz.ui.overlay.BannerHost
import io.github.dzhz.ui.overlay.BannerState
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.page.VisiblePageEffect
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.Editorial
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 头图能选的几样，「我的」里换。 */
internal val ShowHeads: List<HeadImage> = listOf(HeadImage.Skin(DuskHero), HeadImage.Skin(HillsHero), HeadImage.Solid(Color(0xFF2F6BFF)), HeadImage.None)

// 先让首屏完成布局、绘制和最初的触摸分派，空闲后才订阅页面可见性。
@Composable
internal fun PrepareDemoCatalog(
    busy: () -> Boolean,
    headerY: () -> Float?,
    worker: CoroutineDispatcher = Dispatchers.Default,
    prepare: suspend () -> Unit = { prepareDemoCatalog() },
) {
    var started by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    if (ready) return
    if (!started) {
        LaunchedEffect(Unit) {
            repeat(3) { withFrameNanos {} }
            delay(90)
            started = true
        }
        return
    }
    if (busy()) return
    VisiblePageEffect(pauseWhileSettling = true) {
        // 滚到边缘后 ScrollState 已经停下，外层可能仍在回弹。只在空闲检查时读取实际位置。
        var previous = headerY()
        while (true) {
            delay(90)
            val current = headerY()
            if (current != null && current == previous) break
            previous = current
        }
        withContext(worker) { prepare() }
        ready = true
    }
}

/** 首页：头图上压着一张大卡，下面一片能挪、能改大小的卡片，点开从那张卡放大。 */
@Composable
internal fun TodayPage(look: ShowLook, side: PaddingValues, bottom: Dp, onEditing: (Boolean) -> Unit, push: (ShowRoute) -> Unit) {
    val titles = listOf(tr("今天", "Today"), tr("出行与开销", "Out and about"), tr("家里", "Home"))
    val first = remember(titles) { firstLayout(titles) }
    var saved by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val board = rememberBoard(remember(saved, first) { BoardCodec.decode(saved) ?: first }, onSave = { saved = BoardCodec.encode(it) }, scroll = scroll)
    LaunchedEffect(board.editShown) { onEditing(board.editShown) }
    val page = rememberGlassPageBackdrop()
    val cards = remember { BoardLook() }
    val head = rememberHead(scroll, ShowHeads[look.head], page = cards)
    val scope = rememberCoroutineScope()
    val banner = remember { BannerState() }
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val fold = with(LocalDensity.current) { 72.dp.toPx() }

    var done by rememberSaveable { mutableStateOf(setOf("rent")) }
    var cups by rememberSaveable { mutableIntStateOf(3) }
    var stop by rememberSaveable { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var header by remember { mutableStateOf<LayoutCoordinates?>(null) }
    PrepareDemoCatalog(
        busy = { scroll.isScrollInProgress || board.editing.on || refreshing },
        headerY = { header?.takeIf { it.isAttached }?.positionInRoot()?.y },
    )
    LaunchedEffect(refreshing) { if (refreshing) { delay(1200); refreshing = false } }
    val faces = lifeFaces(
        done, cups,
        onToggle = { done = if (it in done) done - it else done + it },
        onDrink = { cups = cups % 8 + 1 },
        onOpen = { push(ShowRoute.Face(it)) },
    )
    val keepOne = tr("每样至少留一张", "Keep at least one of each card")
    BoardScaffold(
        board, faces, cards, topInset = status + BOARD_BAR_HEIGHT, sideInsets = side, page = page,
        background = { Box(Modifier.matchParentSize().background(DzhzTheme.colors.page)) },
        pull = { content -> DropRefresh(refreshing, { refreshing = true }, topPadding = status, color = head.ink, content = content) },
        head = head,
        headContent = { width ->
            HeadContent(head, width, Modifier.onGloballyPositioned { header = it }.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(status + BOARD_BAR_HEIGHT))
                Text(tr("早上好", "Good morning"), Modifier.padding(start = 4.dp), style = Editorial.masthead, color = head.ink)
                Text(tr("出发去海边的第二天", "Day two at the seaside"), Modifier.padding(start = 4.dp, top = 4.dp), style = DzhzTheme.type.small, color = head.muted)
                Spacer(Modifier.height(20.dp))
                HeadCard(head) {
                    val stops = listOf(
                        Triple("9:40", tr("去灯塔的船", "Ferry to the lighthouse"), tr("还有 25 分钟", "in 25 min")),
                        Triple("12:30", tr("码头边吃饭", "Lunch by the pier"), tr("还有 3 小时", "in 3 h")),
                        Triple("18:05", tr("看日落", "Watch the sunset"), tr("还有 9 小时", "in 9 h")),
                    )
                    val (time, title, eta) = stops[stop]
                    HeadLead(head, title, { stop = (stop + 1) % stops.size }, time = time, detail = tr("点一下看下一站", "Tap for the next stop"), detailIcon = SoftIcons.Pin.outline, eta = eta)
                    HeadLine(head, tr("下午有阵雨，带伞", "Showers this afternoon, take an umbrella"), urgent = true)
                }
            }
        },
        tail = { Spacer(Modifier.height(bottom + 20.dp)) },
        bar = {
            Box(Modifier.padding(side)) {
                BoardTopBar(
                    progress = { (scroll.value / fold).coerceIn(0f, 1f) }, topInset = status, pageBackdrop = page,
                    onTapCollapsed = { scope.launch { scroll.animateScrollTo(0) } },
                    actions = { GlassToolbarActionButton({ board.startEditing() }) { Icon(SoftIcons.Grip.outline, tr("整理卡片", "Arrange cards"), Modifier.size(22.dp)) } },
                    editing = board.editShown, onHomeSettings = { board.update { first } }, onSaveEdit = board::saveAndQuitEdit,
                )
            }
        },
        addMenu = { group ->
            AppDropdownMenu(board.editing.addTo?.id == group.id, { board.editing.addTo = null }) {
                for (face in faces.values) option(face.title, icon = face.icon) { board.update { it.addTile(group.id, face.key, it.nextTileId(group.id, face.key)) } }
            }
        },
        onLastTile = { banner.show(keepOne) },
    )
    BannerHost(banner)
}

internal val LocalDetailStaged = staticCompositionLocalOf { false }
internal val LocalDetailAsyncDelayMs = staticCompositionLocalOf { 0 }

/** 详情页首帧分阶段构建独立开关：首帧先画摘要，重图表/列表延后至后续 1-2 帧。 */
@Composable
fun WithDetailStaged(enabled: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDetailStaged provides enabled, content = content)
}

/** 测试用：模拟异步详情内容延迟（默认 0 ms 不启用），验证开合动画不被异步数据阻塞。 */
@Composable
fun WithDetailAsyncDelay(delayMs: Int, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDetailAsyncDelayMs provides delayMs.coerceAtLeast(0), content = content)
}

/** 从卡片放大出来的小页：上面是那一句，下面按内容各不相同。 */
@OptIn(ExperimentalOpeningCardScrollApi::class)
@Composable
internal fun FacePage(key: String, onBack: () -> Unit) {
    val face = lifeFace(key)
    var showing by rememberSaveable(key) { mutableIntStateOf(-1) }
    val tint = face.colors.tint(LocalIsDarkTheme.current)
    val bar = rememberGlassTopAppBarScrollBehavior()
    val staged = LocalDetailStaged.current && !LocalReducedEffects.current
    val asyncDelayMs = LocalDetailAsyncDelayMs.current
    var bodyReady by remember(key, staged) { mutableStateOf(!staged) }
    var asyncContentReady by remember(key, asyncDelayMs) { mutableStateOf(asyncDelayMs <= 0) }
    if (asyncDelayMs > 0 && !asyncContentReady) {
        LaunchedEffect(key, asyncDelayMs) {
            delay(asyncDelayMs.toLong())
            asyncContentReady = true
        }
    }
    val contentReady = bodyReady && asyncContentReady
    PageScaffold(face.title, onBack = onBack, scrollBehavior = bar) { padding ->
        val list = rememberReportedLazyListState()
        val edge = rememberOverscrollEffect()
        if (staged && !bodyReady) {
            LaunchedEffect(key, list) {
                // 延后 5 帧避开 UP1 Flush 3/4 首帧高峰，同时仍远早于展开落稳。
                repeat(5) {
                    if (list.isScrollInProgress) {
                        bodyReady = true
                        return@LaunchedEffect
                    }
                    withFrameNanos { }
                }
                bodyReady = true
            }
        }
        val body = Modifier.fillMaxSize()
        // 摘要和封面列表可以起滑，图表和滑杆仍用原有的手势判定。
        val scroll = if (showing >= 0) body else body.openingCardScroll(ShowRoute.Face(key), list, edge) { index ->
            index == 0 || key == "movie" || key == "book"
        }
        LazyColumn(
            scroll,
            list, PaddingValues(start = 16.dp, end = 16.dp, top = padding.top + 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            overscrollEffect = edge,
        ) {
            item {
                if (key == "weather") WeatherSummary(face, tint)
                else FaceSummary(face, tint)
            }
            if (!contentReady) {
                val placeholderHeight = when (key) {
                    "bill" -> 320.dp
                    "steps", "weather" -> 240.dp
                    "light" -> 220.dp
                    "movie" -> (120.dp * face.lines.size.coerceAtLeast(1))
                    "book" -> 360.dp
                    else -> if (face.lines.isNotEmpty()) 160.dp else 0.dp
                }
                if (placeholderHeight > 0.dp) {
                    item { Spacer(Modifier.fillMaxWidth().height(placeholderHeight)) }
                }
            } else {
                when (key) {
                    "bill" -> item { Spending() }
                    "steps", "weather" -> item { Week(key == "steps", tint) }
                    "light" -> item { Lights() }
                    "movie" -> items(face.lines.size) { i ->
                        CoverCard(face.lines[i].text, { showing = i }, Modifier.fillMaxWidth().height(120.dp))
                    }
                    "book" -> items(3) { i -> CoverCard(listOf(tr("海边的夏天", "Summer by the Sea"), tr("山里来信", "Letters from the Hills"), tr("末班车", "The Last Train"))[i], {}, Modifier.fillMaxWidth().height(120.dp)) }
                    else -> if (face.lines.isNotEmpty()) item {
                        SolidCard(Modifier.fillMaxWidth()) { for (line in face.lines) ListRow(line.text, trailing = { Text(line.detail.orEmpty(), color = DzhzTheme.colors.muted, style = DzhzTheme.type.small) }) }
                    }
                }
            }
        }
    }
    if (key == "movie") RoundDialog(face.lines.getOrNull(showing), { showing = -1 }, title = { it.text }, summary = { it.detail }) {
        DialogButtons(tr("好", "OK"), { showing = -1 })
    }
}

@Composable
internal fun FaceSummary(face: CardFace, tint: Color) {
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(face.icon, tint, size = 56.dp)
            Column(Modifier.weight(1f)) {
                Text(face.stat ?: face.title, style = DzhzTheme.type.title, fontWeight = FontWeight.SemiBold)
                face.statDetail?.let { Text(it, color = DzhzTheme.colors.muted, style = DzhzTheme.type.small) }
            }
        }
    }
}

@Composable
private fun Spending() = SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
    var picked by remember { mutableIntStateOf(-1) }
    var looked by remember { mutableIntStateOf(-1) }
    val parts = listOf(Triple(tr("吃饭", "Food"), 512f, Brights.Amber), Triple(tr("出行", "Transport"), 188f, Brights.Blue), Triple(tr("日用", "Household"), 264f, Brights.Teal), Triple(tr("玩", "Fun"), 320f, Brights.Violet))
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
        RingChart(
            parts.map { RingPart(it.second, it.third, it.first) }, parts.joinToString { "${it.first} ${it.second.toInt()}" }, title = tr("这个月", "This month"),
            format = { "¥${it.toInt()}" }, picked = picked, onPick = { picked = it }, onLook = { looked = it },
        )
        Legend(parts.map { LegendItem(it.first, it.third, "¥${it.second.toInt()}") }, picked = if (looked >= 0) looked else picked, onPick = { picked = if (picked == it) -1 else it })
    }
}

@Composable
private fun Week(steps: Boolean, color: Color) = SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
    val days = listOf(tr("一", "Mon"), tr("二", "Tue"), tr("三", "Wed"), tr("四", "Thu"), tr("五", "Fri"), tr("六", "Sat"), tr("日", "Sun"))
    val values = if (steps) listOf(6.2f, 8.4f, 5.1f, 9.8f, 7.3f, 12.6f, 8.4f) else listOf(21f, 23f, 22f, 25f, 26f, 22f, 19f)
    TouchChart(
        if (steps) tr("这周走了", "Steps this week") else tr("这周气温", "This week"), if (steps) tr("日均 8300 步", "8,300 a day") else tr("最高 26°", "High 26°"),
        days.mapIndexed { i, day -> ChartPoint(day, values[i]) }, { if (steps) "${(it * 1000).toInt()}" else "${it.toInt()}°" }, Modifier.fillMaxWidth(), bars = steps, fromZero = steps, color = color,
    )
}

@Composable
private fun Lights() = SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 8.dp)) {
    val rooms = listOf(tr("客厅", "Living room"), tr("卧室", "Bedroom"), tr("书房", "Study"))
    var on by remember { mutableStateOf(setOf(0)) }
    var bright by remember { mutableFloatStateOf(0.6f) }
    rooms.forEachIndexed { i, room -> SwitchPreference(room, i in on, { on = if (it) on + i else on - i }) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp)) {
        Text(tr("亮度", "Brightness"), color = DzhzTheme.colors.muted, style = DzhzTheme.type.small)
        AppSlider(bright, { bright = it }, enabled = on.isNotEmpty())
    }
}

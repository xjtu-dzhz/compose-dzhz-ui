package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.board.BOARD_BAR_HEIGHT
import io.github.dzhz.ui.board.BoardCodec
import io.github.dzhz.ui.board.BoardGroup
import io.github.dzhz.ui.board.BoardLayout
import io.github.dzhz.ui.board.BoardLook
import io.github.dzhz.ui.board.BoardScaffold
import io.github.dzhz.ui.board.BoardTile
import io.github.dzhz.ui.board.BoardTopBar
import io.github.dzhz.ui.board.CardColors
import io.github.dzhz.ui.board.CardFace
import io.github.dzhz.ui.board.CardLine
import io.github.dzhz.ui.board.CardTone
import io.github.dzhz.ui.board.rememberBoard
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.feedback.DropRefresh
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.head.HeadCard
import io.github.dzhz.ui.head.HeadContent
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.HeadLead
import io.github.dzhz.ui.head.HeadLine
import io.github.dzhz.ui.head.rememberHead
import io.github.dzhz.ui.overlay.AppDropdownMenu
import io.github.dzhz.ui.overlay.BannerHost
import io.github.dzhz.ui.overlay.BannerState
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.skin.SkinArt
import io.github.dzhz.ui.skin.SkinHero
import io.github.dzhz.ui.skin.SkinPattern
import io.github.dzhz.ui.skin.SkinShape
import io.github.dzhz.ui.theme.Editorial
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val BoardDemos: List<Demo> = listOf(
    Demo("board", "卡片板", "Card board", DemoGroup.Board, full = true) { BoardDemo() },
    Demo("page-head", "页面头图", "Page header", DemoGroup.Board, full = true) { PageHeadDemo() },
)

@Composable
private fun statusBarHeight() = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/** 一张 [w]×[h] 格的卡，左上角在 ([x], [y])。 */
private fun tile(group: String, key: String, x: Int, y: Int, w: Int, h: Int) =
    BoardTile("$group/$key", key, x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat())

// ══════ 卡片板 ══════

internal fun firstLayout(titles: List<String>) = BoardLayout(
    listOf(
        BoardGroup("today", titles[0], tiles = listOf(
            tile("today", "weather", 0, 0, 2, 2), tile("today", "todo", 2, 0, 2, 2),
            tile("today", "water", 0, 2, 2, 1), tile("today", "alarm", 2, 2, 1, 1), tile("today", "album", 3, 2, 1, 1),
        )),
        BoardGroup("out", titles[1], tiles = listOf(
            tile("out", "bill", 0, 0, 3, 2), tile("out", "bus", 3, 0, 1, 2),
            tile("out", "parcel", 0, 2, 2, 1), tile("out", "steps", 2, 2, 2, 1),
        )),
        BoardGroup("home", titles[2], tiles = listOf(
            tile("home", "movie", 0, 0, 2, 3), tile("home", "recipe", 2, 0, 2, 1),
            tile("home", "plant", 2, 1, 1, 1), tile("home", "light", 3, 1, 1, 1), tile("home", "book", 2, 2, 2, 1),
        )),
    ),
)

@Composable
private fun BoardDemo() {
    val titles = listOf(tr("今天", "Today"), tr("出行与开销", "Out and about"), tr("家里", "Home"))
    val first = remember(titles) { firstLayout(titles) }
    // 应用里把这串字存起来，下次启动再读
    var saved by remember { mutableStateOf<String?>(null) }
    val layout = remember(saved, first) { BoardCodec.decode(saved) ?: first }

    val scroll = rememberScrollState()
    val board = rememberBoard(layout, onSave = { saved = BoardCodec.encode(it) }, scroll = scroll)
    val look = remember { BoardLook() }
    val page = rememberGlassPageBackdrop()
    val scope = rememberCoroutineScope()
    val banner = remember { BannerState() }
    val status = statusBarHeight()
    val foldPx = with(LocalDensity.current) { 56.dp.toPx() }

    var done by remember { mutableStateOf(setOf("rent")) }
    var cups by remember { mutableIntStateOf(3) }
    var shownKey by remember { mutableStateOf("weather") }
    var showing by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    val faces = lifeFaces(
        done, cups,
        onToggle = { done = if (it in done) done - it else done + it },
        onDrink = { cups = cups % 8 + 1 },
        onOpen = { shownKey = it; showing = true },
    )
    val keepOne = tr("每样至少留一张", "Keep at least one of each card")

    Box(Modifier.fillMaxSize()) {
        BoardScaffold(
            board, faces, look,
            topInset = status + BOARD_BAR_HEIGHT,
            page = page,
            background = { Box(Modifier.matchParentSize().background(DzhzTheme.colors.page)) },
            headContent = { width ->
                Column(Modifier.widthIn(max = width).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = status + BOARD_BAR_HEIGHT)) {
                    Text(tr("我的一天", "My day"), style = Editorial.masthead)
                    Text(
                        tr("按住卡片可以挪，点右上角编辑布局", "Hold a card to move it, or edit the layout from the top right"),
                        Modifier.padding(top = 4.dp), style = DzhzTheme.type.note, color = DzhzTheme.colors.muted,
                    )
                }
            },
            tail = { Spacer(Modifier.height(48.dp)) },
            bar = {
                BoardTopBar(
                    progress = { (scroll.value / foldPx).coerceIn(0f, 1f) },
                    topInset = status,
                    pageBackdrop = page,
                    onTapCollapsed = { scope.launch { scroll.animateScrollTo(0) } },
                    actions = {
                        GlassToolbarActionButton(onClick = { board.startEditing() }) {
                            Icon(Icons.Default.Edit, tr("编辑布局", "Edit layout"), Modifier.size(22.dp), tint = DzhzTheme.colors.ink)
                        }
                    },
                    editing = board.editShown,
                    onHomeSettings = { resetting = true },
                    onSaveEdit = board::saveAndQuitEdit,
                )
            },
            addMenu = { group ->
                AppDropdownMenu(board.editing.addTo?.id == group.id, { board.editing.addTo = null }) {
                    for (face in faces.values) option(face.title) {
                        board.update { it.addTile(group.id, face.key, it.nextTileId(group.id, face.key)) }
                    }
                }
            },
            onLastTile = { banner.show(keepOne) },
        )
        BannerHost(banner)
    }

    val shown = faces.getValue(shownKey)
    RoundDialog(showing, { showing = false }, shown.title, listOfNotNull(shown.stat, shown.statDetail).joinToString("\n")) {
        DialogButtons(tr("好", "OK"), { showing = false })
    }
    RoundDialog(
        resetting, { resetting = false }, tr("恢复默认布局", "Restore the default layout"),
        tr("现在的摆放会被换掉，保存后生效。", "Your current arrangement will be replaced once you save."),
    ) {
        DialogButtons(
            tr("恢复", "Restore"), { board.update { first }; resetting = false },
            cancel = tr("取消", "Cancel"), onCancel = { resetting = false },
        )
    }
}

/** 每张卡上写什么。喝水点一下加一杯，待办逐条能点，其余点开看一眼。 */
@Composable
internal fun lifeFaces(
    done: Set<String>, cups: Int, onToggle: (String) -> Unit, onDrink: () -> Unit, onOpen: (String) -> Unit,
): Map<String, CardFace> {
    val todos = listOf(
        Triple("rent", tr("交房租", "Pay rent"), tr("上午", "Morning")),
        Triple("flowers", tr("取花", "Pick up flowers"), "17:30"),
        Triple("call", tr("给妈妈打电话", "Call Mum"), tr("晚上", "Evening")),
    )
    val finished = tr("完成", "Done")
    val left = todos.count { it.first !in done }
    return listOf(
        CardFace(
            "weather", Icons.Default.WbSunny, tr("天气", "Weather"), colors = CardColors.of(Color(0xFFE8912D)), onClick = { onOpen("weather") },
            stat = "23°", statDetail = tr("晴，傍晚转多云", "Sunny, cloudy by evening"),
            lines = listOf(
                CardLine(tr("明天", "Tomorrow"), detail = "19° / 26°"),
                CardLine(tr("周日", "Sunday"), detail = "17° / 22°"),
            ),
        ),
        CardFace(
            "todo", Icons.Default.Checklist, tr("待办", "To do"), colors = CardColors.of(Color(0xFF2B76FF)), onClick = { onOpen("todo") },
            stat = if (left == 0) tr("都做完了", "All done") else tr("还剩 $left 件", "$left left"),
            lines = todos.map { (id, text, time) -> CardLine(text, link = id, detail = if (id in done) finished else time) },
            onLink = onToggle,
        ),
        CardFace(
            "water", Icons.Default.WaterDrop, tr("喝水", "Water"), colors = CardColors.of(Color(0xFF1AA6C9)), onClick = onDrink,
            stat = tr("$cups 杯", if (cups == 1) "1 cup" else "$cups cups"), statDetail = tr("目标 8 杯，点一下加一杯", "Goal 8, tap to add one"),
        ),
        CardFace("alarm", Icons.Default.Alarm, tr("闹钟", "Alarm"), colors = CardColors.of(Color(0xFF7A5CE0)), onClick = { onOpen("alarm") }, stat = "7:20", statDetail = tr("工作日", "Weekdays")),
        CardFace("album", Icons.Default.PhotoLibrary, tr("相册", "Photos"), colors = CardColors.of(Color(0xFFD94F8A)), onClick = { onOpen("album") }, stat = tr("12 张新照片", "12 new photos"), sentence = true),
        CardFace(
            "bill", Icons.Default.AccountBalanceWallet, tr("账单", "Spending"), colors = CardColors.of(Color(0xFF1F9D6B)), onClick = { onOpen("bill") },
            stat = tr("¥1,284", "$182"), statDetail = tr("本月已花，比上月少 8%", "This month, 8% less than last"),
            lines = listOf(
                CardLine(tr("超市", "Groceries"), detail = tr("今天 · ¥86.40", "Today · $12.40")),
                CardLine(tr("地铁", "Metro"), detail = tr("今天 · ¥4.00", "Today · $2.75")),
                CardLine(tr("电影票", "Cinema"), detail = tr("昨天 · ¥45.00", "Yesterday · $14.00")),
            ),
        ),
        CardFace(
            "bus", Icons.Default.DirectionsBus, tr("公交", "Bus"), colors = CardColors.of(Color(0xFFDB6A2B)), onClick = { onOpen("bus") },
            stat = tr("6 分钟", "6 min"), statDetail = tr("12 路，还有 3 站", "Line 12, 3 stops away"),
        ),
        CardFace(
            "parcel", Icons.Default.Inventory2, tr("快递", "Parcel"), colors = CardColors.of(Color(0xFFB07A3A)), onClick = { onOpen("parcel") },
            stat = tr("今天送达", "Arriving today"), statDetail = tr("放在门口", "Left at the door"), sentence = true, tone = CardTone.ACCENT,
        ),
        CardFace(
            "steps", Icons.Default.Hiking, tr("步数", "Steps"), colors = CardColors.of(Color(0xFF3E9B4F)), onClick = { onOpen("steps") },
            stat = "8,420", statDetail = tr("离目标还差 1,580", "1,580 to go"),
        ),
        CardFace(
            "movie", Icons.Default.Movie, tr("想看", "Watchlist"), colors = CardColors.of(Color(0xFF8A56C9)), onClick = { onOpen("movie") },
            stat = tr("5 部", "5 films"), statDetail = tr("这周上映 2 部", "2 out this week"),
            lines = listOf(
                CardLine(tr("海边的夏天", "Summer by the Sea"), detail = tr("周五 19:30", "Fri 19:30")),
                CardLine(tr("山里来信", "Letters from the Hills"), detail = tr("周六 14:00", "Sat 14:00")),
                CardLine(tr("末班车", "The Last Train"), detail = tr("还没排片", "No showtimes yet")),
            ),
        ),
        CardFace("recipe", Icons.Default.Restaurant, tr("今晚吃什么", "Dinner"), colors = CardColors.of(Color(0xFFD9534F)), onClick = { onOpen("recipe") }, stat = tr("番茄炖牛腩", "Tomato beef stew"), sentence = true),
        CardFace("plant", Icons.Default.LocalFlorist, tr("浇花", "Plants"), colors = CardColors.of(Color(0xFF4C9A62)), onClick = { onOpen("plant") }, stat = tr("该浇水了", "Needs water"), tone = CardTone.ALERT),
        CardFace("light", Icons.Default.Lightbulb, tr("灯", "Lights"), colors = CardColors.of(Color(0xFFD6A01E)), onClick = { onOpen("light") }, stat = tr("客厅开着", "Living room is on"), sentence = true),
        CardFace(
            "book", Icons.Default.AutoStories, tr("在读", "Reading"), colors = CardColors.of(Color(0xFF4A6FA5)), onClick = { onOpen("book") },
            stat = "62%", statDetail = tr("还剩两章", "Two chapters left"),
        ),
    ).associateBy { it.key }
}

// ══════ 页面头图 ══════

private val Boat = SkinArt(
    Rect(0f, 0f, 80f, 80f),
    listOf(
        SkinShape("M42 10 L66 50 H42 Z", fill = Color(0xFFFFF4E0)),
        SkinShape("M38 20 L18 50 H38 Z", fill = Color(0xFFFFD8A8)),
        SkinShape("M40 8 V56", stroke = Color(0xFF6B4A3A), width = 2.4f),
        SkinShape("M8 56 H72 L61 74 H20 Z", fill = Color(0xFF8C4A3C)),
    ),
)

private val Pine = SkinArt(
    Rect(0f, 0f, 60f, 80f),
    listOf(
        SkinShape("M27 58 H33 V80 H27 Z", fill = Color(0xFF6B4A3A)),
        SkinShape("M30 22 L56 62 H4 Z", fill = Color(0xFF1F6B4A)),
        SkinShape("M30 4 L50 38 H10 Z", fill = Color(0xFF2F8A5F)),
    ),
)

private val Spark = SkinArt(Rect(0f, 0f, 8f, 8f), listOf(SkinShape("M4 0 L5 3 L8 4 L5 5 L4 8 L3 5 L0 4 L3 3 Z", fill = Color.White, alpha = 0.4f)))

/** 傍晚：渐变、零星小图案，一条船停在大卡上沿。 */
internal val DuskHero = SkinHero(
    sky = listOf(Color(0xFF2B3A67), Color(0xFFB5577A), Color(0xFFF2A65A)),
    skyDark = listOf(Color(0xFF141B33), Color(0xFF5E2F4E), Color(0xFF8A5A34)),
    subject = Boat, pattern = SkinPattern(Spark, size = 9.dp, gapX = 64.dp, gapY = 46.dp), lightText = true,
)

internal val HillsHero = SkinHero(
    sky = listOf(Color(0xFF17504A), Color(0xFF3F8F72), Color(0xFF9CCB9A)),
    skyDark = listOf(Color(0xFF0C2B28), Color(0xFF1F4F40), Color(0xFF40664A)),
    subject = Pine, subjectWidth = 56.dp, lightText = true,
)

private val HeadPictures: List<HeadImage> = listOf(HeadImage.Skin(DuskHero), HeadImage.Skin(HillsHero), HeadImage.Solid(Color(0xFF2F6BFF)), HeadImage.None)

private val HeadLayout = BoardLayout(
    listOf(
        BoardGroup("picture", tiles = listOf(
            tile("picture", "dusk", 0, 0, 2, 2), tile("picture", "hills", 2, 0, 2, 1), tile("picture", "plain", 2, 1, 1, 1), tile("picture", "none", 3, 1, 1, 1),
        )),
        BoardGroup("trip", tiles = listOf(tile("trip", "hotel", 0, 0, 2, 2), tile("trip", "walk", 2, 0, 2, 2), tile("trip", "food", 0, 2, 4, 1))),
    ),
)

@Composable
private fun PageHeadDemo() {
    var picked by remember { mutableIntStateOf(0) }
    var stop by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(refreshing) { if (refreshing) { delay(1200); refreshing = false } }

    val pictures = tr("点一张换头图", "Tap to change the picture")
    val trip = tr("这趟行程", "This trip")
    var layout by remember(pictures, trip) {
        mutableStateOf(HeadLayout.renameGroup("picture", pictures).renameGroup("trip", trip))
    }
    val scroll = rememberScrollState()
    val board = rememberBoard(layout, onSave = { layout = it }, scroll = scroll)
    val look = remember { BoardLook() }
    val head = rememberHead(scroll, HeadPictures[picked], page = look)
    val status = statusBarHeight()

    BoardScaffold(
        board, tripFaces { picked = it }, look,
        background = { Box(Modifier.matchParentSize().background(DzhzTheme.colors.page)) },
        pull = { content ->
            DropRefresh(refreshing, { refreshing = true }, topPadding = status, color = head.ink, content = content)
        },
        head = head,
        headContent = { width ->
            HeadContent(head, width, Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(status + 40.dp))
                Text(tr("早上好", "Good morning"), Modifier.padding(start = 4.dp), style = Editorial.masthead, color = head.ink)
                Text(tr("出发去海边的第二天", "Day two at the seaside"), Modifier.padding(start = 4.dp, top = 4.dp), style = DzhzTheme.type.small, color = head.muted)
                Spacer(Modifier.height(24.dp))
                HeadCard(head) {
                    val stops = listOf(
                        Triple("9:40", tr("去灯塔的船", "Ferry to the lighthouse"), tr("还有 25 分钟", "in 25 min")),
                        Triple("12:30", tr("码头边吃饭", "Lunch by the pier"), tr("还有 3 小时", "in 3 h")),
                        Triple("18:05", tr("看日落", "Watch the sunset"), tr("还有 9 小时", "in 9 h")),
                    )
                    val (time, title, eta) = stops[stop]
                    HeadLead(head, title, { stop = (stop + 1) % stops.size }, time = time, detail = tr("点一下看下一站", "Tap for the next stop"), detailIcon = Icons.Default.Place, eta = eta)
                    HeadLine(head, tr("下午有阵雨，带伞", "Showers this afternoon, take an umbrella"), urgent = true, more = 2, onMore = { stop = 0 })
                }
            }
        },
        tail = { Spacer(Modifier.height(80.dp)) },
        bar = {
            if (board.editShown) PillButton(
                tr("完成", "Done"), board::saveAndQuitEdit,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp).width(200.dp), primary = true,
            )
        },
    )
}

@Composable
private fun tripFaces(pick: (Int) -> Unit): Map<String, CardFace> {
    fun face(key: String, icon: ImageVector, title: String, note: String, color: Color, onClick: () -> Unit = {}) =
        CardFace(key, icon, title, note, CardColors.of(color), onClick)
    return listOf(
        face("dusk", Icons.Default.Sailing, tr("傍晚", "Dusk"), tr("渐变、小图案，加一条停在大卡上的船", "A gradient, a small pattern and a boat resting on the card"), Color(0xFFC96A4A)) { pick(0) },
        face("hills", Icons.Default.Landscape, tr("山里", "Hills"), tr("换个主体", "Another subject"), Color(0xFF2F8A5F)) { pick(1) },
        face("plain", Icons.Default.Palette, tr("纯色", "Solid"), "", Color(0xFF2F6BFF)) { pick(2) },
        face("none", Icons.Default.HideImage, tr("不要图", "None"), "", Color(0xFF6B7280)) { pick(3) },
        face("hotel", Icons.Default.Lightbulb, tr("住处", "Stay"), tr("海边小屋，明早十一点前退房", "Beach cottage, check out by 11 tomorrow"), Color(0xFFD6A01E)),
        face("walk", Icons.Default.Hiking, tr("步道", "Trail"), tr("沿海 4 公里，走一个半小时", "4 km along the coast, about 90 minutes"), Color(0xFF3E9B4F)),
        face("food", Icons.Default.Restaurant, tr("想吃的店", "Places to eat"), tr("记了 6 家", "6 saved"), Color(0xFFD9534F)),
    ).associateBy { it.key }
}

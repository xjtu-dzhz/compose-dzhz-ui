package io.github.dzhz.ui.demo

import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.surface.LocalBrightLight
import io.github.dzhz.ui.surface.BrightLight
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.Train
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.MeshBackground
import io.github.dzhz.ui.background.SilkLight
import io.github.dzhz.ui.background.SilkPalettes
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.Switch
import io.github.dzhz.ui.motion.AppDecelerate
import io.github.dzhz.ui.motion.SharedAnimatedContent
import io.github.dzhz.ui.motion.breath
import io.github.dzhz.ui.motion.rememberAmbientSeconds
import io.github.dzhz.ui.motion.sharedContainer
import io.github.dzhz.ui.motion.sharedPage
import io.github.dzhz.ui.motion.sharedReveal
import io.github.dzhz.ui.motion.sharedText
import io.github.dzhz.ui.motion.speedBlur
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.GlowField
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.SinkGlowFeedback
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.surface.fingertipGlow
import io.github.dzhz.ui.theme.Accents
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import io.github.dzhz.ui.theme.ThemeReveal
import kotlinx.coroutines.launch

// ══════ 卡片到详情 ══════

private class SharedTrip(val id: String, val icon: ImageVector, val color: Color, val title: String, val days: String, val note: String)

@Composable
private fun sampleTrips() = listOf(
    SharedTrip(
        "sea", Icons.Default.Sailing, Color(0xFF2E7FC1), tr("海边三天", "Three days by the sea"), tr("6 月 12 日至 14 日", "12 to 14 June"),
        tr("第一天坐船去灯塔，第二天沿步道走到码头，第三天睡到自然醒，赶下午的车回家。民宿离沙滩五分钟，晚上能听见浪声。", "Ferry to the lighthouse on day one, the coast path on day two, and a slow morning before the afternoon train home. The cottage is five minutes from the beach."),
    ),
    SharedTrip(
        "hill", Icons.Default.Landscape, Color(0xFF3C8D5A), tr("山里看雪", "Snow in the hills"), tr("12 月 5 日至 7 日", "5 to 7 December"),
        tr("缆车早上八点半开，趁人少先上山顶。带厚袜子和保温杯，山上的小店四点就关门。", "The cable car opens at half past eight, so go up early. Pack thick socks and a flask. The shop at the top closes at four."),
    ),
    SharedTrip(
        "rail", Icons.Default.Train, Color(0xFFC2663D), tr("坐慢车去南方", "South on the slow train"), tr("3 月 20 日", "20 March"),
        tr("一路停十九站，靠左的座位能看见江。中午在车上吃便当，傍晚到站，正好赶上夜市。", "Nineteen stops, with the river on the left. Lunch on board, and an evening arrival in time for the night market."),
    ),
)

@Composable
internal fun SharedElementDemo() {
    val trips = sampleTrips()
    var open by remember { mutableStateOf<String?>(null) }
    // 放在外面，返回时列表还停在原处
    val scroll = rememberScrollState()
    val back = { open = null }
    SharedAnimatedContent(open, Modifier.fillMaxSize().background(DzhzTheme.colors.page), onBack = back.takeIf { open != null }) { id ->
        val trip = trips.firstOrNull { it.id == id }
        if (trip != null) TripPage(trip, back)
        else Column(Modifier.fillMaxSize().verticalScroll(scroll).safeDrawingPadding().padding(16.dp), Arrangement.spacedBy(12.dp)) {
            Text(tr("行程", "Trips"), Modifier.padding(start = 4.dp, bottom = 4.dp), fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
            for (each in trips) TripCard(each) { open = each.id }
        }
    }
}

private val CardShape = ContinuousRoundedShape(Corners.Card)

@Composable
private fun TripCard(trip: SharedTrip, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().sharedContainer(trip.id, CardShape, Alignment.TopCenter).clip(CardShape).background(LayerColors.card).clickable(onClick = onClick).padding(14.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    val cover = ContinuousRoundedShape(Corners.Menu)
    Box(Modifier.size(84.dp).sharedContainer("${trip.id}/cover", cover).clip(cover).background(trip.color), Alignment.Center) {
        Icon(trip.icon, null, Modifier.size(36.dp), tint = Color.White)
    }
    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        Text(trip.title, Modifier.sharedText("${trip.id}/title"), fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(trip.days, fontSize = TextSizes.Note, color = DzhzTheme.colors.muted)
        Box(Modifier.sharedReveal("${trip.id}/note")) { Text(trip.note, fontSize = TextSizes.Small, maxLines = 2) }
    }
}

@Composable
private fun TripPage(trip: SharedTrip, back: () -> Unit) = Column(
    Modifier.fillMaxSize().sharedPage(trip.id, Corners.Card).background(DzhzTheme.colors.page).verticalScroll(rememberScrollState()).safeDrawingPadding().padding(16.dp),
    Arrangement.spacedBy(14.dp),
) {
    Box(Modifier.fillMaxWidth().height(200.dp).sharedContainer("${trip.id}/cover", CardShape).clip(CardShape).background(trip.color), Alignment.Center) {
        Icon(trip.icon, null, Modifier.size(84.dp), tint = Color.White)
    }
    Text(trip.title, Modifier.sharedText("${trip.id}/title"), fontSize = TextSizes.Large, fontWeight = FontWeight.Bold, maxLines = 1)
    Text(trip.days, color = DzhzTheme.colors.muted)
    Box(Modifier.sharedReveal("${trip.id}/note")) { Text(trip.note, fontSize = TextSizes.Small) }
    PillButton(tr("返回", "Back"), back, Modifier.fillMaxWidth())
}

// ══════ 卡片光影 ══════

@Composable
internal fun CardLightDemo() = DemoColumn {
    Text(tr("按住其中一张不动", "Press and hold one of these"), color = DzhzTheme.colors.muted)
    GlowTiles()
    val hdr = LocalHdrLight.current
    Text(
        if (hdr != null) tr("同样的光，换成 HDR：白卡片会比白更亮", "The same light in HDR: white cards go brighter than white")
        else tr("HDR 光要在支持 HDR 的安卓手机上看，这里两组一样", "HDR light needs an Android phone with an HDR screen. Here both sets look the same"),
        Modifier.padding(top = 8.dp), color = DzhzTheme.colors.muted,
    )
    CompositionLocalProvider(LocalBrightLight provides hdr) { GlowTiles() }
    var taps by remember { mutableIntStateOf(0) }
    var held by remember { mutableIntStateOf(0) }
    SolidCard(Modifier.fillMaxWidth(), onClick = { taps++ }, onLongPress = { held++ }, padding = PaddingValues(18.dp)) {
        Text("SolidCard", fontWeight = FontWeight.SemiBold)
        Text(tr("点了 $taps 下，长按 $held 次", "$taps taps, $held long presses"), Modifier.padding(top = 4.dp), color = DzhzTheme.colors.muted)
    }
    val dark = LocalIsDarkTheme.current
    // 卡片里的一行只变暗、不沉，上下两行之间才不会露缝
    val feedback = remember(dark) { SinkGlowFeedback(dark, sink = false) }
    SolidCard(Modifier.fillMaxWidth()) {
        for (name in listOf(tr("通知", "Notifications"), tr("存储", "Storage"))) Text(
            name, Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, feedback) { taps++ }.padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}

/** 这块屏幕能用的 HDR 光，由各端的入口给；没有就是 `null`。 */
val LocalHdrLight = staticCompositionLocalOf<BrightLight?> { null }

@Composable
private fun GlowTiles() = GlowField(Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlowTile(tr("天气", "Weather"), "23°", Modifier.weight(1f))
            GlowTile(tr("步数", "Steps"), "8,420", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlowTile(tr("喝水", "Water"), tr("3 杯", "3 cups"), Modifier.weight(1f))
            GlowTile(tr("睡眠", "Sleep"), tr("7.5 小时", "7.5 h"), Modifier.weight(1f))
        }
    }
}

@Composable
private fun GlowTile(label: String, value: String, modifier: Modifier) = Column(
    modifier.height(96.dp).fingertipGlow(CardShape, Corners.Card).clip(CardShape).background(LayerColors.card).padding(16.dp), Arrangement.SpaceBetween,
) {
    Text(label, fontSize = TextSizes.Small, color = DzhzTheme.colors.muted)
    Text(value, fontSize = TextSizes.Title, fontWeight = FontWeight.Bold)
}

// ══════ 快滑模糊 ══════

@Composable
internal fun SpeedBlurDemo() = Column(Modifier.fillMaxSize().background(DzhzTheme.colors.page).safeDrawingPadding()) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val far = with(LocalDensity.current) { 6000.dp.toPx() }
    var on by remember { mutableStateOf(true) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(tr("滑得快时模糊", "Blur at speed"))
        Switch(on, { on = it })
    }
    val colors = Accents.all
    LazyColumn(Modifier.weight(1f).fillMaxWidth().speedBlur(list, enabled = on), list) {
        items(120) { i ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(ContinuousRoundedShape(Corners.Block)).background(colors[i % colors.size].color))
                Column {
                    Text(tr("第 ${i + 1} 张照片", "Photo ${i + 1}"), fontWeight = FontWeight.Medium)
                    Text(tr("${i % 28 + 1} 日 · 海边", "Day ${i % 28 + 1} · Seaside"), fontSize = TextSizes.Note, color = DzhzTheme.colors.muted)
                }
            }
        }
    }
    PillButton(
        tr("甩一下", "Fling"), { scope.launch { list.animateScrollBy(if (list.canScrollForward) far else -far, tween(1400)) } },
        Modifier.fillMaxWidth().padding(16.dp), primary = true,
    )
}

// ══════ 网格渐变 ══════

private val MeshLight = listOf(
    listOf(Color(0xFFFFE3C9), Color(0xFFFFD0D6), Color(0xFFD9D2FF)),
    listOf(Color(0xFFFFF1DC), Color(0xFFF6D9FF), Color(0xFFC5E0FF)),
    listOf(Color(0xFFE6FFF2), Color(0xFFCFEFFF), Color(0xFFBFD8FF)),
)
private val MeshDark = listOf(
    listOf(Color(0xFF4A2C1E), Color(0xFF4B2433), Color(0xFF2C2752)),
    listOf(Color(0xFF332618), Color(0xFF3B2150), Color(0xFF1B3354)),
    listOf(Color(0xFF163529), Color(0xFF17374A), Color(0xFF172B52)),
)

@Composable
internal fun MeshBackgroundDemo() = DemoColumn {
    var moving by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxWidth().height(200.dp).clip(CardShape)) {
        MeshBackground(Modifier.matchParentSize(), MeshLight, MeshDark, periodMillis = 8000, animated = moving)
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(tr("本周小结", "This week"), fontSize = TextSizes.Title, fontWeight = FontWeight.Bold)
            Text(tr("走了 52 公里，读完一本书", "52 km on foot and one book finished"), Modifier.padding(top = 4.dp), fontSize = TextSizes.Small)
        }
    }
    val seconds = rememberAmbientSeconds(moving)
    val ink = DzhzTheme.colors.accent
    Spacer(
        Modifier.size(120.dp, 24.dp).drawBehind {
            val phase = seconds.floatValue / 1.6f % 1f
            for (i in 0 until 5) drawCircle(ink, 5.dp.toPx(), Offset(size.width * (i + 0.5f) / 5f, size.height / 2f), alpha = breath(phase, low = 0.2f, offset = i / 5f))
        },
    )
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(tr("动起来", "Animate"))
        Switch(moving, { moving = it })
    }
}

// ══════ 流光 ══════

@Composable
internal fun SilkLightDemo() = Box(Modifier.fillMaxSize()) {
    val bloom = remember { Animatable(0f) }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        bloom.snapTo(0f)
        bloom.animateTo(1f, tween(2600, easing = AppDecelerate))
    }
    SilkLight(if (LocalIsDarkTheme.current) SilkPalettes.Dusk else SilkPalettes.Dawn, bloom = { bloom.value })
    Column(Modifier.align(Alignment.Center).padding(24.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Text(tr("这一年", "Your year"), fontSize = TextSizes.Display, fontWeight = FontWeight.Bold)
        Text(tr("去了 7 座城市，拍了 1,204 张照片", "7 cities and 1,204 photos"))
        PillButton(tr("再看一遍", "Play again"), { round++ }, Modifier.padding(top = 20.dp).width(200.dp))
    }
}

// ══════ 明暗切换 ══════

@Composable
internal fun ThemeRevealDemo() {
    val outside = LocalIsDarkTheme.current
    var dark by remember(outside) { mutableStateOf(outside) }
    var seed by remember { mutableStateOf<Color?>(null) }
    // 演示里只换自己这一层主题；应用里换的是最外面那一层
    DzhzTheme(dark = dark, seed = seed, applySystemBars = false) {
        Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page), Alignment.Center) {
            Column(Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()).safeDrawingPadding().padding(20.dp), Arrangement.spacedBy(14.dp)) {
                SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
                    Text(if (dark) tr("夜里", "Night") else tr("白天", "Day"), fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
                    Text(tr("新的样子从手指按下的地方铺开。", "The new look spreads from where you press."), Modifier.padding(top = 4.dp), color = DzhzTheme.colors.muted)
                }
                PillButton(tr("切换明暗", "Switch theme"), { ThemeReveal.change { dark = !dark } }, Modifier.fillMaxWidth(), primary = true)
                PillButton(tr("从中间铺开", "Spread from the center"), { ThemeReveal.change(fromTouch = false) { dark = !dark } }, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
                    for (accent in listOf(null, Accents.Teal, Accents.Purple, Accents.Rose)) {
                        val color = accent?.light
                        Box(
                            Modifier.size(40.dp).clip(ContinuousCapsule).background(accent?.color ?: Color(0xFF3482FF))
                                .clickable { ThemeReveal.change(animate = seed != color) { seed = color } },
                        )
                    }
                }
            }
        }
    }
}

package io.github.dzhz.ui.demo

import io.github.dzhz.ui.surface.WallpaperCard
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.glass.GlassIconMenu
import io.github.dzhz.ui.glass.GlassPanel
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.LiquidGlassBlur
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.WallpaperGlass
import io.github.dzhz.ui.glass.base.recordGlass
import io.github.dzhz.ui.glass.base.rememberGlassLayer
import io.github.dzhz.ui.glass.liquidGlass
import io.github.dzhz.ui.glass.liquidGlassFill
import io.github.dzhz.ui.glass.rememberGlassBarBackdrop
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.glass.rememberWallpaperGlass
import io.github.dzhz.ui.glass.rememberWallpaperGlassLight
import io.github.dzhz.ui.glass.softGlass
import io.github.dzhz.ui.glass.toPaddingValues
import io.github.dzhz.ui.glass.wallpaperGlassFill
import io.github.dzhz.ui.glass.wallpaperGlassRimAlpha
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

internal val GlassDemos: List<Demo> = listOf(
    Demo("glass-bottom-bar", "玻璃底栏", "Glass bottom bar", DemoGroup.Glass, full = true) { GlassBottomBarDemo() },
    Demo("glass-top-bar", "玻璃顶栏", "Glass top bar", DemoGroup.Glass, full = true) { GlassTopBarDemo() },
    Demo("glass-panel", "玻璃面板", "Glass panel", DemoGroup.Glass, full = true) { GlassPanelDemo() },
    Demo("wallpaper-glass", "壁纸玻璃", "Wallpaper glass", DemoGroup.Glass, full = true) { WallpaperGlassDemo() },
)

@Composable
private fun GlassBottomBarDemo() {
    var selected by remember { mutableIntStateOf(0) }
    val source = rememberGlassBarBackdrop()
    val surface = DzhzTheme.colors.page
    Box(Modifier.fillMaxSize()) {
        // 只录内容；底栏画在它外面
        Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) {
            PlaceFeed(PaddingValues(top = 60.dp, bottom = DemoBarRoom), from = selected)
        }
        DemoBottomBar(source, selected, { selected = it }, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun GlassTopBarDemo() {
    val bar = rememberGlassTopAppBarScrollBehavior()
    var liked by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var folds by remember { mutableStateOf(true) }
    val large = tr("大标题", "Large title")
    val pinned = tr("钉住一行", "Pinned")
    PageScaffold(
        tr("风景", "Scenery"),
        scrollBehavior = if (folds) bar else null,
        actions = {
            GlassToolbarActionButton({ liked = !liked }) {
                Icon(
                    if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, tr("喜欢", "Like"),
                    tint = if (liked) DzhzTheme.colors.danger else DzhzTheme.colors.ink,
                )
            }
            GlassIconMenu(menu, { menu = it }, icon = { Icon(Icons.Default.MoreVert, tr("更多", "More")) }) {
                option(large, selected = folds) { folds = true }
                option(pinned, selected = !folds) { folds = false }
            }
        },
    ) { padding -> PlaceFeed(padding.toPaddingValues()) }
}

@Composable
private fun GlassPanelDemo() {
    val source = rememberGlassPageBackdrop()
    val surface = DzhzTheme.colors.page
    val dark = LocalIsDarkTheme.current
    val blurs = listOf(2f, 10f, 36f)
    var blur by remember { mutableIntStateOf(1) }
    var at by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize()) {
        Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) { PlaceFeed(PaddingValues(vertical = 40.dp)) }
        GlassPanel(
            pageBackdrop = source,
            modifier = Modifier
                .align(Alignment.Center)
                .offset { at.round() }
                .pointerInput(Unit) {
                    val reach = 140.dp.toPx()
                    detectDragGestures { change, by ->
                        change.consume()
                        at = Offset((at.x + by.x).coerceIn(-reach, reach), (at.y + by.y).coerceIn(-reach, reach))
                    }
                }
                .padding(horizontal = 24.dp)
                .widthIn(max = 340.dp),
            tint = if (dark) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.4f),
            blurRadius = blurs[blur],
        ) {
            Column(Modifier.padding(vertical = 14.dp), Arrangement.spacedBy(6.dp)) {
                Text(tr("拖动这块玻璃", "Drag this glass"), Modifier.padding(horizontal = 18.dp), fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
                Text(tr("后面的列表也可以滚。", "The list behind it scrolls too."), Modifier.padding(horizontal = 18.dp), fontSize = TextSizes.Small)
                AppSegmentedTabs(listOf(tr("清楚", "Clear"), tr("默认", "Default"), tr("更糊", "Softer")), blur, { blur = it }, embedded = true)
            }
        }
    }
}

@Composable
private fun WallpaperGlassDemo() {
    var place by remember { mutableIntStateOf(0) }
    val layer = rememberGraphicsLayer()
    val glass = rememberWallpaperGlass(layer, enabled = true, frostRadius = LiquidGlassBlur)
    val source = rememberGlassLayer(layer, onDraw = glass.recordBackground).also { it.onRecorded = glass::markDirty }
    Box(Modifier.fillMaxSize()) {
        // 单独一层：卡片动时背景不重画，也就不用重新抓图
        Canvas(Modifier.fillMaxSize().graphicsLayer().recordGlass(source).onGloballyPositioned { glass.coordinates = it }) {
            drawPlace(DemoPlaces[place])
            // 细条纹让边缘的折射看得清楚
            val step = 28.dp.toPx()
            var x = -size.height
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.35f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 3.dp.toPx())
                x += step
            }
        }
        CompositionLocalProvider(LocalWallpaperGlass provides glass) {
            Column(Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 320.dp), Arrangement.spacedBy(20.dp)) {
                LiquidCard(glass)
                SoftCard(glass)
                TripCard()
            }
        }
        PillButton(
            tr("换一张背景", "Change the background"), { place = (place + 1) % DemoPlaces.size },
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp),
        )
    }
}

@Composable
private fun LiquidCard(glass: WallpaperGlass) {
    val dark = LocalIsDarkTheme.current
    Box(Modifier.draggedFreely().fillMaxWidth()) {
        // 玻璃是单独一块，画在文字后面
        Spacer(Modifier.matchParentSize().liquidGlass(glass, Corners.Card, tint = liquidGlassFill(dark), rimAlpha = wallpaperGlassRimAlpha(dark)))
        GlassCardText(tr("液态玻璃", "Liquid glass"), tr("边缘会折射，可以拖动。", "Edges refract. Drag it around."))
    }
}

@Composable
private fun SoftCard(glass: WallpaperGlass) {
    val dark = LocalIsDarkTheme.current
    Box(Modifier.draggedFreely().fillMaxWidth()) {
        Spacer(
            Modifier.matchParentSize().softGlass(
                frost = null, radius = Corners.Card, fill = wallpaperGlassFill(dark), softLight = rememberWallpaperGlassLight(dark), dark = dark, sampled = glass.ready,
            ),
        )
        GlassCardText(tr("柔光玻璃", "Soft glass"), tr("只有模糊和柔光，没有折射。", "Blur and a soft light, no refraction."))
    }
}

@Composable
private fun TripCard() {
    var done by remember { mutableStateOf(false) }
    WallpaperCard(Modifier.fillMaxWidth(), DzhzTheme.colors.accent, onClick = { done = !done }, padding = PaddingValues(20.dp)) {
        Text(tr("去灯塔的船", "Ferry to the lighthouse"), style = DzhzTheme.type.body, fontWeight = FontWeight.SemiBold)
        Text(if (done) tr("已经上船", "On board") else tr("9:40 开，点一下标记上船", "Leaves at 9:40. Tap when on board"), color = DzhzTheme.colors.muted, style = DzhzTheme.type.small)
    }
}

@Composable
private fun GlassCardText(title: String, note: String) = Column(Modifier.padding(20.dp), Arrangement.spacedBy(4.dp)) {
    Text(title, color = Color.White, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
    Text(note, color = Color.White, fontSize = TextSizes.Small)
}

@Composable
private fun Modifier.draggedFreely(): Modifier {
    var at by remember { mutableStateOf(Offset.Zero) }
    return offset { at.round() }.pointerInput(Unit) {
        val reach = 160.dp.toPx()
        detectDragGestures { change, by ->
            change.consume()
            at = Offset((at.x + by.x).coerceIn(-reach, reach), (at.y + by.y).coerceIn(-reach, reach))
        }
    }
}

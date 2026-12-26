package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.glass.GlassBarBackdrop
import io.github.dzhz.ui.glass.GlassBottomTabs
import io.github.dzhz.ui.glass.GlassTab
import io.github.dzhz.ui.glass.LocalGlassBarBackdrop
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.page.dockBody
import io.github.dzhz.ui.page.dockItem
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes

/** 一列大图，滚动时玻璃后面一直有东西在变。[from] 是从第几处开始排。 */
@Composable
internal fun PlaceFeed(padding: PaddingValues, from: Int = 0) = LazyColumn(
    Modifier.fillMaxSize(), rememberReportedLazyListState(), padding, verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    items(12) { index ->
        val place = DemoPlaces[(index + from) % DemoPlaces.size]
        Box(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(150.dp).clip(RoundedCornerShape(Corners.Card)).placePicture(place).padding(16.dp),
            Alignment.BottomStart,
        ) { PlaceName(place) }
    }
}

@Composable
internal fun PlaceName(place: DemoPlace) = Column {
    Text(tr(place.zh, place.en), color = Color.White, fontSize = TextSizes.Body, fontWeight = FontWeight.SemiBold, maxLines = 1)
    Text(tr(place.dayZh, place.dayEn), color = Color.White.copy(alpha = 0.8f), fontSize = TextSizes.Note, maxLines = 1)
}

internal class DemoTab(val zh: String, val en: String, val icon: ImageVector)

internal val DemoTabs = listOf(
    DemoTab("行程", "Trips", Icons.Default.Map),
    DemoTab("照片", "Photos", Icons.Default.Photo),
    DemoTab("账单", "Bills", Icons.Default.Receipt),
    DemoTab("我的", "Me", Icons.Default.Person),
)

@Composable
internal fun DemoTabFace(tab: DemoTab, selected: Boolean, modifier: Modifier = Modifier) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    val color = if (selected) DzhzTheme.colors.accent else DzhzTheme.colors.ink
    Icon(tab.icon, null, Modifier.size(20.dp), tint = color)
    Text(tr(tab.zh, tab.en), color = color, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1)
}

/** 底栏要占的高度，正文底部照它留白。 */
internal val DemoBarRoom = 100.dp

/** 玻璃底栏。画不出玻璃的设备上 [source] 是 null，换成一条实底的。 */
@Composable
internal fun DemoBottomBar(source: GlassBarBackdrop?, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    if (source != null) {
        CompositionLocalProvider(LocalGlassBarBackdrop provides source) {
            GlassBottomTabs(
                tabs = DemoTabs.mapIndexed { index, tab -> GlassTab(index) { on -> DemoTabFace(tab, on, Modifier.dockItem(index, DemoTabs.size)) } },
                selectedIndex = selected,
                onTabSelected = onSelect,
                modifier = modifier,
                maxWidth = 420.dp,
                capsuleModifier = Modifier.dockBody(),
            )
        }
        return
    }
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp), Alignment.Center) {
        Row(Modifier.widthIn(max = 420.dp).fillMaxWidth().height(56.dp).dockBody().clip(CircleShape).background(DzhzTheme.colors.fill)) {
            DemoTabs.forEachIndexed { index, tab ->
                Box(Modifier.weight(1f).fillMaxHeight().clickable { onSelect(index) }, Alignment.Center) {
                    DemoTabFace(tab, index == selected, Modifier.dockItem(index, DemoTabs.size))
                }
            }
        }
    }
}

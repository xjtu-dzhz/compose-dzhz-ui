package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.feedback.EmptyState
import io.github.dzhz.ui.fields.ColorField
import io.github.dzhz.ui.fields.CommonColors
import io.github.dzhz.ui.fields.SearchField
import io.github.dzhz.ui.fields.SearchMorphButton
import io.github.dzhz.ui.fields.SearchMorphField
import io.github.dzhz.ui.fields.YieldTo
import io.github.dzhz.ui.fields.rememberSearchMorph
import io.github.dzhz.ui.fields.yieldTo
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.lists.PreferenceItem
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.readableOn

internal val FieldDemos: List<Demo> = listOf(
    Demo("search-field", "搜索框", "Search field", DemoGroup.Fields) { SearchFieldDemo() },
    Demo("search-morph", "圆钮拉开成搜索框", "Search morph", DemoGroup.Fields) { SearchMorphDemo() },
    Demo("color-field", "取色", "Color field", DemoGroup.Fields) { ColorFieldDemo() },
)

@Composable
private fun SearchFieldDemo() = DemoColumn {
    var query by remember { mutableStateOf("") }
    val trips = listOf(
        tr("海边露营", "Camping by the sea"), tr("古镇两日", "Two days in the old town"),
        tr("山里看日出", "Sunrise in the hills"), tr("湖边骑行", "Cycling around the lake"),
    )
    val found = trips.filter { it.contains(query.trim(), ignoreCase = true) }
    SearchField(query, { query = it }, label = tr("搜索行程", "Search trips"))
    if (found.isEmpty()) EmptyState(tr("没有找到", "No matches"), compact = true)
    else Column(Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card)) {
        for (trip in found) PreferenceItem(trip)
    }
}

@Composable
private fun SearchMorphDemo() = DemoColumn {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val morph = rememberSearchMorph(open)
    val ink = DzhzTheme.colors.ink
    Box(Modifier.fillMaxWidth().height(64.dp)) {
        Row(Modifier.fillMaxSize().padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("照片", "Photos"), Modifier.weight(1f).yieldTo(morph), color = ink, style = DzhzTheme.type.large, fontWeight = FontWeight.SemiBold)
            SearchMorphButton(morph, { open = true })
            YieldTo(morph) {
                GlassToolbarActionButton({}) { Icon(Icons.Default.Notifications, tr("通知", "Notifications"), Modifier.size(20.dp), tint = ink) }
            }
        }
        SearchMorphField(morph, open, query, { query = it }, { open = false; query = "" }, label = tr("搜索照片", "Search photos"))
    }
    Text(
        if (query.isEmpty()) tr("点右上角的放大镜", "Tap the magnifier") else tr("正在找「$query」", "Looking for \"$query\""),
        color = DzhzTheme.colors.muted,
    )
}

@Composable
private fun ColorFieldDemo() = DemoColumn(20.dp) {
    var color by remember { mutableStateOf(CommonColors.first()) }
    Box(Modifier.fillMaxWidth().height(64.dp).clip(ContinuousRoundedShape(Corners.Menu)).background(color), Alignment.Center) {
        Text(tr("行程的颜色", "Trip color"), color = readableOn(color, Color.White), fontWeight = FontWeight.Medium)
    }
    ColorField(color, { color = it }, Modifier.fillMaxWidth())
}

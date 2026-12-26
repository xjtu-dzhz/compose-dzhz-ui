package io.github.dzhz.ui.demo.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppChipTabRow
import io.github.dzhz.ui.demo.AllDemos
import io.github.dzhz.ui.demo.DemoGroup
import io.github.dzhz.ui.demo.LocalEnglish
import io.github.dzhz.ui.demo.tr
import io.github.dzhz.ui.feedback.EmptyState
import io.github.dzhz.ui.fields.SearchField
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.lists.ListRow
import io.github.dzhz.ui.lists.PageList
import io.github.dzhz.ui.lists.rowGroup
import io.github.dzhz.ui.nav.rememberZoomOrigin

/** 探索：库里每一个控件，按用途分组，能搜。 */
@Composable
internal fun ExplorePage(push: (ShowRoute) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("") }
    val bar = rememberGlassTopAppBarScrollBehavior()
    val english = LocalEnglish.current
    val found = remember(query, group) {
        AllDemos.filter { it.id != "showcase" && (group.isEmpty() || it.group.name == group) && (query.isBlank() || it.zh.contains(query.trim(), true) || it.en.contains(query.trim(), true)) }
            .groupBy { it.group }.toList().sortedBy { it.first.ordinal }
    }
    val all = tr("全部", "All")
    PageScaffold(tr("探索", "Explore"), subtitle = tr("${AllDemos.size - 1} 样控件，都能上手试", "${AllDemos.size - 1} parts, all live"), scrollBehavior = bar) { page ->
        PageList(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = page.top, bottom = 24.dp), topKey = group) {
            item(key = "find") {
                Column(Modifier.padding(top = 4.dp)) {
                    SearchField(query, { query = it }, label = tr("搜控件", "Search parts"))
                    AppChipTabRow(
                        listOf("") + DemoGroup.entries.map { it.name }, group, { group = it }, bleed = 16.dp,
                        label = { name -> DemoGroup.entries.firstOrNull { it.name == name }?.let { if (english) it.en else it.zh } ?: all },
                    )
                }
            }
            if (found.isEmpty()) item(key = "none") { EmptyState(tr("没有叫这个的控件", "Nothing by that name"), tr("换个词试试，中英文都行", "Try another word"), compact = true) }
            for ((kind, demos) in found) rowGroup(if (english) kind.en else kind.zh, demos, { it.id }) { demo, shape ->
                val to = ShowRoute.Part(demo.id)
                val zoom = rememberZoomOrigin(shape)
                ListRow(if (english) demo.en else demo.zh, zoom.modifier, note = if (english) "" else demo.en, chevron = true) { zoom.open(to) { push(to) } }
            }
        }
    }
}

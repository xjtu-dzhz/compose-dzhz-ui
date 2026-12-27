package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.Switch
import io.github.dzhz.ui.glass.GlassBottomTabs
import io.github.dzhz.ui.glass.GlassTab
import io.github.dzhz.ui.glass.LocalGlassBarBackdrop
import io.github.dzhz.ui.glass.rememberGlassBarBackdrop
import io.github.dzhz.ui.media.ChartPoint
import io.github.dzhz.ui.media.TouchChart
import io.github.dzhz.ui.overlay.RoundSheet
import io.github.dzhz.ui.surface.SolidCard

/** 官网首页那台手机里的画面：几样控件凑成一页，都能真的用。 */
internal val Showcase = Demo("showcase", "一页看几样", "At a glance", DemoGroup.Page, full = true) { ShowcasePage() }

@Composable
private fun ShowcasePage() {
    val glass = rememberGlassBarBackdrop()
    val surface = DzhzTheme.colors.page
    var sheet by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalGlassBarBackdrop provides glass) {
        Box(Modifier.fillMaxSize()) {
            Box((glass?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) { ShowcaseContent { sheet = true } }
            ShowcaseDock(Modifier.align(Alignment.BottomCenter))
        }
    }
    RoundSheet(sheet, { sheet = false }, tr("提醒", "Reminder")) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(tr("往下拖可以收起，快慢都贴手。", "Drag down to dismiss. It stays with your finger at any speed."), color = DzhzTheme.colors.muted)
            PillButton(tr("好", "OK"), { sheet = false }, Modifier.fillMaxWidth(), primary = true)
        }
    }
}

@Composable
private fun ShowcaseContent(openSheet: () -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 34.dp, bottom = 110.dp),
    Arrangement.spacedBy(12.dp),
) {
    var range by remember { mutableIntStateOf(0) }
    var light by remember { mutableFloatStateOf(0.6f) }
    var remind by remember { mutableStateOf(true) }
    Text(tr("今天", "Today"), Modifier.padding(start = 6.dp, bottom = 4.dp), style = DzhzTheme.type.large)
    AppSegmentedTabs(listOf(tr("一周", "Week"), tr("一月", "Month")), range, { range = it }, compact = true)
    val days = if (range == 0) listOf(4.2f, 6.8f, 5.1f, 8.4f, 7.2f, 9.6f, 6.4f) else listOf(5.8f, 6.1f, 7.4f, 6.9f, 8.2f)
    TouchChart(
        tr("步行", "Walking"), tr("千步", "thousand steps"),
        days.mapIndexed { i, v -> ChartPoint(if (range == 0) tr("周${"一二三四五六日"[i]}", listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")[i]) else tr("第 ${i + 1} 周", "Week ${i + 1}"), v) },
        { "${(it * 10).toInt() / 10f}" }, Modifier.fillMaxWidth(),
    )
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(tr("到点提醒", "Remind me"))
            Switch(remind, { remind = it })
        }
        Text(tr("亮度", "Brightness"), Modifier.padding(top = 14.dp, bottom = 8.dp), color = DzhzTheme.colors.muted)
        AppSlider(light, { light = it }, enabled = remind)
    }
    PillButton(tr("设提醒", "Set a reminder"), openSheet, Modifier.fillMaxWidth(), primary = true)
}

@Composable
private fun ShowcaseDock(modifier: Modifier) {
    var at by remember { mutableIntStateOf(0) }
    val icons = listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.Person)
    GlassBottomTabs(
        icons.mapIndexed { i, icon -> GlassTab(i) { selected -> Icon(icon, null, tint = if (selected) DzhzTheme.colors.accent else DzhzTheme.colors.ink) } },
        at, { at = it }, modifier.padding(bottom = 6.dp), maxWidth = 260.dp,
    )
}

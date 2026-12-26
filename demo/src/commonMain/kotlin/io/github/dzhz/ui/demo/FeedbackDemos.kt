package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.feedback.ClosedState
import io.github.dzhz.ui.feedback.DropRefresh
import io.github.dzhz.ui.feedback.EmptyState
import io.github.dzhz.ui.feedback.ErrorState
import io.github.dzhz.ui.feedback.LineEnd
import io.github.dzhz.ui.feedback.LoadingArc
import io.github.dzhz.ui.feedback.LoadingState
import io.github.dzhz.ui.feedback.MorphingLoader
import io.github.dzhz.ui.feedback.ProgressLine
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.lists.PreferenceItem
import io.github.dzhz.ui.motion.SkeletonList
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners
import kotlinx.coroutines.delay

internal val FeedbackDemos: List<Demo> = listOf(
    Demo("loading", "加载", "Loading", DemoGroup.Feedback) { LoadingDemo() },
    Demo("page-states", "页面状态", "Page states", DemoGroup.Feedback) { PageStatesDemo() },
    Demo("progress-line", "长条进度", "Progress line", DemoGroup.Feedback) { ProgressLineDemo() },
    Demo("drop-refresh", "圆钮下拉刷新", "Drop refresh", DemoGroup.Feedback, full = true) { DropRefreshDemo() },
    Demo("pull-to-refresh", "顶栏页的下拉刷新", "Pull to refresh", DemoGroup.Feedback, full = true) { PullToRefreshDemo() },
)

@Composable
private fun LoadingDemo() = DemoColumn(20.dp) {
    var part by remember { mutableFloatStateOf(0.4f) }
    var loading by remember { mutableStateOf(true) }
    val ink = DzhzTheme.colors.accent
    LaunchedEffect(loading) { if (loading) { delay(3500); loading = false } }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
        LoadingArc(size = 36.dp, color = ink)
        LoadingArc(size = 36.dp, color = ink, progress = { part })
        MorphingLoader()
    }
    AppSlider(part, { part = it }, Modifier.fillMaxWidth())
    Box(Modifier.fillMaxWidth().heightIn(min = 224.dp), Alignment.Center) {
        if (loading) SkeletonList(rows = 3, rowHeight = 60.dp)
        else Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card)) {
            PreferenceItem(tr("电费", "Electricity"), value = "86.40")
            PreferenceItem(tr("水费", "Water"), value = "23.10")
            PreferenceItem(tr("燃气费", "Gas"), value = "41.75")
        }
    }
    PillButton(tr("重新载入", "Reload"), { loading = true }, Modifier.fillMaxWidth(), enabled = !loading)
}

@Composable
private fun PageStatesDemo() = DemoColumn {
    var which by remember { mutableIntStateOf(0) }
    var retrying by remember { mutableStateOf(false) }
    LaunchedEffect(retrying) { if (retrying) { delay(1500); retrying = false; if (which == 1) which = 2 } }
    AppSegmentedTabs(
        listOf(tr("加载", "Loading"), tr("出错", "Error"), tr("空", "Empty"), tr("未开放", "Closed")),
        which, { which = it }, compact = true,
    )
    Box(Modifier.fillMaxWidth().height(300.dp), Alignment.Center) {
        when (which) {
            0 -> LoadingState(tr("正在载入照片…", "Loading photos…"))
            1 -> ErrorState(
                tr("网络已断开，请检查后重试", "You are offline. Check the connection and try again."),
                onRetry = { retrying = true }, retrying = retrying, title = tr("照片没有载入", "Photos did not load"),
            )
            2 -> EmptyState(tr("还没有照片", "No photos yet"), tr("拍下的照片会出现在这里", "Photos you take will appear here"))
            else -> ClosedState(tr("预订尚未开始", "Booking has not opened"), tr("每天 9:00 开放", "Opens daily at 9:00"), onRefresh = { which = 0 })
        }
    }
}

@Composable
private fun ProgressLineDemo() = DemoColumn(20.dp) {
    var progress by remember { mutableStateOf<Float?>(0.35f) }
    var running by remember { mutableStateOf(true) }
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(running, paused) {
        if (!running || paused) return@LaunchedEffect
        if (progress == null) { delay(1800); progress = 0f }
        while ((progress ?: 0f) < 1f) { delay(240); progress = ((progress ?: 0f) + 0.04f).coerceAtMost(1f) }
        running = false
    }
    val summary = when {
        !running -> tr("已完成", "Done")
        paused -> tr("已暂停", "Paused")
        progress == null -> tr("正在准备…", "Preparing…")
        else -> tr("正在下载相册", "Downloading the album")
    }
    Text(summary, Modifier.fillMaxWidth(), color = DzhzTheme.colors.muted)
    Box(Modifier.fillMaxWidth().height(20.dp), Alignment.Center) { ProgressLine(progress, flowing = true, paused = paused, whenDone = LineEnd.Tick) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(if (paused) tr("继续", "Resume") else tr("暂停", "Pause"), { paused = !paused }, Modifier.weight(1f), enabled = running)
        PillButton(tr("重新开始", "Restart"), { progress = null; paused = false; running = true }, Modifier.weight(1f), primary = true)
    }
    Text(tr("存储空间 62%", "Storage 62% full"), Modifier.fillMaxWidth(), color = DzhzTheme.colors.muted)
    ProgressLine(0.62f, height = 10.dp)
}

@Composable
private fun DropRefreshDemo() {
    var refreshing by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(12) }
    LaunchedEffect(refreshing) { if (refreshing) { delay(1400); count++; refreshing = false } }
    DropRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize().background(DzhzTheme.colors.page).windowInsetsPadding(WindowInsets.safeDrawing)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { PillButton(tr("刷新", "Refresh"), { refreshing = true }, Modifier.fillMaxWidth(), enabled = !refreshing) }
            items(count) { DemoRow(tr("第 ${count - it} 张照片", "Photo ${count - it}")) }
        }
    }
}

@Composable
private fun PullToRefreshDemo() {
    var refreshing by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(14) }
    LaunchedEffect(refreshing) { if (refreshing) { delay(1400); count++; refreshing = false } }
    val bar = rememberGlassTopAppBarScrollBehavior()
    PageScaffold(tr("账单", "Bills"), scrollBehavior = bar) { page ->
        DropRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize(), scrollBehavior = bar, topPadding = page.top) {
            LazyColumn(
                Modifier.fillMaxSize(), rememberReportedLazyListState(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = page.top + 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(count) { DemoRow(tr("第 ${count - it} 笔", "Bill ${count - it}")) }
            }
        }
    }
}

@Composable
private fun DemoRow(text: String) = Box(Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(LayerColors.card)) { PreferenceItem(text) }

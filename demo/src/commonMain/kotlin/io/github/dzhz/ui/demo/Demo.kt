package io.github.dzhz.ui.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.UiWords

/** 目录里的分组，官网侧栏同一套顺序。 */
enum class DemoGroup(val zh: String, val en: String) {
    Controls("按钮与选择", "Controls"),
    Fields("输入与搜索", "Fields"),
    Feedback("加载与提示", "Feedback"),
    Lists("列表与设置", "Lists"),
    Overlay("面板、对话框、菜单", "Overlays"),
    Page("页面与导航", "Pages"),
    Glass("玻璃", "Glass"),
    Board("卡片板与头图", "Board"),
    Motion("动效与背景", "Motion"),
    Media("图表与文档", "Media"),
}

/**
 * 一个控件的演示。[id] 就是官网那一页的文件名，网页里用 `?id=` 打开它。
 *
 * @param full 自己占满整屏（面板、底栏、页面转场这类）；false 时放在能滚动、居中限宽的一列里
 */
class Demo(
    val id: String,
    val zh: String,
    val en: String,
    val group: DemoGroup,
    val full: Boolean = false,
    val content: @Composable () -> Unit,
)

internal val LocalEnglish = staticCompositionLocalOf { false }

/** 演示里的字，中英文各一份。 */
@Composable
internal fun tr(zh: String, en: String): String = if (LocalEnglish.current) en else zh

@Composable
internal fun DemoLocale(english: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalEnglish provides english, LocalUiWords provides if (english) UiWords.English else UiWords(), content = content)

/** 画一个演示。[inset] 是四周要让开的（安卓上的顶栏、系统栏）。 */
@Composable
internal fun DemoStage(demo: Demo, inset: PaddingValues = PaddingValues(0.dp)) {
    if (demo.full) Box(Modifier.fillMaxSize()) { demo.content() }
    else Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(inset), Alignment.Center) {
        Box(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(20.dp)) { demo.content() }
    }
}

/** 演示里最常用的排法：一列，上下隔开。 */
@Composable
internal fun DemoColumn(spacing: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(spacing), Alignment.CenterHorizontally, content)

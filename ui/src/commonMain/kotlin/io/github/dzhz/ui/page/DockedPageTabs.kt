package io.github.dzhz.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import io.github.dzhz.ui.adaptive.readableWidth
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.glass.LocalOnGlassBar

/** 顶栏下沿的一排切换胶囊：挂进顶栏的 `bottomContent`，和顶栏同一套玻璃取样。 */
@Composable
fun DockedPageTabs(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) = CompositionLocalProvider(LocalOnGlassBar provides true) {
    AppSegmentedTabs(tabs = tabs, selectedTabIndex = selectedTabIndex, onTabSelected = onTabSelected, modifier = modifier.readableWidth())
}

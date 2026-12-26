package io.github.dzhz.ui.glass

import io.github.dzhz.ui.surface.floatingSurface
import io.github.dzhz.ui.overlay.elementAnchor
import io.github.dzhz.ui.overlay.LocalElementAnchor
import io.github.dzhz.ui.overlay.ElementAnchor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.MobileBarRenderer
import io.github.dzhz.ui.glass.live.NavigationItems
import io.github.dzhz.ui.glass.live.isSyntheticRelease
import io.github.dzhz.ui.page.LocalDock
import io.github.dzhz.ui.page.dockBody
import io.github.dzhz.ui.page.dockItem
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** [GlassSideBar] 有多宽。 */
val GlassSideBarWidth = 72.dp

/**
 * 竖着的玻璃导航，宽屏用，放在 [io.github.dzhz.ui.page.SideDock] 里。材质、选中块、拖动和按压与 [GlassBottomTabs] 是同一套，
 * 只是竖着排、格子里放得下名字。窗口太矮时格子跟着变矮。
 *
 * @param selectedIndex 选中那一格的序号，-1 = 一格都不高亮
 * @param anchor 同 [GlassBottomTabs] 的 `anchor`
 * @param pageBackdrop 页面内容的取样源；没有时用实底
 */
@Composable
fun GlassSideBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pageBackdrop: GlassPageBackdrop? = null,
    anchor: ElementAnchor? = null,
) {
    if (tabs.isEmpty()) return
    val dark = LocalIsDarkTheme.current
    val dock = LocalDock.current
    val cell = maxOf(60.dp, (38 + 17 * LocalDensity.current.fontScale).dp)
    val face: @Composable RowScope.(Int, Boolean) -> Unit = { index, selected ->
        Row(Modifier.dockItem(index, tabs.size), verticalAlignment = Alignment.CenterVertically) { with(tabs[index]) { content(selected) } }
    }
    val renderer = remember(pageBackdrop) { pageBackdrop?.createBarBackdrop() as? MobileBarRenderer }
    BoxWithConstraints(if (anchor == null) modifier else modifier.elementAnchor(anchor)) {
        val size = DpSize(GlassSideBarWidth, minOf(cell * tabs.size, maxHeight) * (dock?.length ?: 1f))
        if (renderer == null) Box(Modifier.size(size).dockBody().floatingSurface(ContinuousCapsule)) {
            NavigationItems(tabs.size, selectedIndex, dark, face, onTabSelected, { it.isSyntheticRelease() }, vertical = true)
        } else CompositionLocalProvider(LocalElementAnchor provides anchor) { renderer.Surface(dark) { surface ->
            Box(Modifier.size(size).dockBody().then(surface.row)) {
                surface.menu(size) { NavigationItems(tabs.size, selectedIndex, dark, face, onTabSelected, surface.isCancelled, vertical = true) }
            }
        } }
    }
}

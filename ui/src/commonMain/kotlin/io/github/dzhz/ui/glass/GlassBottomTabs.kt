package io.github.dzhz.ui.glass

import io.github.dzhz.ui.surface.floatingFill
import io.github.dzhz.ui.overlay.elementAnchorSurface
import io.github.dzhz.ui.overlay.elementAnchor
import io.github.dzhz.ui.overlay.PublishSolid
import io.github.dzhz.ui.overlay.LocalElementAnchor
import io.github.dzhz.ui.overlay.ElementAnchor
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.surface.floatingSurface
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.glass.live.MobileGlassNavigation
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * 底栏的一格。
 *
 * @param key 稳定标识，一般传 tab 的枚举值本身，方便调用方在 [GlassBottomTabs] 的 `onTabSelected` 里反查。
 * @param content 格子内容，横排。`selected` 含拖动时的预选。
 */
class GlassTab(
    val key: Any,
    val content: @Composable RowScope.(selected: Boolean) -> Unit,
)

/**
 * 悬浮玻璃底栏：整条交给 `NavigationBar`（材质、投影、拖动形变、融球）。
 *
 * 画不出玻璃时（没有显卡加速，或没给采样源）换成同样大小的实底胶囊，点按和拖动都一样。
 *
 * @param anchor 这条栏要变成别的东西（`DockSheet`）时给：报告位置、交出外观，变的时候由对方画
 * @param selectedIndex 选中那一格的序号。**-1 = 一格都不高亮**（当前页不属于任何一格时就是这样）。
 */
@Composable
fun GlassBottomTabs(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = Dp.Infinity,
    capsuleModifier: Modifier = Modifier,
    anchor: ElementAnchor? = null,
) {
    if (tabs.isEmpty()) return
    CompositionLocalProvider(LocalElementAnchor provides anchor) {
        BottomTabs(tabs, selectedIndex, onTabSelected, modifier, maxWidth, if (anchor == null) capsuleModifier else capsuleModifier.elementAnchor(anchor))
    }
}

@Composable
private fun BottomTabs(tabs: List<GlassTab>, selectedIndex: Int, onTabSelected: (Int) -> Unit, modifier: Modifier, maxWidth: Dp, capsuleModifier: Modifier) {
    val glassBackdrop = LocalGlassBarBackdrop.current
    if (glassBackdrop != null && glassBarSupported) {
        GlassBottomBar(glassBackdrop, tabs, selectedIndex, onTabSelected, modifier, maxWidth, capsuleModifier)
        return
    }
    val anchor = LocalElementAnchor.current
    val picture = rememberGraphicsLayer()
    anchor?.PublishSolid(floatingFill) { Canvas(Modifier.fillMaxSize()) { drawLayer(picture) } }
    MobileGlassNavigation(
        modifier, WindowInsets.tappableElement, tabs.size, selectedIndex, LocalIsDarkTheme.current,
        itemContent = { index, selected -> tabs[index].content(this, selected) },
        onSelection = onTabSelected, menuMaxWidth = maxWidth, capsuleModifier = capsuleModifier,
        rowSurface = Modifier.elementAnchorSurface(anchor).floatingSurface(ContinuousCapsule),
    ) { size, items ->
        Box(Modifier.size(size).drawWithContent { picture.record { this@drawWithContent.drawContent() }; drawLayer(picture) }) {
            CompositionLocalProvider(LocalElementAnchor provides null) { items() }
        }
    }
}

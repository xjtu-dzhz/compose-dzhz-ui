package io.github.dzhz.ui.controls

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.GlassFloatingRenderer
import io.github.dzhz.ui.glass.live.GlassSegmentedControlDefaults
import io.github.dzhz.ui.glass.live.LocalGlassToolbarBackdrop
import io.github.dzhz.ui.glass.live.SegmentedControl
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 页面级分段选择器：玻璃的胶囊分段控件（玻璃的 `SegmentedControl` 的移植）。
 *
 * 外观是「一枚圆角轨道 + 底下白色滑块」：滑块跟着选中项滑、拖过新项就切，宽度按标签自然宽度分配、
 * 放不下时截断长标签；`compact` 用 32dp / 2dp 的紧凑预设（原版 `small`）。
 * 画不了玻璃的设备退回同样式样的普通绘制版本。
 *
 * [embedded]：已经放在卡片里时用，左右少让一点、上下留白（见下面的边距注释）。
 */
@Composable
fun AppSegmentedTabs(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    compact: Boolean = false,
    /** 已选中的那一格再点是否也回调 [onTabSelected]（默认不回调；这一格要弹出自己的菜单时用）。 */
    reselectable: Boolean = false,
    enabled: Boolean = true,
) {
    if (tabs.isEmpty()) return
    // 和页面卡片的外边距对齐：轨道左右各让 16dp，正好压在下方卡片的边缘上；
    // embedded（已经在卡片里）让 12dp、上下再留 10dp——让得再少，轨道的灰和卡片外的页面底色
    // 在圆角处就连成一片，看着像卡片缺了一角。上下那点留白就是卡片里的呼吸空间。
    // compact（壁纸编辑器的表格）由外层自己给边距。
    val inset = when {
        compact -> 0.dp
        embedded -> 12.dp
        else -> 16.dp
    }
    val vertical = if (embedded) 10.dp else 0.dp
    GlassSegmentedTabs(
        labels = tabs,
        selectedIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex),
        onSelected = onTabSelected,
        modifier = modifier.padding(horizontal = inset, vertical = vertical).fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else 0.42f },
        small = compact,
        reselectable = reselectable,
        enabled = enabled,
    )
}

/**
 * 原版分段选择器：顶栏里采顶栏那层表面（透明模糊），
 * 卡片 / 弹层里没有采样源时走普通填色外观；renderer 建不起来也退回普通填色。
 */
@Composable
private fun GlassSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier,
    small: Boolean,
    reselectable: Boolean,
    enabled: Boolean,
) {
    val toolbar = LocalGlassToolbarBackdrop.current
    val tone = LocalSkinTone.current
    val renderer = remember(toolbar) {
        if (toolbar == null || !glassEffectsSupported) null else runCatching { GlassFloatingRenderer.standalone() }.getOrNull()
    }
    SegmentedControl(
        modifier = modifier,
        labels = labels,
        selectedIndex = selectedIndex,
        onSelected = onSelected,
        backdrop = if (renderer != null) toolbar else null,
        dark = LocalIsDarkTheme.current,
        small = small,
        reselectable = reselectable,
        enabled = enabled,
        renderer = renderer,
        containerColor = tone?.ink?.copy(alpha = if (tone.dark) 0.12f else 0.08f) ?: GlassSegmentedControlDefaults.containerColor(LocalIsDarkTheme.current),
        indicatorColor = tone?.let { if (it.dark) it.accent.copy(alpha = 0.34f) else it.card } ?: GlassSegmentedControlDefaults.indicatorColor(LocalIsDarkTheme.current),
    )
}

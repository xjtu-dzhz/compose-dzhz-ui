package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.glass.live.LocalGlassDarkTheme
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.glass.menu.GlassMenuItem
import io.github.dzhz.ui.glass.menu.Menu
import io.github.dzhz.ui.glass.menu.glassMenuAnchor
import io.github.dzhz.ui.glass.menu.rememberGlassMenuAnchor
import io.github.dzhz.ui.lists.PreferenceItem
import io.github.dzhz.ui.lists.PreferenceSpec
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 设置里的下拉单选行。
 *
 * 菜单用 [Menu]（毛玻璃材质、开合动画），用默认的触点模式——从这一行按下的位置长出来；
 * 画不了玻璃的设备用窗口快照毛玻璃那一版（[MenuMorph.FromRow]），从这一行展开。
 */
@Composable
fun AppDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
) {
    if (!glassEffectsSupported) return DropdownPreferenceLegacy(
        title, items, selectedIndex, onSelectedIndexChange, modifier, summary, enabled, startAction,
    )
    var open by remember { mutableStateOf(false) }
    // 当前值：菜单展开时淡掉，收起时等菜单缩回去才回来
    val valueAlpha by animateFloatAsState(
        if (open) 0f else 1f,
        if (open) tween(160) else tween(260, delayMillis = 160),
        label = "dropdownValue",
    )
    val anchor = rememberGlassMenuAnchor()
    val entries = remember(items, selectedIndex) {
        items.mapIndexed { index, text -> GlassMenuItem(value = index, text = text, selected = index == selectedIndex) }
    }
    Box(modifier.glassMenuAnchor(anchor)) {
        DropdownPreferenceRow(
            title = title,
            summary = summary,
            enabled = enabled,
            startAction = startAction,
            value = items.getOrNull(selectedIndex).orEmpty(),
            valueAlpha = valueAlpha,
            holdDown = open,
            onClick = { anchor.open { open = true } },
        )
        // 菜单跟应用的深浅色模式走，和顶栏按钮同一套口径。
        CompositionLocalProvider(LocalGlassDarkTheme provides LocalIsDarkTheme.current) {
            Menu(
                expanded = open,
                onDismissRequest = { open = false },
                items = entries,
                onItemClick = { item ->
                    open = false
                    onSelectedIndexChange(item.value)
                },
                anchor = anchor,
            )
        }
    }
}

/** 行本体：右侧是当前值和展开箭头，菜单展开时淡出。两端共用。 */
@Composable
internal fun DropdownPreferenceRow(
    title: String,
    summary: String?,
    enabled: Boolean,
    startAction: (@Composable () -> Unit)?,
    value: String,
    valueAlpha: Float,
    holdDown: Boolean,
    onClick: () -> Unit,
) {
    // 用主色，看得出这里能改
    val muted = if (enabled) DzhzTheme.colors.accent else DzhzTheme.colors.muted
    PreferenceItem(
        title = title,
        summary = summary,
        icon = startAction,
        enabled = enabled,
        onClick = onClick,
        trailing = {
            Row(
                Modifier.graphicsLayer { alpha = valueAlpha },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    value,
                    fontSize = PreferenceSpec.valueSize,
                    color = muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = PreferenceSpec.valueMaxWidth - 20.dp),
                    textAlign = TextAlign.End,
                )
                Spacer(Modifier.size(4.dp))
                Icon(
                    Glyphs.ExpandBoth,
                    contentDescription = null,
                    tint = muted,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
    )
}

/** 画不了玻璃的设备：菜单从这一行右侧展开（窗口快照毛玻璃）。 */
@Composable
internal fun DropdownPreferenceLegacy(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier,
    summary: String?,
    enabled: Boolean,
    startAction: (@Composable () -> Unit)?,
) {
    var open by remember { mutableStateOf(false) }
    // 当前值：菜单展开时淡掉，收起时等菜单缩回去才回来
    val valueAlpha by animateFloatAsState(
        if (open) 0f else 1f,
        if (open) tween(160) else tween(260, delayMillis = 160),
        label = "dropdownValue",
    )
    Box(modifier) {
        DropdownPreferenceRow(
            title = title,
            summary = summary,
            enabled = enabled,
            startAction = startAction,
            value = items.getOrNull(selectedIndex).orEmpty(),
            valueAlpha = valueAlpha,
            holdDown = open,
            onClick = { open = true },
        )
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }, morph = MenuMorph.FromRow) {
            items.forEachIndexed { index, item -> option(item, selected = index == selectedIndex) { onSelectedIndexChange(index) } }
        }
    }
}

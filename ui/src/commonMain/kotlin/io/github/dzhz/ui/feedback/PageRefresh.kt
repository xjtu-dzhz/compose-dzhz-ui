package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.LocalScrollReportActive

/**
 * 本页能不能刷新、怎么刷新：[DropRefresh] 填进来，[io.github.dzhz.ui.glass.PageScaffold] 据此在顶栏右侧放刷新按钮。
 * 只在指针档提供，触屏档恒为 null。
 */
@Stable
class PageRefresh {
    private val actions = mutableStateListOf<() -> Unit>()

    /** 最后登记的那一块（翻页器里只有选中的页会登记）。 */
    val action: (() -> Unit)? get() = actions.lastOrNull()

    internal fun add(action: () -> Unit) {
        actions += action
    }

    internal fun remove(action: () -> Unit) {
        actions -= action
    }
}

val LocalPageRefresh = staticCompositionLocalOf<PageRefresh?> { null }

@Composable
internal fun ProvidePageRefresh(onRefresh: () -> Unit) {
    val slot = LocalPageRefresh.current ?: return
    if (!LocalScrollReportActive.current) return
    val current by rememberUpdatedState(onRefresh)
    DisposableEffect(slot) {
        val action = { current() }
        slot.add(action)
        onDispose { slot.remove(action) }
    }
}

/** 顶栏上的刷新按钮，键鼠操作时代替下拉。 */
@Composable
fun RefreshActionButton(onRefresh: () -> Unit) {
    GlassToolbarActionButton(onClick = onRefresh) {
        Icon(
            Glyphs.Refresh,
            contentDescription = LocalUiWords.current.refresh,
            tint = DzhzTheme.colors.ink,
            modifier = Modifier.size(22.dp),
        )
    }
}

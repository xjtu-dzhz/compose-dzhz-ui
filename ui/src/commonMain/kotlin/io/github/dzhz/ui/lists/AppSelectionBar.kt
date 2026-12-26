package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.LocalWallpaperBackdrop
import io.github.dzhz.ui.glass.LocalGlassStyle
import io.github.dzhz.ui.glass.LocalTabBottomPadding
import io.github.dzhz.ui.glass.live.GlassFloatingToolbar
import io.github.dzhz.ui.glass.live.GlassFloatingToolbarDefaults
import io.github.dzhz.ui.glass.live.GlassToolbarItem
import io.github.dzhz.ui.glass.liveSource
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.page.reportBottomDock
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 操作条里的一颗按钮，见 [GlassToolbarItem]。 */
typealias SelectionAction<T> = GlassToolbarItem<T>

/** 操作条连上下边距占的高度，显示时列表底部多让这么多。 */
private val BarReserve = GlassFloatingToolbarDefaults.height + 32.dp

/**
 * 多选页面的外壳：[selecting] 为真时底部弹出一条胶囊，放「已选几项」和对选中内容的操作。
 *
 * - [actions] 变了图标弹进弹出；窄屏放不下的自动收进「更多」。做不了的传 `enabled = false`，不要临时拿掉。
 * - [content] 里的列表按 `tabContentPadding` 留底，操作条出来时会自动多让一截。
 */
@Composable
fun <T : Any> AppSelectionBarHost(
    selecting: Boolean,
    status: String?,
    actions: List<SelectionAction<T>>,
    onAction: (T) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val outer = LocalTabBottomPadding.current
    // 操作条采它底下的列表，不能采把自己也录进去的那一层，所以自己录一份
    val page = if (LocalGlassStyle.current) rememberGlassPageBackdrop(LocalWallpaperBackdrop.current) else null
    val surface = DzhzTheme.colors.page
    if (page != null && LocalWallpaperBackdrop.current == null) SideEffect { page.setBase(surface) }
    Box(modifier) {
        Box(page?.recordInto(Modifier) ?: Modifier) {
            CompositionLocalProvider(LocalTabBottomPadding provides if (selecting) outer + BarReserve else outer, content = content)
        }
        GlassFloatingToolbar(
            items = actions,
            onItemClick = onAction,
            visible = selecting,
            backdrop = page.liveSource(),
            status = status,
            dark = LocalIsDarkTheme.current,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(bottom = outer).padding(vertical = 16.dp).reportBottomDock(selecting),
        )
    }
}

// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.round
import androidx.compose.ui.window.PopupProperties
import io.github.dzhz.ui.platform.LocalTouchExploration

@Composable
internal actual fun rememberGlassHostWindow(): GlassHostWindow {
    val window = LocalWindowInfo.current
    return remember(window) { SceneHostWindow(window) }
}

/** 弹窗和页面画在同一块画布上：整个窗口都能放，坐标也是同一套。 */
private class SceneHostWindow(private val window: WindowInfo) : GlassHostWindow {
    override val visibleFrame: IntRect?
        get() = window.containerSize.takeIf { it != IntSize.Zero }?.let { IntRect(IntOffset.Zero, it) }

    override fun originOf(coordinates: LayoutCoordinates): IntOffset = coordinates.positionInWindow().round()
}

@Composable
internal actual fun rememberTouchExploration(): () -> Boolean {
    val enabled = rememberUpdatedState(LocalTouchExploration.current)
    return remember { { enabled.value } }
}

internal actual fun PopupProperties.withMenuInput(expanded: Boolean): PopupProperties = PopupProperties(
    focusable = expanded && focusable,
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    clippingEnabled = clippingEnabled,
)

internal actual fun Modifier.menuGestureExclusion(properties: PopupProperties): Modifier = this

internal actual val glassLayersAreRasterized: Boolean = false

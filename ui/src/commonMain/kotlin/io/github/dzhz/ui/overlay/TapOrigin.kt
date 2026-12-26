package io.github.dzhz.ui.overlay

import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp

/**
 * 「点谁，对话框就从谁那儿长出来」：库里的按钮、图标按钮、文字按钮、能点的卡片都挂上它。
 * 点下去的当口把自己记到宿主上，[RoundDialog] 若就是这一下打开的、又没指定 `anchor`，就从它这里长出来，收起时缩回去。
 * 等网络回来才弹的、程序自己弹的，那时宿主上已经没有记着谁，照旧弹在中间。
 *
 * 平时只听一下有没有手指按下，按过才开始录自己的样子，一屏几十颗按钮不白录。
 */
@Stable
internal class TapOrigin(val modifier: Modifier, val anchor: ElementAnchor?, private val host: OverlayHostState?) {
    fun wrap(onClick: () -> Unit): () -> Unit = if (host == null || anchor == null) onClick else ({
        host.tapped = anchor
        onClick()
    })
}

/** 对话框自己的按钮不算来处：它们跟着对话框一起收走了，再开的那个没处可缩。 */
internal val LocalTapOrigins = staticCompositionLocalOf { true }

@Composable
internal fun rememberTapOrigin(corner: Dp, enabled: Boolean = true): TapOrigin {
    val host = rememberOverlayHost()
    if (host == null || !enabled || !LocalTapOrigins.current) return NoOrigin
    var touched by remember { mutableStateOf(false) }
    val watch = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            touched = true
        }
    }
    if (!touched) return remember(host) { TapOrigin(watch, null, host) }
    val anchor = rememberElementAnchor()
    return TapOrigin(watch.morphSource(anchor, cornerRadius = corner, smoothCorners = true), anchor, host)
}

private val NoOrigin = TapOrigin(Modifier, null, null)

/** 记着的那个只活到这次点击引起的刷新画完：之后再弹的就不是它打开的了。由宿主挂着。 */
@Composable
internal fun ForgetTapped(host: OverlayHostState) {
    val tapped = host.tapped ?: return
    LaunchedEffect(tapped) {
        repeat(2) { withFrameNanos { } }
        if (host.tapped === tapped) host.tapped = null
    }
}

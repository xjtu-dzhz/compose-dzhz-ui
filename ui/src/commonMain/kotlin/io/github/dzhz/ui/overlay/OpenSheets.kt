package io.github.dzhz.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.github.dzhz.ui.page.LocalPageVisible

/**
 * 一个窗口里此刻开着几个底部面板（[RoundSheet]、[ElementSheet]），见 [OverlayHostState.sheets]。
 *
 * 面板画在页面和底栏上面，画在底下的提示会被它盖住。要不要改到面板上面去说（见 [AboveOverlays]）、还是先不说，由应用看这里决定。
 * 所在页面被切走时不算开着；切回来还开着会再算上。
 */
@Stable
class OpenSheets internal constructor() {
    private var count by mutableIntStateOf(0)
    private var windowCount by mutableIntStateOf(0)

    /** 至少开着一个。 */
    val anyOpen: Boolean get() = count > 0

    /** 有一个是另开窗口画的，这个窗口里的东西全在它下面：提醒先留着，等它关了再说。 */
    val anyWindowOpen: Boolean get() = windowCount > 0

    internal fun add(by: Int, separateWindow: Boolean) {
        count += by
        if (separateWindow) windowCount += by
    }
}

/** 让 [show] 为真的这段时间算作开着一个面板。自己画底部面板的才需要，库里的两种已经带着。[separateWindow] 是不是另开了一个窗口。 */
@Composable
fun TrackOpenSheet(show: Boolean, separateWindow: Boolean = false) {
    val tracked = show && LocalPageVisible.current.value
    // 可能是在对话框这类小窗口里打开的，外面那些窗口同样被它盖着
    val host = LocalOverlayHost.current
    DisposableEffect(host, tracked, separateWindow) {
        val hosts = if (tracked) generateSequence(host) { it.outer }.toList() else emptyList()
        hosts.forEach { it.sheets.add(1, separateWindow) }
        onDispose { hosts.forEach { it.sheets.add(-1, separateWindow) } }
    }
}

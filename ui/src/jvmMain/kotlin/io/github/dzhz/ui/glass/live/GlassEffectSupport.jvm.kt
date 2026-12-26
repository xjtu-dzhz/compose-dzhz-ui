// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 桌面窗口此刻有没有显卡加速，由桌面入口按窗口实际用上的渲染后端登记。
 * 没登记就当软件渲染：离屏截图和测试都走 CPU，一帧流动头图要几百毫秒。
 */
object DesktopGraphics {
    var accelerated by mutableStateOf(false)
}

actual val glassEffectsSupported: Boolean get() = DesktopGraphics.accelerated

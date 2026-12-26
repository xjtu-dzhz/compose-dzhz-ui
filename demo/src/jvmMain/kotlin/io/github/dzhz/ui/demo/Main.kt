package io.github.dzhz.ui.demo

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.dzhz.ui.demo.app.ShowApp
import io.github.dzhz.ui.glass.live.DesktopGraphics
import java.util.Locale
import org.jetbrains.skiko.GraphicsApi

/** 展示应用的桌面入口：`./gradlew :demo:run`。 */
fun main() = application {
    Window(::exitApplication, rememberWindowState(size = DpSize(1100.dp, 760.dp)), title = "dzhz-ui") {
        // 窗口真用上显卡时才画玻璃；运行中换了渲染方式也跟着变
        DisposableEffect(window) {
            fun sync() {
                DesktopGraphics.accelerated = window.renderApi !in setOf(GraphicsApi.UNKNOWN, GraphicsApi.SOFTWARE_FAST, GraphicsApi.SOFTWARE_COMPAT)
            }
            window.onRenderApiChanged(::sync)
            sync()
            onDispose { }
        }
        ShowApp(english = Locale.getDefault().language != "zh")
    }
}

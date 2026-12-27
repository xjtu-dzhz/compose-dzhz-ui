@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class, kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.demo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.ComposeArkUIViewController
import io.github.dzhz.ui.demo.app.ShowApp
import io.github.dzhz.ui.platform.ProvideOhosWindow
import kotlinx.coroutines.initMainHandler
import platform.ArkTS.ArkTS_Napi_NativeModule.napi_env
import platform.ArkTS.ArkTS_Napi_NativeModule.napi_value

/** 展示应用的鸿蒙入口，外壳在 `demo-ohos/host`。 */
@CName("MainArkUIViewController")
fun mainController(env: napi_env, windowId: Int, hasVibrator: Boolean): napi_value {
    initMainHandler(env)
    return ComposeArkUIViewController(env) {
        val window = LocalWindowInfo.current
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalWindowInfo provides remember(window, density) { SizedWindowInfo(window, density) },
            LocalHapticFeedback provides if (hasVibrator) LocalHapticFeedback.current else NoVibrator,
        ) {
            ProvideOhosWindow(windowId) {
                ShowApp(english = Locale.current.language != "zh")
            }
        }
    }
}

private object NoVibrator : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** 这一版移植只更新窗口的像素尺寸，按 dp 的一直是零，面板会没有高度；缺的时候自己换算。 */
private class SizedWindowInfo(private val source: WindowInfo, private val density: Density) : WindowInfo by source {
    override val containerDpSize: DpSize
        get() {
            val dp = source.containerDpSize
            if (dp.isSpecified && dp.width.value > 0f && dp.height.value > 0f) return dp
            val px = source.containerSize
            return with(density) { DpSize(px.width.toDp(), px.height.toDp()) }
        }
}

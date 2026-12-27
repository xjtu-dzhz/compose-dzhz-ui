@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.SystemBarProperties
import androidx.compose.ui.window.setWindowSystemBarProperties
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.ArkUI.WindowManager.OH_WindowManager_GetWindowProperties
import platform.ArkUI.WindowManager.OH_WindowManager_SetWindowKeepScreenOn
import platform.ArkUI.WindowManager.WindowManager_WindowProperties

/** 每个主窗口在 DzhzTheme 外包一层。windowId 来自 ArkTS 的 getWindowProperties().id。 */
@Composable
fun ProvideOhosWindow(windowId: Int, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val feedback = LocalHapticFeedback.current
    val window = remember(windowId, context, feedback) {
        MobileWindow(
            feedback = feedback,
            lightIcons = { light ->
                setWindowSystemBarProperties(context, SystemBarProperties(
                    statusBarColor = "#00000000",
                    statusBarContentColor = if (light) "#FFFFFFFF" else "#FF000000",
                ))
            },
            isKeepScreenOn = {
                memScoped {
                    val props = alloc<WindowManager_WindowProperties>()
                    if (OH_WindowManager_GetWindowProperties(windowId, props.ptr) == 0) props.isKeepScreenOn else null
                }
            },
            keepScreenOn = { OH_WindowManager_SetWindowKeepScreenOn(windowId, it) == 0 },
        )
    }
    LifecycleStartEffect(window) {
        window.setVisible(true)
        onStopOrDispose { window.setVisible(false) }
    }
    CompositionLocalProvider(LocalSkikoWindow provides window, content = content)
}

internal actual fun defaultSkikoWindow(): SkikoWindow? = null

@Composable
internal actual fun systemReducesMotion(): Boolean = false

/** 遮不住系统截屏：要防截屏的页面，由外壳给窗口开隐私模式。 */
actual fun Modifier.sensitive(): Modifier = this

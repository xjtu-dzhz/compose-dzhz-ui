package io.github.dzhz.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import io.github.dzhz.ui.platform.LocalSkikoWindow
import io.github.dzhz.ui.platform.defaultSkikoWindow

@Composable
actual fun PlatformSystemBars(darkTheme: Boolean) {
    val window = LocalSkikoWindow.current ?: defaultSkikoWindow() ?: return
    LaunchedEffect(window, darkTheme) { window.setSystemBars(darkTheme) }
}

@Composable
actual fun LightStatusBarIcons(light: Boolean) {
    if (!light) return
    val window = LocalSkikoWindow.current ?: defaultSkikoWindow() ?: return
    DisposableEffect(window) {
        val release = window.acquireLightStatusBarIcons()
        onDispose { release() }
    }
}

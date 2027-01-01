package io.github.dzhz.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.dzhz.ui.nav.OutsidePages
import io.github.dzhz.ui.platform.LocalSkikoWindow

@Composable
actual fun ImmersiveDialog(onDismissRequest: () -> Unit, lightSystemBars: Boolean, content: @Composable () -> Unit) {
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false)) {
        val window = LocalSkikoWindow.current
        if (!lightSystemBars && window != null) {
            DisposableEffect(window) {
                val release = window.acquireLightStatusBarIcons()
                onDispose { release() }
            }
        }
        OutsidePages(content)
    }
}

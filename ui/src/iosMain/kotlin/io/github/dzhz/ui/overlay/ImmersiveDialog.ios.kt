package io.github.dzhz.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun ImmersiveDialog(onDismissRequest: () -> Unit, lightSystemBars: Boolean, content: @Composable () -> Unit) =
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false), content)

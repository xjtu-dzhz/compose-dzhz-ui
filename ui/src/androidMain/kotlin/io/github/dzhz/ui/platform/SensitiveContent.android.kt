package io.github.dzhz.ui.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.sensitiveContent

actual fun Modifier.sensitive(): Modifier = sensitiveContent()

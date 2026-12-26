package io.github.dzhz.ui.background

import androidx.compose.ui.Modifier
import io.github.dzhz.ui.glass.live.glassEffectsSupported

actual val shaderFrameRate: Modifier? get() = if (glassEffectsSupported) Modifier else null

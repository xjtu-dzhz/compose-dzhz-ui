package io.github.dzhz.ui.components

import androidx.compose.ui.Modifier
import io.github.dzhz.ui.glass.coui.couiEffectsSupported

internal actual val liquidShaderFrameRate: Modifier? get() = if (couiEffectsSupported) Modifier else null

package io.github.dzhz.ui.background

import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.preferredFrameRate
import io.github.dzhz.ui.glass.live.glassEffectsSupported

actual val shaderFrameRate: Modifier? =
    if (glassEffectsSupported) Modifier.preferredFrameRate(FrameRateCategory.Normal) else null

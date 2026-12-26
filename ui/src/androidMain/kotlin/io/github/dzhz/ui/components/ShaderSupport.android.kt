package io.github.dzhz.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.preferredFrameRate
import io.github.dzhz.ui.glass.coui.couiEffectsSupported

internal actual val liquidShaderFrameRate: Modifier? =
    if (couiEffectsSupported) Modifier.preferredFrameRate(FrameRateCategory.Normal) else null

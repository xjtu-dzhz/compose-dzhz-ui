package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RenderEffect

// Android 沿用原有的图层变换。
internal actual fun cardPageTransform(scale: Float, offset: Offset): RenderEffect? = null

package io.github.dzhz.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize

internal actual val preblurBackdropSupported: Boolean = false

@Composable
internal actual fun rememberPreblurredBackdrop(): PreblurredBackdrop = remember { PreblurredBackdrop() }

internal actual class PreblurredBackdrop actual constructor() {
    actual val isReady: Boolean = false
    actual val sharpBitmap: ImageBitmap? = null
    actual val blurredBitmap: ImageBitmap? = null
    actual val blurredWidth: Int = 0
    actual val blurredHeight: Int = 0

    actual fun ensureBaked(
        drawScope: DrawScope,
        size: IntSize,
        background: Color,
        blurRadiusPx: Float,
        downscale: Float,
        recordContent: DrawScope.() -> Unit,
    ): Boolean = false

    actual fun drawSharp(drawScope: DrawScope) = Unit

    actual fun drawBlurred(drawScope: DrawScope, alpha: Float) = Unit

    actual fun release() = Unit
}

package io.github.dzhz.ui.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize

internal actual val skiaPixelLimit: Long = Long.MAX_VALUE

actual fun decodeImage(bytes: ByteArray, size: IntSize, maxDim: Int): ImageBitmap? = decodeImageFull(bytes)

/** Web 侧：skiko 没有 `inSampleSize` ⇒ 全尺寸解码（见 expect）。 */
actual fun decodeImageDownToWidth(
    bytes: ByteArray,
    size: IntSize,
    wantWidthPx: Int,
    halveSample: Boolean,
): ImageBitmap? = decodeImageFull(bytes)


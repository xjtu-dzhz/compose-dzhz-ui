package io.github.dzhz.ui.background

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** 把裁好的位图压成 WebP 字节；失败返回 null。 */
expect fun encodeHeroImage(bitmap: ImageBitmap): ByteArray?

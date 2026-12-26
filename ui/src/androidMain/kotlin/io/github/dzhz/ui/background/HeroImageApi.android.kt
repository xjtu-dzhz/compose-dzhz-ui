package io.github.dzhz.ui.background

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import java.io.ByteArrayOutputStream

actual fun encodeHeroImage(bitmap: ImageBitmap): ByteArray? = runCatching {
    val out = ByteArrayOutputStream()
    check(bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.WEBP_LOSSY, 86, out)) { "WebP 编码失败" }
    out.toByteArray()
}.getOrNull()

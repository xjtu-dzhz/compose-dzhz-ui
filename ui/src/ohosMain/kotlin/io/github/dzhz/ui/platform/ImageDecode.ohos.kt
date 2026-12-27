package io.github.dzhz.ui.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.EncodedOrigin
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.jetbrains.skia.impl.use

internal actual val skiaPixelLimit: Long = 64_000_000L

/** Image Kit 按编码的方向缩放。旋转或镜像过的照片、非 sRGB 色彩交给原来的 Skia 管线。 */
private fun Image.jpegThumbnail(bytes: ByteArray, outW: Int, outH: Int): ImageBitmap? {
    if (bytes.size < 3 || bytes[0] != 0xff.toByte() || bytes[1] != 0xd8.toByte() || bytes[2] != 0xff.toByte()) return null
    return try {
        if (colorSpace?.isSRGB == false) return null
        val origin = Data.makeFromBytes(bytes).use { data -> Codec.makeFromData(data).use { it.encodedOrigin } }
        if (origin != EncodedOrigin.TOP_LEFT) return null
        decodeOhosJpeg(bytes, outW, outH)?.asComposeImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun Image.render(bytes: ByteArray, scale: Double): ImageBitmap {
    require(scale > 0)
    if (scale >= 1) return toComposeImageBitmap()
    val outW = (width * scale).roundToInt().coerceIn(1, width)
    val outH = (height * scale).roundToInt().coerceIn(1, height)
    // Skia 此时只读了元数据。小图不值得另起解码器，有透明通道的格式也留给 Skia。
    if (scale <= 0.5 && width.toLong() * height >= 1_000_000) {
        jpegThumbnail(bytes, outW, outH)?.let { return it }
    }
    return Surface.makeRasterN32Premul(outW, outH).use { surface ->
        val from = Rect.makeWH(width.toFloat(), height.toFloat())
        // 缩得多时只取最近几个像素会发花，带上 mipmap
        val sampling = FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR)
        surface.canvas.drawImageRect(this, from, Rect.makeWH(outW.toFloat(), outH.toFloat()), sampling, null, true)
        surface.makeImageSnapshot().use { it.toComposeImageBitmap() }
    }
}

/** 长边压到 [maxDim] 以内再留下，手机原图不会整张占着内存。 */
actual fun decodeImage(bytes: ByteArray, size: IntSize, maxDim: Int): ImageBitmap? = decodeSkia(bytes) { image ->
    image.render(bytes, maxDim.toDouble() / maxOf(image.width, image.height))
}

actual fun decodeImageDownToWidth(
    bytes: ByteArray,
    size: IntSize,
    wantWidthPx: Int,
    halveSample: Boolean,
): ImageBitmap? = decodeSkia(bytes) { image ->
    // 0 表示还不知道要多宽，照原尺寸解
    val width = if (wantWidthPx <= 0) image.width.toLong() else wantWidthPx.toLong() * if (halveSample) 2 else 1
    image.render(bytes, width.toDouble() / image.width)
}

/** 编成 PNG，导出图片用；编不出来是 null。 */
fun ImageBitmap.toPngBytes(): ByteArray? = runCatching {
    Image.makeFromBitmap(asSkiaBitmap()).use { image ->
        image.encodeToData(EncodedImageFormat.PNG)?.use { it.bytes }
    }
}.getOrNull()

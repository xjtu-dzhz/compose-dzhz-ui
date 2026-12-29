package io.github.dzhz.ui.platform

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize

/** 只读图片的宽高，不解码。 */
expect fun decodeImageSize(bytes: ByteArray): IntSize?

/** 按 [maxDim] 上限降采样解码一张图。[size] 是 [decodeImageSize] 刚读出来的尺寸。 */
expect fun decodeImage(bytes: ByteArray, size: IntSize, maxDim: Int): ImageBitmap?

/** 全尺寸解码一张可绘制的图。 */
expect fun decodeImageFull(bytes: ByteArray): ImageBitmap?

/** 按目标宽度降采样解码，给一页一页的长图用。 */
expect fun decodeImageDownToWidth(
    bytes: ByteArray,
    size: IntSize,
    wantWidthPx: Int,
    halveSample: Boolean,
): ImageBitmap?

/**
 * 只用来显示的静态大图换成显存里的一份（Android 的硬件位图）：不会因为 GPU 纹理缓存被挤掉而逐帧重新上传。
 * 换出来的这份不能再读像素、不能画到软件画布上；没有这种位图的端原样返回。
 */
expect fun ImageBitmap.toDisplayBitmap(): ImageBitmap

/** 解码后位图缓存的内存预算（字节）。 */
expect fun imageMemoryCacheBudgetBytes(): Int

/** 当前窗口收到内存压力通知时，允许内容释放可重建的缓存。 */
val LocalMemoryPressure = compositionLocalOf { false }

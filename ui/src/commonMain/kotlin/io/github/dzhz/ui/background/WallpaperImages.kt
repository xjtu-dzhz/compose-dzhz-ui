package io.github.dzhz.ui.background

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.platform.decodeImage
import io.github.dzhz.ui.platform.decodeImageFull
import io.github.dzhz.ui.platform.decodeImageSize
import io.github.dzhz.ui.platform.imageMemoryCacheBudgetBytes
import io.github.dzhz.ui.platform.toDisplayBitmap
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/** 从宿主的 UI 线程调用。正在显示的图由页面持有，清缓存时不回收它们的像素。 */
fun clearWallpaperCaches() = wallpaperImages.clear()

internal val wallpaperImages = WallpaperImages()

internal class WallpaperImage(val display: ImageBitmap, val frost: ImageBitmap)

/** 只在 UI 线程管理订阅和缓存。解码任务由同一张壁纸的所有使用者共用，最后一个离开才取消。 */
internal class WallpaperImages(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    private val decode: suspend (String, IntSize) -> WallpaperImage? = ::decodeWallpaper,
) {
    private class Request(val data: String, val window: IntSize, val result: Deferred<WallpaperImage?>) {
        var readers = 0
    }

    // 小图只跟着最近一张壁纸走，切换壁纸不会因为保留磨砂缓存而留住几张旧的大图。
    internal class Entry(val data: String, val window: IntSize, val image: WallpaperImage) {
        val blurred = mutableMapOf<Float, ImageBitmap>()
        var limit: OpacityLimit? = null
    }

    internal data class OpacityLimit(val aspect: Float, val dark: Boolean, val value: Int)

    private val pending = mutableListOf<Request>()
    var latest: Entry? = null
        private set

    fun cached(data: String, window: IntSize): WallpaperImage? =
        latest?.takeIf { it.window == window && it.data == data }?.image

    suspend fun load(data: String, window: IntSize): WallpaperImage? {
        if (data.isEmpty()) return null
        cached(data, window)?.let { return it }
        val request = pending.firstOrNull { it.window == window && it.data == data }
            ?: Request(data, window, scope.async { decode(data, window) }).also { pending.add(it) }
        request.readers++
        try {
            val image = request.result.await() ?: return null
            // 只写入一次。清缓存后，仍在屏幕上的调用方可以拿到结果，但旧任务不能再填充缓存。
            if (pending.remove(request)) latest = Entry(data, window, image)
            return image
        } finally {
            if (--request.readers == 0) {
                pending.remove(request)
                request.result.cancel()
            }
        }
    }

    fun clear() {
        pending.clear()
        latest = null
    }
}

@Composable
internal fun rememberWallpaperImage(data: String): WallpaperImage? {
    val size = LocalWindowInfo.current.containerSize
    // 拖动窗口时不必每变化一个像素就解一次，等新图到之前仍显示同一张壁纸。
    val window = IntSize(bucket(size.width), bucket(size.height))
    var image by remember(data) { mutableStateOf(wallpaperImages.cached(data, window)) }
    LaunchedEffect(data, window) {
        wallpaperImages.load(data, window)?.let { image = it }
    }
    return image
}

private fun bucket(px: Int): Int = if (px <= 0) 0 else ((px - 1) / 128 + 1) * 128

/** 和 ContentScale.Crop 一样按铺满两边算。长图或横图铺竖屏时，再用平台位图预算限制像素数。 */
internal fun wallpaperLongEdge(size: IntSize, window: IntSize, budgetBytes: Int): Int {
    val longEdge = maxOf(size.width, size.height)
    val cover = if (window.width > 0 && window.height > 0) {
        maxOf(window.width.toDouble() / size.width, window.height.toDouble() / size.height)
    } else 1440.0 / longEdge
    val budgetScale = sqrt(budgetBytes.toDouble() / 4 / size.width / size.height)
    return minOf(longEdge, ceil(longEdge * cover).toInt(), (longEdge * budgetScale).toInt(), budgetBytes / 4)
        .coerceAtLeast(1)
}

@OptIn(ExperimentalEncodingApi::class)
internal suspend fun decodeWallpaper(data: String, window: IntSize): WallpaperImage? = runCatching {
    val context = currentCoroutineContext()
    val bytes = Base64.Default.decode(data)
    if (!context.isActive) return null
    val size = decodeImageSize(bytes) ?: return null
    val edge = wallpaperLongEdge(size, window, imageMemoryCacheBudgetBytes())
    val decoded = if (edge >= maxOf(size.width, size.height)) decodeImageFull(bytes) else decodeImage(bytes, size, edge)
    if (decoded == null || !context.isActive) return null
    // 桌面和 Web 解出原尺寸，Android 按二的幂采样。只把显示需要的那一份留下。
    val scale = edge.toDouble() / maxOf(decoded.width, decoded.height)
    val image = if (scale >= 1) decoded else decoded.shrink(
        (decoded.width * scale).roundToInt(), (decoded.height * scale).roundToInt(), FilterQuality.High,
    )
    // Android 的硬件位图不能画到软件画布上，先逐级减半做磨砂小图，再上传显示图。
    var frost = image
    while (frost.width > 80 || frost.height > 256) {
        if (!context.isActive) return null
        frost = frost.shrink(frost.width / 2, frost.height / 2, FilterQuality.Low)
    }
    WallpaperImage(runCatching { image.toDisplayBitmap() }.getOrDefault(image), frost)
}.getOrNull()

private fun ImageBitmap.shrink(w: Int, h: Int, quality: FilterQuality): ImageBitmap {
    val result = ImageBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1))
    Canvas(result).drawImageRect(
        this, dstSize = IntSize(result.width, result.height),
        paint = Paint().apply { filterQuality = quality },
    )
    return result
}

package io.github.dzhz.ui.platform

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 后台解码一张要显示在 [wantWidthPx] 宽的图：先读尺寸，再按宽度降采样，比目标窄的图不放大。
 * 在 Default 线程做，主线程不碰像素；解不了、内存不够都返回 null，调用方显示失败占位。
 *
 * 富文本里的图、教材页、附件预览都走这一条——手机原图一张就是几十 MB 像素，全尺寸解在主线程上会卡顿甚至内存不足。
 */
suspend fun decodeImageForWidth(bytes: ByteArray, wantWidthPx: Int, halveSample: Boolean = false): ImageBitmap? =
    withContext(Dispatchers.Default) {
        val size = decodeImageSize(bytes) ?: return@withContext null
        // runCatching 也接住 OutOfMemoryError：一张解不出来不该把整页带崩
        runCatching { decodeImageDownToWidth(bytes, size, wantWidthPx.coerceAtLeast(1), halveSample) }.getOrNull()
    }

/**
 * 解码后位图的 LRU 缓存。默认跟随平台当前预算，预算缩小时在下次访问前淘汰旧条目。
 * 显式指定预算时仍保留最近一张图片。
 * **只在主线程读写**：组合、`produceState` 的取值都在主线程，解码本身在 [decodeImageForWidth] 里切走。
 */
class BitmapLruCache(private val budgetBytes: Long = -1L) {
    private val lru = LinkedHashMap<String, ImageBitmap>()
    private var bytes = 0L

    operator fun get(key: String): ImageBitmap? {
        if (budgetBytes < 0) trim(imageMemoryCacheBudgetBytes().toLong())
        val hit = lru.remove(key) ?: return null
        lru[key] = hit
        return hit
    }

    operator fun set(key: String, image: ImageBitmap) {
        lru.remove(key)?.let { bytes -= it.byteCount }
        val limit = if (budgetBytes < 0) imageMemoryCacheBudgetBytes().toLong() else budgetBytes
        // 超大图片仍由当前页面显示，避免它挤掉缓存里的其它小图。
        if (budgetBytes < 0 && image.byteCount > limit) {
            trim(limit)
            return
        }
        lru[key] = image
        bytes += image.byteCount
        trim(limit, keep = key)
    }

    private fun trim(limit: Long, keep: String? = null) {
        if (bytes <= limit) return
        val iterator = lru.entries.iterator()
        while (bytes > limit && iterator.hasNext()) {
            val (k, v) = iterator.next()
            if (k == keep) break
            iterator.remove()
            bytes -= v.byteCount
        }
    }

    fun clear() {
        lru.clear()
        bytes = 0L
    }

    private val ImageBitmap.byteCount: Long get() = width.toLong() * height.toLong() * 4L
}

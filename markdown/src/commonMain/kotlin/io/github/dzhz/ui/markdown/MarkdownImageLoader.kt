package io.github.dzhz.ui.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import io.github.dzhz.ui.platform.BitmapLruCache
import io.github.dzhz.ui.platform.LocalMemoryPressure
import io.github.dzhz.ui.platform.decodeImageForWidth
import kotlinx.coroutines.CancellationException

/** 按需加载 Markdown 远程图片，未提供加载器时显示为链接。 */
interface MarkdownImageLoader {

    /** 已经在内存里的那张图（重组时先看这里，避免反复读盘/重下）。 */
    fun cached(url: String): ImageBitmap?

    /** 这张图此前加载失败过：屏上直接画「加载失败，点开看原图」，不再重试。 */
    fun hasFailed(url: String): Boolean

    /** 拉一张图并解码；失败返回 null（调用方据此标 [hasFailed]）。 */
    suspend fun load(url: String): ImageBitmap?

    companion object {
        /** 没有取图引擎的端：一切都「加载不出来」，于是退成一行可点的链接。 */
        val None: MarkdownImageLoader = object : MarkdownImageLoader {
            override fun cached(url: String): ImageBitmap? = null
            override fun hasFailed(url: String): Boolean = false
            override suspend fun load(url: String): ImageBitmap? = null
        }
    }
}

/**
 * 为当前文档提供图片。支持降采样的平台按显示宽度解码。宿主负责校验地址、限制响应大小并异步提供图片字节。
 * 只在用户点按后调用 [fetch]。切换账号或数据来源时应更换 [fetch]。
 */
@Composable
fun rememberMarkdownImageLoader(widthPx: Int, fetch: suspend (String) -> ByteArray?): MarkdownImageLoader {
    require(widthPx > 0)
    val loader = remember(widthPx, fetch) { WidthImageLoader(widthPx, fetch) }
    val low = LocalMemoryPressure.current
    SideEffect { loader.setLowMemory(low) }
    return loader
}

internal class WidthImageLoader(
    private val widthPx: Int,
    private val fetch: suspend (String) -> ByteArray?,
) : MarkdownImageLoader {
    private val images = BitmapLruCache()
    private val failures = linkedSetOf<String>()
    private var lowMemory = false

    fun setLowMemory(low: Boolean) {
        if (low && !lowMemory) {
            images.clear()
            failures.clear()
        }
        lowMemory = low
    }

    override fun cached(url: String) = images[url]
    override fun hasFailed(url: String) = url in failures

    override suspend fun load(url: String): ImageBitmap? {
        cached(url)?.let { return it }
        if (hasFailed(url)) return null
        val image = try {
            fetch(url)?.let { decodeImageForWidth(it, widthPx) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (!lowMemory) {
            if (image != null) {
                failures.remove(url)
                images[url] = image
            } else if (cached(url) == null) {
                failures.add(url)
                if (failures.size > 32) failures.remove(failures.first())
            }
        }
        return image
    }
}

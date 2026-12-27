package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import io.github.dzhz.ui.motion.LocalReducedEffects
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.impl.use

/** 只在打开时截一次。旋转或调整窗口大小后丢弃，不把已经打开的菜单截进背景。 */
@Composable
actual fun rememberWindowSnapshot(capture: Boolean): WindowSnapshot? {
    if (!capture) return null
    val privacy = LocalPrivacyRequests.current ?: return null
    val permit = privacy.capturePermit
    val windowId = LocalOhosWindowId.current
    val size = LocalWindowInfo.current.containerSize
    val reduced = LocalReducedEffects.current
    val session = remember(windowId, size, reduced, permit) { Any() }
    // 条件变化时取消旧任务。只有打开那一刻允许采集，恢复许可后也不把菜单自身截进去。
    val initial = remember(windowId) { session }
    if (initial !== session || permit == null || reduced || windowId < 0 ||
        size.width <= 0 || size.height <= 0 || size.width.toLong() * size.height > skiaPixelLimit
    ) return null
    val snapshot = remember(session) { mutableStateOf<WindowSnapshot?>(null) }
    LaunchedEffect(privacy, permit, windowId, size) {
        try {
            val thumb = privacy.capture(permit) {
                snapshotOhosWindow(windowId, size.width, size.height)
            } ?: return@LaunchedEffect
            try {
                val image = withContext(Dispatchers.Default) { thumb.bitmap.blurred() }
                if (privacy.capturePermit === permit) {
                    snapshot.value = WindowSnapshot(image, size, Offset(thumb.x.toFloat(), thumb.y.toFloat()))
                }
            } finally {
                thumb.bitmap.close()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // 窗口已关闭或像素不可用时，菜单继续显示不透明背景。
        }
    }
    return snapshot.value
}

private fun Bitmap.blurred(): ImageBitmap {
    val output = Bitmap()
    try {
        // 输入已是缩小的不透明图，直接写入 Compose 持有的位图，省去 Surface 快照和回读。
        check(output.allocN32Pixels(width, height, true))
        ImageFilter.makeBlur(3.5f, 3.5f, FilterTileMode.CLAMP).use { blur ->
            Paint().use { paint ->
                paint.imageFilter = blur
                Image.makeFromBitmap(this).use { image ->
                    Canvas(output).use { it.drawImage(image, 0f, 0f, paint) }
                }
            }
        }
        return output.asComposeImageBitmap()
    } catch (error: Throwable) {
        output.close()
        throw error
    }
}

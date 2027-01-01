package io.github.dzhz.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.skiaImageFilter
import androidx.compose.ui.graphics.skiaPaint
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Picture
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.impl.use

/** 只在宿主线程访问源图层。完成录制时固定子图层，后台回放不再引用活动的 RenderNode。 */
internal fun FrostRequest.recordWallpaper(background: GraphicsLayer): Picture = PictureRecorder().use { recorder ->
    val canvas = recorder.beginRecording(org.jetbrains.skia.Rect.makeWH(source.width.toFloat(), source.height.toFloat()))
    CanvasDrawScope().draw(density, direction, canvas.asComposeCanvas(), source.toSize()) { drawLayer(background) }
    recorder.finishRecordingAsPicture()
}

internal actual suspend fun FrostRequest.render(background: GraphicsLayer, frost: GraphicsLayer): FrostFrame? {
    val picture = recordWallpaper(background)
    try {
        return renderWallpaper(picture)
    } finally {
        picture.close()
    }
}

/** 不缩放绘制命令。用原尺寸、原色域回放后，在同一次后台任务里缩小、模糊和判重。 */
internal suspend fun FrostRequest.renderWallpaper(picture: Picture): FrostFrame = withContext(Dispatchers.Default) {
    val clear = readback.workingBitmap(source)
    Canvas(clear.asSkiaBitmap()).use { canvas ->
        canvas.clear(0)
        picture.playback(canvas)
    }
    ensureActive()
    // 发布的小图保持独立。后续背景重录、补抓和取消都不会修改正在显示的纹理。
    val image = ImageBitmap(small.width, small.height)
    Canvas(image.asSkiaBitmap()).use { native ->
        val canvas = native.asComposeCanvas()
        if (blur > 0f) {
            val paint = Paint()
            paint.skiaPaint.imageFilter = BlurEffect(blur, blur, TileMode.Clamp).skiaImageFilter
            canvas.saveLayer(Rect(Offset.Zero, small.toSize()), paint)
        }
        CanvasDrawScope().draw(density, direction, canvas, small.toSize()) {
            drawImage(clear, dstSize = small, filterQuality = FilterQuality.Low)
        }
        if (blur > 0f) canvas.restore()
    }
    ensureActive()
    FrostFrame(image, readback.fingerprintOffMain(image))
}

package io.github.dzhz.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.skiaImageFilter
import androidx.compose.ui.graphics.skiaPaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Picture
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.impl.use

internal actual val preblurBackdropSupported: Boolean = true

@Composable
internal actual fun rememberPreblurredBackdrop(): PreblurredBackdrop {
    val scope = rememberCoroutineScope()
    val backdrop = remember(scope) { PreblurredBackdrop(scope) }
    DisposableEffect(backdrop) {
        onDispose { backdrop.release() }
    }
    return backdrop
}

internal actual class PreblurredBackdrop internal constructor(
    private val scope: CoroutineScope?,
) {
    actual constructor() : this(null)

    private var sharpBitmapState by mutableStateOf<ImageBitmap?>(null)
    private var blurredBitmapState by mutableStateOf<ImageBitmap?>(null)

    actual val sharpBitmap: ImageBitmap?
        get() = sharpBitmapState

    actual val blurredBitmap: ImageBitmap?
        get() = blurredBitmapState

    actual val isReady: Boolean
        get() = sharpBitmap != null && blurredBitmap != null

    actual val blurredWidth: Int
        get() = blurredBitmap?.width ?: 0

    actual val blurredHeight: Int
        get() = blurredBitmap?.height ?: 0

    private var requestedSize: IntSize = IntSize.Zero
    private var requestedBlurPx: Float = Float.NaN
    private var requestedDownscale: Float = Float.NaN
    private var generation: Long = 0L
    private var bakeJob: Job? = null

    actual fun ensureBaked(
        drawScope: DrawScope,
        size: IntSize,
        background: Color,
        blurRadiusPx: Float,
        downscale: Float,
        recordContent: DrawScope.() -> Unit,
    ): Boolean {
        if (size.width <= 0 || size.height <= 0 || !downscale.isFinite() || downscale <= 0f || downscale > 1f) {
            return false
        }
        if ((isReady || bakeJob?.isActive == true) &&
            requestedSize == size && requestedBlurPx == blurRadiusPx && requestedDownscale == downscale
        ) {
            return true
        }
        bakeJob?.cancel()
        bakeJob = null
        val gen = ++generation
        requestedSize = size
        requestedBlurPx = blurRadiusPx
        requestedDownscale = downscale

        val picture = PictureRecorder().use { recorder ->
            val recCanvas = recorder.beginRecording(
                org.jetbrains.skia.Rect.makeWH(size.width.toFloat(), size.height.toFloat()),
            )
            drawScope.draw(drawScope, drawScope.layoutDirection, recCanvas.asComposeCanvas(), size.toSize()) {
                drawRect(background)
                recordContent()
            }
            recorder.finishRecordingAsPicture()
        }

        val density = Density(drawScope.density, drawScope.fontScale)
        val direction = drawScope.layoutDirection
        val bgArgb = background.toArgb()

        val activeScope = scope
        if (activeScope == null) {
            return try {
                val (s, b) = rasterize(picture, size, bgArgb, blurRadiusPx, downscale, density, direction)
                sharpBitmapState = s
                blurredBitmapState = b
                true
            } catch (_: Throwable) {
                false
            } finally {
                picture.close()
            }
        }

        bakeJob = activeScope.launch {
            try {
                val (s, b) = withContext(Dispatchers.Default) {
                    ensureActive()
                    rasterize(picture, size, bgArgb, blurRadiusPx, downscale, density, direction)
                }
                if (generation == gen) {
                    sharpBitmapState = s
                    blurredBitmapState = b
                }
            } catch (_: CancellationException) {
                // cancelled cleanly
            } catch (_: Throwable) {
                // 保持 null，由上层安全回退实时绘制
            } finally {
                picture.close()
            }
        }
        return true
    }

    private fun rasterize(
        picture: Picture,
        size: IntSize,
        bgArgb: Int,
        blurRadiusPx: Float,
        downscale: Float,
        density: Density,
        direction: LayoutDirection,
    ): Pair<ImageBitmap, ImageBitmap> {
        val sharp = ImageBitmap(size.width, size.height)
        Canvas(sharp.asSkiaBitmap()).use { c ->
            c.clear(bgArgb)
            picture.playback(c)
        }
        val smallW = (size.width * downscale).roundToInt().coerceAtLeast(1)
        val smallH = (size.height * downscale).roundToInt().coerceAtLeast(1)
        val small = IntSize(smallW, smallH)
        val sx = smallW.toFloat() / size.width.toFloat()
        val sy = smallH.toFloat() / size.height.toFloat()
        val scaledBlur = (blurRadiusPx * ((sx + sy) * 0.5f)).coerceAtLeast(1f)
        val blurred = ImageBitmap(smallW, smallH)
        Canvas(blurred.asSkiaBitmap()).use { native ->
            val canvas = native.asComposeCanvas()
            val paint = Paint()
            paint.skiaPaint.imageFilter = BlurEffect(scaledBlur, scaledBlur, TileMode.Clamp).skiaImageFilter
            canvas.saveLayer(Rect(Offset.Zero, small.toSize()), paint)
            CanvasDrawScope().draw(density, direction, canvas, small.toSize()) {
                drawImage(sharp, dstSize = small, filterQuality = FilterQuality.Low)
            }
            canvas.restore()
        }
        return sharp to blurred
    }

    actual fun drawSharp(drawScope: DrawScope) {
        val img = sharpBitmap ?: return
        val dst = IntSize(
            drawScope.size.width.roundToInt().coerceAtLeast(1),
            drawScope.size.height.roundToInt().coerceAtLeast(1),
        )
        drawScope.drawImage(img, dstSize = dst, filterQuality = FilterQuality.Low)
    }

    actual fun drawBlurred(drawScope: DrawScope, alpha: Float) {
        val img = blurredBitmap ?: return
        if (alpha <= 0.001f) return
        val dst = IntSize(
            drawScope.size.width.roundToInt().coerceAtLeast(1),
            drawScope.size.height.roundToInt().coerceAtLeast(1),
        )
        drawScope.drawImage(img, dstSize = dst, alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Low)
    }

    actual fun release() {
        generation++
        bakeJob?.cancel()
        bakeJob = null
        sharpBitmapState = null
        blurredBitmapState = null
        requestedSize = IntSize.Zero
        requestedBlurPx = Float.NaN
        requestedDownscale = Float.NaN
    }
}

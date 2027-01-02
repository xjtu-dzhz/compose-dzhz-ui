package io.github.dzhz.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt

/** 所有平台均通过 Compose [GraphicsLayer] 离屏层支持 1/4 分辨率预模糊底页双层淡入。 */
internal const val preblurBackdropSupported: Boolean = true

@Composable
internal fun rememberPreblurredBackdrop(): PreblurredBackdrop {
    val sharpLayer = rememberGraphicsLayer()
    val blurLayer = rememberGraphicsLayer()
    return remember(sharpLayer, blurLayer) { PreblurredBackdrop(sharpLayer, blurLayer) }
}

/**
 * 一次转场（及详情页停留期）复用的「1× 清晰底页 + 1/4 分辨率预模糊底页」双层快照。
 * 进入转场后仅烘焙一次，开合与返回全过程零重模糊、零切桶；
 * 复用 Compose [GraphicsLayer] 以自动接入 OHOS `LayerSnapshotCache` 与 `OffscreenSurfacePool`。
 */
@Stable
internal class PreblurredBackdrop(
    private val sharpLayer: GraphicsLayer,
    private val blurLayer: GraphicsLayer,
) {
    private var bakedSize: IntSize = IntSize.Zero
    private var bakedBlurPx: Float = Float.NaN
    private var bakedDownscale: Float = Float.NaN
    private var smallSize: IntSize = IntSize.Zero

    var isReady: Boolean = false
        private set

    val blurredWidth: Int
        get() = if (isReady) smallSize.width else 0

    val blurredHeight: Int
        get() = if (isReady) smallSize.height else 0

    fun ensureBaked(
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
        if (isReady && bakedSize == size && bakedBlurPx == blurRadiusPx && bakedDownscale == downscale) {
            return true
        }
        val smallW = (size.width * downscale).roundToInt().coerceAtLeast(1)
        val smallH = (size.height * downscale).roundToInt().coerceAtLeast(1)
        val smallIntSize = IntSize(smallW, smallH)
        val sx = smallW.toFloat() / size.width.toFloat()
        val sy = smallH.toFloat() / size.height.toFloat()
        val scaledRadius = (blurRadiusPx * ((sx + sy) * 0.5f)).coerceAtLeast(1f)

        sharpLayer.compositingStrategy = CompositingStrategy.Offscreen
        sharpLayer.renderEffect = null
        sharpLayer.setRectOutline(Offset.Zero, size.toSize())
        sharpLayer.clip = true
        sharpLayer.alpha = 1f
        sharpLayer.record(
            density = drawScope,
            layoutDirection = drawScope.layoutDirection,
            size = size,
        ) {
            drawRect(background)
            // drawContent 绑定在原 DrawScope 的画布上，必须重定向到录制画布才能录进离屏层（见 ZoomOrigin）。
            val recording = drawContext.canvas
            drawScope.draw(drawScope, drawScope.layoutDirection, recording, drawScope.size) {
                recordContent()
            }
        }

        blurLayer.compositingStrategy = CompositingStrategy.Offscreen
        blurLayer.renderEffect = BlurEffect(scaledRadius, scaledRadius, TileMode.Clamp)
        blurLayer.setRectOutline(Offset.Zero, smallIntSize.toSize())
        blurLayer.clip = true
        blurLayer.alpha = 1f
        blurLayer.record(
            density = drawScope,
            layoutDirection = drawScope.layoutDirection,
            size = smallIntSize,
        ) {
            drawRect(background)
            withTransform({ scale(sx, sy, Offset.Zero) }) {
                drawLayer(sharpLayer)
            }
        }

        bakedSize = size
        bakedBlurPx = blurRadiusPx
        bakedDownscale = downscale
        smallSize = smallIntSize
        isReady = true
        return true
    }

    fun drawSharp(drawScope: DrawScope) {
        if (!isReady) return
        with(drawScope) {
            drawLayer(sharpLayer)
        }
    }

    fun drawBlurred(drawScope: DrawScope, alpha: Float) {
        if (!isReady || alpha <= 0.001f || smallSize.width <= 0 || smallSize.height <= 0) return
        val invX = drawScope.size.width / smallSize.width.toFloat()
        val invY = drawScope.size.height / smallSize.height.toFloat()
        val clamped = alpha.coerceIn(0f, 1f)
        if (blurLayer.alpha != clamped) {
            blurLayer.alpha = clamped
        }
        with(drawScope) {
            withTransform({ scale(invX, invY, Offset.Zero) }) {
                drawLayer(blurLayer)
            }
        }
    }

    fun release() {
        isReady = false
        bakedSize = IntSize.Zero
        bakedBlurPx = Float.NaN
        bakedDownscale = Float.NaN
        smallSize = IntSize.Zero
        blurLayer.renderEffect = null
        blurLayer.compositingStrategy = CompositingStrategy.Auto
        sharpLayer.compositingStrategy = CompositingStrategy.Auto
    }
}

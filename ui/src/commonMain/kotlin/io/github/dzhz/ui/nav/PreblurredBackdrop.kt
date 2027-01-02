package io.github.dzhz.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize

/** 当前平台是否支持将底页后台栅格化为静态 1× 清晰图 + 1/8 分辨率预模糊 `ImageBitmap`。 */
internal expect val preblurBackdropSupported: Boolean

@Composable
internal expect fun rememberPreblurredBackdrop(): PreblurredBackdrop

/**
 * 一次转场（及详情页停留期）复用的「1× 清晰底页 + 1/8 分辨率预模糊底页」静态位图。
 * 主线程仅录轻量 `Picture`（< 1 ms），后台线程栅格化并执行唯一一次小图高斯模糊；
 * 动画期仅 `drawImage` 贴图，零 `BlurEffect`、零 `Offscreen`、零 DisplayList 回放。
 */
internal expect class PreblurredBackdrop() {
    val isReady: Boolean
    val sharpBitmap: ImageBitmap?
    val blurredBitmap: ImageBitmap?
    val blurredWidth: Int
    val blurredHeight: Int

    fun ensureBaked(
        drawScope: DrawScope,
        size: IntSize,
        background: Color,
        blurRadiusPx: Float,
        downscale: Float,
        recordContent: DrawScope.() -> Unit,
    ): Boolean

    fun drawSharp(drawScope: DrawScope)

    fun drawBlurred(drawScope: DrawScope, alpha: Float)

    fun release()
}

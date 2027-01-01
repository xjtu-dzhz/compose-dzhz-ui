package io.github.dzhz.ui.glass

import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.GraphicsLayer

// Android 的 RenderNode 归宿主线程所有。只把导出后独立的小图交给后台。
internal actual suspend fun FrostRequest.render(background: GraphicsLayer, frost: GraphicsLayer): FrostFrame? {
    val clear = background.toImageBitmap()
    if (background.isReleased || frost.isReleased || background.size != source ||
        clear.width != source.width || clear.height != source.height
    ) return null
    frost.renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Clamp) else null
    frost.record(density, direction, small) {
        drawImage(clear, dstSize = small, filterQuality = FilterQuality.Low)
    }
    val image = frost.toImageBitmap()
    if (background.isReleased || frost.isReleased || background.size != source) return null
    return FrostFrame(image, readback.fingerprintOffMain(image))
}

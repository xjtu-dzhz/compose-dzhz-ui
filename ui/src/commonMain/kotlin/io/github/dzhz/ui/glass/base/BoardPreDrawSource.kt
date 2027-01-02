package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import io.github.dzhz.ui.glass.live.GlassBackdrop

/**
 * 看板向可选的小区域 GPU 预绘提供的只读数据源。
 * 仅在实验开关启用时由宿主提供 [LocalBoardPreDrawObserver]，默认 null（零分配、零开销）。
 */
internal class BoardPreDrawSample(
    val backdrop: () -> GlassBackdrop?,
    val cardBounds: () -> Rect?,
    val cornerPx: () -> Float,
    val idle: () -> Boolean,
)

internal fun interface BoardPreDrawObserver {
    fun observe(sample: BoardPreDrawSample): () -> Unit
}

internal val LocalBoardPreDrawObserver = staticCompositionLocalOf<BoardPreDrawObserver?> { null }

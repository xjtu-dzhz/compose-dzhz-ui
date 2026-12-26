package io.github.dzhz.ui.surface

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.hypot

/** 手指最后按在哪儿。颜色从那里漫开；还没按过就从正中。 */
@Stable
internal class Spot { var at by mutableStateOf(Offset.Unspecified) }

@Composable
internal fun rememberSpot(): Spot = remember { Spot() }

/** 只看一眼按在哪儿，不拦点击和滚动。 */
internal fun Modifier.trackSpot(spot: Spot): Modifier = pointerInput(spot) {
    awaitEachGesture { spot.at = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).position }
}

/** 从 [spot] 漫开的一片颜色，[grown] 为 1 时铺满。形状由外面裁。 */
internal fun DrawScope.drawFlood(spot: Spot, color: Color, grown: Float, alpha: Float = 1f) {
    if (grown <= 0f || alpha <= 0f) return
    val from = if (spot.at.isSpecified) spot.at else center
    val far = hypot(maxOf(from.x, size.width - from.x), maxOf(from.y, size.height - from.y))
    drawCircle(color, far * grown, from, alpha.coerceAtMost(1f))
}

package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.breath
import io.github.dzhz.ui.motion.rememberLoopPhase

/** 三个点依次浮起来：正在想、正在转成文字。减少动画时停在原处。 */
@Composable
fun TypingDots(modifier: Modifier = Modifier, color: Color = Color.Unspecified, size: Dp = 7.dp) {
    val ink = color.takeOrElse { DzhzTheme.colors.muted }
    val phase = rememberLoopPhase(1100)
    val calm = LocalReducedEffects.current
    Canvas(modifier.size(size * 4.2f, size * 1.8f)) {
        val r = size.toPx() / 2f
        repeat(3) { i ->
            val t = if (calm) 0.5f else breath(phase.value, 0f, i * 0.16f)
            drawCircle(ink, r * (0.82f + 0.18f * t), Offset(r + i * r * 3.2f, this.size.height - r - r * 1.3f * t), 0.35f + 0.65f * t)
        }
    }
}

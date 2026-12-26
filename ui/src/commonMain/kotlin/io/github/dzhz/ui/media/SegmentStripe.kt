package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.motion.rememberRevealProgress
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 一排小格，每格亮或不亮：一天里哪几段有空、一周哪几天打过卡。只能看，要能选一段用 `AppRangeSlider`。
 * 进场时从左到右依次亮起。
 *
 * @param currentIndex 加深、描边的那一格，-1 = 没有
 * @param breaks 这些序号之后留一道宽缝，把一排分成几段
 */
@Composable
fun SegmentStripe(
    lit: List<Boolean>,
    color: Color,
    modifier: Modifier = Modifier,
    currentIndex: Int = -1,
    offColor: Color = DzhzTheme.colors.muted.copy(alpha = 0.18f),
    height: Dp = 6.dp,
    breaks: Set<Int> = emptySet(),
) {
    val reveal = rememberRevealProgress(spec = tween(450, easing = FastOutSlowInEasing))
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val n = lit.size
                if (n == 0) return@drawBehind
                val gap = 3.dp.toPx()
                val wideGap = 8.dp.toPx()
                val wideCount = breaks.count { it in 0 until n - 1 }
                val w = (size.width - gap * (n - 1 - wideCount) - wideGap * wideCount) / n
                val r = CornerRadius(size.height / 2f)
                var x = 0f
                lit.forEachIndexed { i, f ->
                    // 第 i 格在揭开进度走到它时才从 0 长到满透明度
                    val local = ((reveal.value * n) - i).coerceIn(0f, 1f)
                    val base = if (f) color.copy(alpha = if (i == currentIndex) 1f else 0.55f) else offColor
                    drawRoundRect(base.copy(alpha = base.alpha * local), Offset(x, 0f), Size(w, size.height), r)
                    // 当前节占用时也要看得出「现在」在哪
                    if (i == currentIndex && !f) drawCircle(color.copy(alpha = local), minOf(size.height, w) * 0.3f, Offset(x + w / 2f, size.height / 2f))
                    x += w + if (i in breaks) wideGap else gap
                }
            },
    )
}

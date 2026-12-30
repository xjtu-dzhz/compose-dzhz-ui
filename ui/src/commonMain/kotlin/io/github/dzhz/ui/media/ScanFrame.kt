package io.github.dzhz.ui.media

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Text

/**
 * 扫码的取景框：盖在相机画面上，框外压暗，四角画短线。只管画，相机和识别由外面做；触摸会穿过去。
 *
 * @param hint 底下的一句提示，已经让开系统导航栏
 * @param share 方框的边长占短边的多少。只想识别框里的，用 [scanFrameRect] 算出同一块
 */
@Composable
fun ScanFrame(modifier: Modifier = Modifier, hint: String = "", share: Float = SCAN_FRAME_SHARE) = Box(modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        val frame = scanFrameRect(size, share)
        val corner = 20.dp.toPx().coerceAtMost(frame.width / 2f)
        val shade = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRoundRect(RoundRect(frame, CornerRadius(corner)))
        }
        drawPath(shade, Color.Black.copy(alpha = 0.5f))
        // 每个角一横一竖，从圆角的切点往里画
        val arm = frame.width * 0.16f
        fun line(from: Offset, to: Offset) = drawLine(Color.White, from, to, 3.dp.toPx(), StrokeCap.Round)
        for (y in listOf(frame.top, frame.bottom)) {
            line(Offset(frame.left + corner, y), Offset(frame.left + corner + arm, y))
            line(Offset(frame.right - corner, y), Offset(frame.right - corner - arm, y))
        }
        for (x in listOf(frame.left, frame.right)) {
            line(Offset(x, frame.top + corner), Offset(x, frame.top + corner + arm))
            line(Offset(x, frame.bottom - corner), Offset(x, frame.bottom - corner - arm))
        }
    }
    if (hint.isNotEmpty()) Text(
        hint,
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 72.dp).fillMaxWidth(),
        color = Color.White, textAlign = TextAlign.Center,
    )
}

/** [ScanFrame] 在 [size] 这么大的画面上框住的那一块。 */
fun scanFrameRect(size: Size, share: Float = SCAN_FRAME_SHARE): Rect {
    val side = size.minDimension * share
    return Rect(Offset((size.width - side) / 2f, (size.height - side) / 2f), Size(side, side))
}

private const val SCAN_FRAME_SHARE = 0.62f

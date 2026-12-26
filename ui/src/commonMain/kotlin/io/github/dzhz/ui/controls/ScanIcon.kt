package io.github.dzhz.ui.controls

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** 扫一扫：四个角的方框加中间一横。 */
val ScanIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Scan",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // 四个角：左上、右上、右下、左下
            moveTo(3f, 8f); verticalLineTo(6f)
            arcToRelative(3f, 3f, 0f, false, true, 3f, -3f); horizontalLineToRelative(2f)
            moveTo(16f, 3f); horizontalLineToRelative(2f)
            arcToRelative(3f, 3f, 0f, false, true, 3f, 3f); verticalLineToRelative(2f)
            moveTo(21f, 16f); verticalLineToRelative(2f)
            arcToRelative(3f, 3f, 0f, false, true, -3f, 3f); horizontalLineToRelative(-2f)
            moveTo(8f, 21f); horizontalLineTo(6f)
            arcToRelative(3f, 3f, 0f, false, true, -3f, -3f); verticalLineToRelative(-2f)
            // 扫描线
            moveTo(7f, 12f); horizontalLineTo(17f)
        }
    }.build()
}

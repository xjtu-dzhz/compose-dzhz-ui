// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.platform.LocalDisplayRefreshRate
import io.github.dzhz.ui.platform.LocalDisplayShortSideDp
import io.github.dzhz.ui.platform.LocalSystemFontWeightScale
import io.github.dzhz.ui.theme.AppFontFamily
import kotlin.math.roundToInt

internal actual val Canvas.glassRunsShaders: Boolean get() = true

/** 分不出来，只看合成取消的特征（见 isSyntheticRelease）。 */
internal actual fun PointerEvent.isFromPlatform(): Boolean = false

@Composable
internal actual fun displayRefreshRate(): Float = LocalDisplayRefreshRate.current

@Composable
internal actual fun rememberDisplayShortSideDp(): Lazy<Float> {
    val side = LocalDisplayShortSideDp.current
    return remember(side) { lazyOf(side) }
}

internal actual fun Modifier.Node.observePreDraw(onPreDraw: () -> Unit): () -> Unit = {}

@Composable
internal actual fun glassSystemFontWeight(weight: Int): Int {
    val scale = LocalSystemFontWeightScale.current
    return if (scale.isFinite() && scale > 0f) (weight * scale).roundToInt().coerceIn(1, 1000) else weight
}

internal actual fun glassPlatformTextStyle(includeFontPadding: Boolean): PlatformTextStyle? = null

/** 中文字体一行大约是字号的这么多倍；取不到字体度量，按它留行高。 */
private const val LineHeightRatio = 1.32f

internal actual fun glassTextStyle(
    family: String, weight: Int, pixels: Float, lineSpacing: Float, includeFontPadding: Boolean, density: Density,
): TextStyle = with(density) {
    TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight(weight),
        fontSize = pixels.toSp(),
        lineHeight = (pixels * LineHeightRatio * lineSpacing).toSp(),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
}

package io.github.dzhz.ui.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.fields.ColorField

/** 只有方块和色相条的 [ColorField]。[showPreview] 是最上面那格色值。 */
@Deprecated(
    "用 ColorField",
    ReplaceWith("ColorField(color, onColorChanged, modifier, swatches = emptyList(), hex = showPreview)", "io.github.dzhz.ui.fields.ColorField"),
)
@Composable
fun AppColorPicker(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
    showPreview: Boolean = true,
) = ColorField(color, onColorChanged, modifier, swatches = emptyList(), hex = showPreview)

/**
 * 该色相下 (饱和度, 明度) 对应的纯色，alpha 恒为 1，取出来的颜色不带透明度。
 */
internal fun opaqueHsv(hue: Float, saturation: Float, value: Float): Color =
    Color.hsv(
        hue = ((hue % 360f) + 360f) % 360f,
        saturation = saturation.coerceIn(0f, 1f),
        value = value.coerceIn(0f, 1f),
    )

/**
 * Compose 的 `Color` 只能拿回 RGB，这里自己折回 (色相 0..360, 饱和度 0..1, 明度 0..1)。
 *
 * 灰阶（max == min）色相无定义，一律按 0 处理。
 */
fun Color.hsvComponents(): Triple<Float, Float, Float> {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val d = max - min
    val h = if (d <= 0f) {
        0f
    } else {
        val raw = when (max) {
            red -> ((green - blue) / d) % 6f
            green -> (blue - red) / d + 2f
            else -> (red - green) / d + 4f
        }
        ((raw * 60f) % 360f + 360f) % 360f
    }
    val s = if (max <= 0f) 0f else d / max
    return Triple(h, s, max)
}

package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dzhz.ui.glass.live.GlassWheelDefaults
import io.github.dzhz.ui.glass.live.GlassWheelPicker
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 选数字的滚轮（时、分这类），颜色跟主题走。首尾相接；只有几个数时自动不循环。
 *
 * [label] 给读屏念这是哪一项（「小时」）；[formatter] 决定显示的字，默认补成两位。
 */
@Composable
fun AppWheelPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    formatter: (Int) -> String = { it.toString().padStart(2, '0') },
) {
    val dark = LocalIsDarkTheme.current
    GlassWheelPicker(
        value = value.coerceIn(range),
        onValueChange = onValueChange,
        valueRange = range,
        label = label,
        modifier = modifier,
        enabled = enabled,
        formatter = formatter,
        dark = dark,
        colors = GlassWheelDefaults.colors(DzhzTheme.colors.ink, dark),
    )
}

// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object GlassCheckboxDefaults {
    val shape = GlassShape(4.dp)
    val borderShape = GlassShape(3.2.dp)
    fun colors(checked: Color, dark: Boolean): GlassCheckboxColors = GlassCheckboxColors(
        checked = checked,
        unchecked = Color(if (dark) 0x4dffffff else 0x42000000),
        disabledChecked = checked.copy(alpha = 0.3f),
        disabledUnchecked = Color(if (dark) 0x26ffffff else 0x14000000),
        checkmark = Color.White,
        disabledCheckmark = Color(if (dark) 0x29ffffff else 0x8affffff),
    )
}

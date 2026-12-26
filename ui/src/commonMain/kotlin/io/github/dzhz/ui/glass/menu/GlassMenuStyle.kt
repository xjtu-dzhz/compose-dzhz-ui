// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.GlassCheckboxColors
import io.github.dzhz.ui.glass.live.GlassCheckboxDefaults
import io.github.dzhz.ui.glass.live.GlassShape
import io.github.dzhz.ui.glass.live.GlassTheme
import io.github.dzhz.ui.glass.live.SpotlightDiagnostic
import io.github.dzhz.ui.glass.live.resolveGlassCornerRadius

data class GlassMenuColors(
    val surface: Color,
    val container: Color,
    val primary: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outlineVariant: Color,
)

object GlassMenuDefaults {
    const val spotlightDiffuse: Float = 0.5f
    val radius = 28.dp
    val shape = GlassShape(radius)
    val itemShape = GlassShape(radius)
    internal const val subMenuMergeThreshold = 0.2f
    internal val subMenuEdgeFadeWidth = 4.dp
    internal val subMenuEdgeFadeBlurRadius = 2.dp

    @Composable
    fun style(dark: Boolean = GlassTheme.isDark): GlassMenuStyle {
        val colors = GlassTheme.colorSchemeFor(dark)
        return GlassMenuStyle(
            colors = GlassMenuColors(colors.menuSurface, colors.container, colors.accentOnSurface,
                colors.onSurface, colors.onSurfaceVariant, colors.outlineVariant),
            shape = shape, itemShape = itemShape,
            checkboxShape = GlassCheckboxDefaults.shape, checkboxBorderShape = GlassCheckboxDefaults.borderShape,
            checkboxColors = GlassCheckboxDefaults.colors(colors.menuCheckboxAccent, dark),
            itemTextStyle = GlassTheme.typography.menuItem, headerTextStyle = GlassTheme.typography.label,
            themeTint = GlassTheme.materialTintFor(dark),
            dark = dark,
        )
    }
}

/** 仅描述宿主外观。GlassShape 自动提供半径；其他 Shape 须显式提供 radius。 */
data class GlassMenuStyle(
    val colors: GlassMenuColors,
    val shape: Shape,
    val itemShape: Shape,
    val checkboxShape: Shape,
    val checkboxBorderShape: Shape,
    val checkboxColors: GlassCheckboxColors,
    val radius: Dp = Dp.Unspecified,
    val itemTextStyle: TextStyle,
    val headerTextStyle: TextStyle,
    val themeTint: Color = Color.Transparent,
    val spotlightDiffuse: Float? = null,
    val dark: Boolean? = null,
)

internal val GlassMenuStyle.resolvedRadius: Dp
    get() = shape.resolveGlassCornerRadius(radius)

/** 旧完整 Style 未携带模式时保留原判定；自动主题必须提供实际模式。 */
internal val GlassMenuStyle.isDark: Boolean
    get() = dark ?: (colors.surface.luminance() < 0.5f)

internal val LocalGlassMenuStyle = staticCompositionLocalOf<GlassMenuStyle> {
    error("菜单样式必须由 Menu 提供")
}
internal val LocalGlassMenuDiagnostic = staticCompositionLocalOf<((SpotlightDiagnostic) -> Unit)?> { null }

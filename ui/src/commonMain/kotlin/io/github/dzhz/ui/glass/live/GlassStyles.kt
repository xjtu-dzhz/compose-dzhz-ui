// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 组件没有外层主题时用的样式。 */
internal object GlassStyles {
    val defaultStyle: GlassStyle = NativeGlassStyle
}

/** 可选适配模块仅解析主题默认值、适配内容作用域和提供最小交互尺寸。 */
interface GlassStyle {
    @Composable
    fun themeDefaults(dark: Boolean): GlassThemeDefaults

    @Composable
    fun ProvideContent(color: Color, textStyle: TextStyle?, mergeTextStyle: Boolean, content: @Composable () -> Unit)

    @Composable
    fun minimumInteractiveComponentSize(): Modifier
}

@Immutable
data class GlassThemeDefaults(
    val colorScheme: GlassColorScheme,
    val typography: GlassTypography = GlassTypography(),
    val materialTint: Color = Color.Transparent,
)

internal object NativeGlassStyle : GlassStyle {
    @Composable
    override fun themeDefaults(dark: Boolean) = GlassThemeDefaults(if (dark) GlassPresets.Dark else GlassPresets.Light)

    @Composable
    override fun ProvideContent(color: Color, textStyle: TextStyle?, mergeTextStyle: Boolean, content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalGlassContentColor provides if (color.isSpecified) color else GlassTheme.contentColor,
            LocalGlassTextStyle provides if (mergeTextStyle) LocalGlassTextStyle.current.merge(textStyle) else textStyle ?: TextStyle.Default,
            content = content,
        )
    }

    @Composable
    override fun minimumInteractiveComponentSize(): Modifier = Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val width = maxOf(placeable.width, 48.dp.roundToPx())
        val height = maxOf(placeable.height, 48.dp.roundToPx())
        layout(width, height) {
            placeable.place(((width - placeable.width) / 2f).roundToInt(),
                ((height - placeable.height) / 2f).roundToInt())
        }
    }
}

@Composable
internal fun ProvideGlassContent(color: Color = Color.Unspecified, textStyle: TextStyle? = null,
    mergeTextStyle: Boolean = true,
    content: @Composable () -> Unit) {
    GlassStyles.defaultStyle.ProvideContent(color, textStyle, mergeTextStyle, content)
}

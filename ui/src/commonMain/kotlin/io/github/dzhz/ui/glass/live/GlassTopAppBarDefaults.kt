// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class GlassTopAppBarColors(
    val backgroundColor: Color,
    val titleColor: Color,
    val navigationIconColor: Color,
    val actionIconColor: Color,
)

object GlassTopAppBarDefaults {
    val height = 52.dp
    val expandedHeight = GlassCollapsingAppBarDefaults.titleOnlyHeight
    val collapsedHeight = GlassCollapsingAppBarDefaults.collapsedTitleHeight
    /** 无返回键的大标题顶栏收起后的标题字号，也是钉死小标题应取的尺寸。 */
    val titleOnlyCollapsedSize = 24.sp
    internal val expandedTitleStart = GlassCollapsingAppBarDefaults.titleStart
    internal val horizontalPadding = 12.dp
    internal val titleGap = 8.dp
    val windowInsets: WindowInsets
        @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    /** 普通顶栏标题样式，跟随系统字体大小和字重补偿。 */
    @Composable
    fun titleTextStyle(): TextStyle =
        rememberGlassSystemTextStyle(GlassTextKind.HomeTitle, size = GlassTextKind.TopBar.size)

    @Composable
    internal fun expandedTitleTextStyle(): TextStyle =
        rememberGlassSystemTextStyle(GlassTextKind.HomeTitle)

    @Composable
    fun colors(backgroundColor: Color = Color.Unspecified, titleColor: Color = Color.Unspecified,
        navigationIconColor: Color = Color.Unspecified, actionIconColor: Color = Color.Unspecified,
        dark: Boolean = GlassTheme.isDark): GlassTopAppBarColors {
        val scheme = GlassTheme.colorSchemeFor(dark)
        return GlassTopAppBarColors(backgroundColor.takeOrElse { if (dark) Color.Black else Color.White },
            titleColor.takeOrElse { scheme.onSurface }, navigationIconColor.takeOrElse { scheme.onSurface },
            actionIconColor.takeOrElse { scheme.onSurface })
    }

    /** 记住可恢复的折叠状态；canScroll 读取正文实际滚动范围。 */
    @Composable
    fun exitUntilCollapsedScrollBehavior(canScroll: () -> Boolean = { true }): GlassTopAppBarScrollBehavior {
        val state = rememberGlassCollapsingAppBarState(canScroll)
        return remember(state) { GlassTopAppBarScrollBehavior(state) }
    }

    /**
     * 顶栏（连同下面挂的分段条 / 搜索胶囊）整个坐在满强度的模糊上；
     * 背景再往下延 [bottomExtension]，收尾段 [fadeHeight] 从控件下沿起、在延伸段里收到零。
     */
    val fadeHeight = MobileBandFadeHeight
    val referenceBlurRadius = MobileBandBlurRadius
    val bottomExtension = 60.dp
    internal val searchActionGap = 12.dp
    internal val searchActionMinWidth = 40.dp
    internal val searchActionMaxWidth = 152.dp
    internal val searchActionPadding = 16.dp
}

package io.github.dzhz.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 这块内容是不是在面板或对话框里：面板比页面亮一级，里面的卡片、按钮也要跟着亮一级才分得开。 */
val LocalOnSheet = staticCompositionLocalOf { false }

/** 一层层往上叠的底色，都取自主题（深色那几级见 `withDeepDark`）。 */
object LayerColors {
    val sheet: Color
        @Composable get() = BottomSheetDefaults.backgroundColor()

    val card: Color
        @Composable get() = if (LocalOnSheet.current) MiuixTheme.colorScheme.secondaryContainer else MiuixTheme.colorScheme.surfaceContainer

    /** 次要按钮的底。 */
    val button: Color
        @Composable get() =
            if (LocalOnSheet.current && LocalIsDarkTheme.current) MiuixTheme.colorScheme.surfaceContainerHighest
            else MiuixTheme.colorScheme.secondaryVariant
}

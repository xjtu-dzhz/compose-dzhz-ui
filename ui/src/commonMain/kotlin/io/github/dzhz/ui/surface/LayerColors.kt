package io.github.dzhz.ui.surface

import io.github.dzhz.ui.theme.ProvideColors
import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 一层层往上叠的底色，都取自主题，在面板、对话框里自动跟着 [OnSheet] 走。 */
object LayerColors {
    /** 面板、对话框的底：浅色和页面同一个浅灰，里面放白卡片；深色和卡片同一级，里面的再亮一级（见 [OnSheet]）。 */
    val sheet: Color
        @Composable get() = DzhzTheme.colors.sheet

    /** 页面、面板里一块内容的底。 */
    val card: Color
        @Composable get() = DzhzTheme.colors.card

    /** 可以点、可以填的一格的底：直接放在页面、面板上就是 [card]；放在卡片里换一档，不然和卡片融成一片。深色下两级本来就近，换足一级。 */
    val cell: Color
        @Composable get() = when {
            !LocalInCard.current -> card
            LocalIsDarkTheme.current -> button
            else -> button.copy(alpha = 0.62f).compositeOver(card)
        }

    /**
     * 淡淡染上 [hue] 的底：选中的一格、次一级的主操作。全库只用这一个算法。
     * 直接铺在卡片的底上，不混进灰底里，颜色才干净。
     */
    @Composable
    fun tint(hue: Color = DzhzTheme.colors.accent): Color = lerp(card, hue, if (LocalIsDarkTheme.current) 0.22f else 0.12f)

    /** 次要按钮的底。 */
    val button: Color
        @Composable get() = DzhzTheme.colors.fill
}

private val LocalOnSheet = staticCompositionLocalOf { false }

/**
 * 面板、对话框里的内容包在里面。深色下面板的底和页面上的卡片是同一级，里面的卡片、按钮、输入框得整体再亮一级才分得开；
 * 浅色的面板和页面同底，不用动。面板里再开对话框不会亮两次。
 */
@Composable
fun OnSheet(content: @Composable () -> Unit) {
    // 从卡片里弹出来的面板，里面不算在卡片里
    if (LocalOnSheet.current || !LocalIsDarkTheme.current) {
        CompositionLocalProvider(LocalInCard provides false, content = content)
        return
    }
    val colors = DzhzTheme.colors
    val lifted = remember(colors) { colors.lifted() }
    ProvideColors(lifted) { CompositionLocalProvider(LocalOnSheet provides true, LocalInCard provides false, content = content) }
}

/** 每一级往上挪一格。 */
private fun DzhzColors.lifted() = copy(page = sheet, card = fill, fill = fillStrong, fillStrong = lerp(fillStrong, ink, 0.07f))

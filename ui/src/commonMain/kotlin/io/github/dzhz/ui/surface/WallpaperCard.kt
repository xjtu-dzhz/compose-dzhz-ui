package io.github.dzhz.ui.surface

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import io.github.dzhz.ui.background.LocalWallpaperFrost
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.ProvideColors

/**
 * 直接排在页面上的卡片：平时和 [SolidCard] 一样是实底；页面垫着壁纸时透出壁纸，和周表的格子、[WallpaperPanel] 是同一份玻璃。
 * 透出壁纸时里面的次要文字自动加深，不用另外处理。按下去的光和沉也与 [SolidCard] 相同。
 *
 * @param hue 染上什么颜色，不给就不染
 * @param strength 染得多重，1 是平常的淡色；已经过去的事给小一点
 */
@Composable
fun WallpaperCard(
    modifier: Modifier = Modifier,
    hue: Color = Color.Unspecified,
    strength: Float = 1f,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    corner: Dp = Corners.Card,
    padding: PaddingValues = PaddingValues(),
    onClickLabel: String? = null,
    onLongPressLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val card = LayerColors.card
    val glass = wallpaperGlass(corner, Color.Transparent)
    val veil = if (hue.isSpecified) hue.copy(alpha = VEIL * strength) else Color.Transparent
    val color = when {
        glass == null -> if (hue.isSpecified) lerp(card, LayerColors.tint(hue), strength) else card
        // 系统壁纸和已经糊平的图采不到样，只透一点点，不然字压在图上看不清
        LocalWallpaperFrost.current == null && LocalWallpaperGlass.current == null -> veil.compositeOver(card.copy(alpha = 0.9f))
        else -> veil
    }
    if (glass == null) return CardBody(modifier, onClick, onLongPress, color, corner, padding, onClickLabel, onLongPressLabel, Modifier, content)
    val colors = DzhzTheme.colors
    val deep = remember(colors) { colors.copy(muted = colors.ink.copy(alpha = 0.88f)) }
    CardBody(modifier, onClick, onLongPress, color, corner, padding, onClickLabel, onLongPressLabel, glass) {
        ProvideColors(deep) { content() }
    }
}

private const val VEIL = 0.12f

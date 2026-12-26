package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 两行之间的细线：1 物理像素，从文字起点开始、不穿过行首图标，右端和卡片内边距对齐。
 * 只画在两行之间，标题下面、最后一行后面都不画；一条占两三行的列表靠留白分开，不用它。
 */
@Composable
fun SectionDivider(
    startInset: Dp = 56.dp,
    endInset: Dp = 16.dp,
    modifier: Modifier = Modifier,
) = Box(modifier.fillMaxWidth().padding(start = startInset, end = endInset).height(hairline()).background(dividerColor()))

/** 竖着的那种，隔开左右两块。 */
@Composable
fun VerticalSectionDivider(modifier: Modifier = Modifier) = Box(modifier.fillMaxHeight().width(hairline()).background(dividerColor()))

/** 所有分隔线同一个颜色。深色底上同样浓淡看不清，稍微亮一点。 */
@Composable
internal fun dividerColor(): Color = DzhzTheme.colors.ink.copy(alpha = if (LocalIsDarkTheme.current) 0.16f else 0.12f)

@Composable
private fun hairline(): Dp = with(LocalDensity.current) { 1f.toDp() }

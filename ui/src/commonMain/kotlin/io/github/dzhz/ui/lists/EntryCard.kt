package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Tag
import io.github.dzhz.ui.controls.TagStyle
import io.github.dzhz.ui.controls.IconTile
import io.github.dzhz.ui.surface.SolidCard
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 页面里的一张入口卡：左边带色底的图标，中间标题和一行说明，右边是状态和箭头。
 *
 * @param highlight 状态用主题色胶囊标出来，提醒有事要办
 */
@Composable
fun EntryCard(
    title: String,
    summary: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = DzhzTheme.colors.accent,
    status: String? = null,
    highlight: Boolean = false,
) = SolidCard(modifier.fillMaxWidth(), onClick = onClick) {
    ListRow(
        title, note = summary, noteLines = 1, titleLines = 1, chevron = true, leading = { IconTile(icon, color) },
        trailing = status?.let { text -> { Tag(text, style = if (highlight) TagStyle.Solid else TagStyle.Dot) } },
    )
}

package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners

/** 引用：一块淡底，里面放什么都行，图、折叠的内容、另一层引用。不画竖线。 */
@Composable
fun QuoteBlock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(DzhzTheme.colors.ink.copy(alpha = 0.045f)).padding(horizontal = 16.dp, vertical = 12.dp),
    Arrangement.spacedBy(8.dp),
) { CompositionLocalProvider(LocalContentColor provides DzhzTheme.colors.ink.copy(alpha = 0.78f)) { content() } }

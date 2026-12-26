package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

/**
 * 名牌：要让人看清楚的一个名字，登录前确认是哪个账号、给一个人的称号。比 [Tag] 大一号，字用正文色；只给看，不能点，所以没有光。
 *
 * @param leading 前面放头像或表情，占 [NamePlateFigure] 见方
 * @param color 给了就染上一点，字也用它；几个并排、要分得开时才给
 */
@Composable
fun NamePlate(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, leading: (@Composable () -> Unit)? = null) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val rest = LayerColors.button
    Row(
        modifier.clip(ContinuousCapsule).background(if (color.isSpecified) lerp(LayerColors.card, color, if (dark) 0.26f else 0.2f) else rest)
            .heightIn(min = 36.dp).padding(start = if (leading == null) 16.dp else 4.dp, end = 16.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        if (leading != null) Box(Modifier.size(NamePlateFigure), Alignment.Center) { leading() }
        Text(
            text, color = if (color.isSpecified) lerp(color, scheme.ink, if (dark) 0.35f else 0.45f) else scheme.ink,
            fontSize = TextSizes.Small, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** [NamePlate] 前面那一格多大。 */
val NamePlateFigure = 28.dp

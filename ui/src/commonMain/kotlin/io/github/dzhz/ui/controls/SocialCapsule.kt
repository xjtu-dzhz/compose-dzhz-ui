package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.Touch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 点赞、表情计数用的小胶囊：和 [PillButton] 的小号同一块底、同一种光，按着跟手指拉扯。[on] 时是它淡一档的主色底，不是另盖一层。 */
@Composable
internal fun SocialCapsule(on: Boolean, touch: Touch, modifier: Modifier = Modifier, tap: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val rest = LayerColors.button
    val fill by animateColorAsState(if (on) LayerColors.tint() else rest, tween(220))
    Row(
        modifier.touchable(touch).solidSurface(touch, ContinuousCapsule, fill).then(tap).heightIn(min = 36.dp).padding(horizontal = 14.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically, content,
    )
}

package io.github.dzhz.ui.media

import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.fields.clearing
import io.github.dzhz.ui.lists.GlowSpots
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Brights

/** 书封。有图就铺满；没图时是一片按书名定的颜色，左上写书名。大小由 [modifier] 定，按 5:7 最像书。 */
@Composable
fun BookCover(title: String, modifier: Modifier = Modifier, state: PictureState = PictureState.Failed, corner: Dp = 10.dp, picture: (@Composable BoxScope.() -> Unit)? = null) {
    val hue = remember(title) { Brights.of(title) }
    val seen = animateFloatAsState(if (picture != null && state == PictureState.Ready) 1f else 0f, tween(420))
    BoxWithConstraints(modifier.clip(ContinuousRoundedShape(corner)).clearAndSetSemantics { contentDescription = title }) {
        val size = (maxWidth.value * 0.15f).coerceIn(9f, 20f)
        GlowSpots(hue, title)
        // 压深一点，白色的书名才看得清；上面深、下面透出光团
        Spacer(Modifier.matchParentSize().drawBehind { val deep = lerp(hue, Color.Black, 0.24f); drawRect(Brush.verticalGradient(listOf(deep.copy(alpha = 0.94f), deep.copy(alpha = 0.62f)))) })
        Text(title, Modifier.padding((size * 0.8f).dp), color = Color.White, fontSize = size.sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight.Medium, maxLines = 4, overflow = TextOverflow.Ellipsis)
        if (picture != null) Box(Modifier.matchParentSize().clearing { seen.value }, content = picture)
    }
}

package io.github.dzhz.ui.feedback

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import androidx.compose.ui.graphics.isSpecified
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.contrast
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.surface.AppCardColor
import io.github.dzhz.ui.surface.BubbleShape
import io.github.dzhz.ui.surface.BubbleTail
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.floatingSurface
import io.github.dzhz.ui.theme.readableOn

/**
 * 一句话的气泡，朝着说话人的那个角收小。[floating] 是浮在内容上面的，带一层很淡的影子。
 *
 * 里面的字要能长按选，就别给 [onLongClick]：都不给时它只是一块底，不碰手势。
 *
 * @param color 底色，不给是卡片色；字的颜色跟着底色挑看得清的
 */
@Composable
fun Bubble(
    modifier: Modifier = Modifier, tail: BubbleTail = BubbleTail.None, color: Color = Color.Unspecified, floating: Boolean = false,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp), onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit,
) {
    val fill = color.takeOrElse { if (floating) LayerColors.card else AppCardColor }
    val shape = remember(tail) { BubbleShape(22.dp, tail) }
    val able = onClick != null || onLongClick != null
    val scheme = DzhzTheme.colors
    // 能点的才有光和手感，只是看的就是一块平的
    val body = if (able) {
        val touch = rememberTouch(light = SpotlightPreset.OpaqueMedium1, letGoOnScroll = true)
        Modifier.touchable(touch).solidSurface(touch, shape, fill, color.isSpecified, 14.dp, { if (floating) 1f else 0f })
            .appCombinedClickable(remember { MutableInteractionSource() }, null, onClick = onClick ?: {}, onLongClick = onLongClick)
    } else if (floating) Modifier.floatingSurface(shape, fill, 14.dp) else Modifier.clip(shape).background(fill)
    Box(
        modifier.then(body).padding(padding),
    ) { CompositionLocalProvider(LocalContentColor provides if (color.isUnspecified) scheme.ink else if (contrast(fill, Color.White) >= 2.6f) Color.White else readableOn(fill, scheme.ink)) { content() } }
}

/** 气泡的出现和消失：从尖角那一点弹出来，收回同一点。 */
@Composable
fun BubbleHost(visible: Boolean, tail: BubbleTail, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val start = tail == BubbleTail.TopStart || tail == BubbleTail.BottomStart
    val x = if (tail == BubbleTail.None) 0.5f else if (start != rtl) 0f else 1f
    val y = if (tail == BubbleTail.TopStart || tail == BubbleTail.TopEnd) 0f else 1f
    AnimatedVisibility(
        visible, modifier, enter = fadeIn(tween(140)) + scaleIn(spring(0.62f, 420f), 0.4f, TransformOrigin(x, y)), exit = fadeOut(tween(140)) + scaleOut(tween(170), 0.7f, TransformOrigin(x, y)),
    ) { content() }
}

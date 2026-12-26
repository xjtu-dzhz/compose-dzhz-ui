package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.motion.breath
import io.github.dzhz.ui.motion.rememberLoopPhase
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners

/** 图片现在到哪一步了。 */
enum class PictureState { Loading, Ready, Failed }

/**
 * 装图片的框：没来时是一块慢慢呼吸的底色，来了由糊变清，没拿到给一颗重新加载。图从哪儿来、用什么加载由外面定，画在 [picture] 里。
 *
 * 图已经在手边（缓存里有）就直接显示，不先灰一下。
 *
 * @param tint 没来时的底色，知道图的主色就给；不给是浅灰
 * @param onRetry 重新加载；框太小时只放一个图标
 */
@Composable
fun PictureBox(
    state: PictureState, modifier: Modifier = Modifier, corner: Dp = Corners.Menu, tint: Color = Color.Unspecified, onRetry: (() -> Unit)? = null, picture: @Composable BoxScope.() -> Unit,
) = BoxWithConstraints(modifier.clip(remember(corner) { ContinuousRoundedShape(corner) }), Alignment.Center) {
    // 刚放上来的一小会儿：这时就来了的是缓存里的，不演
    var fresh by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(FRESH_MS); fresh = false }
    val shown = animateFloatAsState(if (state == PictureState.Ready) 1f else 0f, if (state != PictureState.Ready) tween(160) else if (fresh) snap() else tween(620))
    val base = tint.takeOrElse { LayerColors.button }
    if (shown.value < 1f && !(fresh && state == PictureState.Loading)) {
        val phase = if (state == PictureState.Loading) rememberLoopPhase(1800) else null
        Spacer(Modifier.matchParentSize().drawBehind { drawRect(base, alpha = phase?.let { breath(it.value, 0.55f) } ?: 0.7f) })
    }
    if (state != PictureState.Failed) Box(
        Modifier.matchParentSize().graphicsLayer {
            val t = shown.value
            alpha = t
            scaleX = 1.08f - 0.08f * t
            scaleY = scaleX
            val blur = 14.dp.toPx() * (1f - t)
            renderEffect = if (blur > 0.4f && t > 0f) BlurEffect(blur, blur, TileMode.Clamp) else null
        },
        Alignment.Center, content = picture,
    ) else {
        val words = LocalUiWords.current
        val quiet = DzhzTheme.colors.muted
        val roomy = maxHeight >= 110.dp && maxWidth >= 140.dp
        if (onRetry == null) Icon(Glyphs.Broken, null, Modifier.size(24.dp), tint = quiet)
        else if (!roomy) AppIconButton(onRetry) { Icon(Glyphs.Refresh, words.reload, Modifier.size(22.dp)) }
        else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Glyphs.Broken, null, Modifier.size(28.dp), tint = quiet)
            PillButton(words.reload, onRetry, small = true)
        }
    }
}

private const val FRESH_MS = 90L

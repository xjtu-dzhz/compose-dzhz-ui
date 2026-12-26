package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.theme.TextSizes

/**
 * 拖过去的滑条，样子和 [AppSlider] 是同一份：拼图验证、滑动确认。位置由外面管，手指的每一下都原样报出来，不丢点、不补动画、不吸附，
 * 要把轨迹交给别人核对时能直接用。
 *
 * @param offset 滑块现在在多远，像素；绘制时读
 * @param onDrag 每次移动多少，横的竖的都给
 * @param onCancel 被打断了，不算松手
 */
@Composable
fun SlideTrack(
    offset: () -> Float, hint: String, onStart: () -> Unit, onDrag: (Offset) -> Unit, onEnd: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 48.dp,
) {
    val scheme = DzhzTheme.colors
    val start by rememberUpdatedState(onStart)
    val move by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onEnd)
    val cancel by rememberUpdatedState(onCancel)
    var held by remember { mutableStateOf(false) }
    val grown = animateFloatAsState(if (held) 1.06f else 1f, spring(0.6f, 460f))
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueMedium1, follow = false, press = false)
    Box(modifier.height(height).touchable(touch) { alpha = if (enabled) 1f else 0.5f }) {
        Spacer(
            Modifier.matchParentSize().drawBehind {
                val h = size.height
                val body = Path().apply { addContinuousRoundRect(Rect(Offset.Zero, size), h / 2f, h / 2f) }
                drawSliderBody(body, scheme.groove, Rect(0f, 0f, (offset() + h).coerceIn(h, size.width.coerceAtLeast(h)), h), scheme.accent, touch.light)
            },
        )
        Text(hint, Modifier.align(Alignment.Center).graphicsLayer { alpha = (1f - offset() / (size.height * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f) }, color = scheme.muted, fontSize = TextSizes.Small)
        Box(
            Modifier.graphicsLayer { translationX = offset(); scaleX = grown.value; scaleY = grown.value }.size(height).pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { held = true; start() }, onDragEnd = { held = false; end() }, onDragCancel = { held = false; cancel() },
                    onDrag = { change, by -> change.consume(); move(by) },
                )
            }.padding(5.dp).clip(ContinuousCapsule).background(Color.White),
            Alignment.Center,
        ) { Icon(Glyphs.ArrowRight, null, Modifier.size(24.dp), tint = scheme.accent) }
    }
}

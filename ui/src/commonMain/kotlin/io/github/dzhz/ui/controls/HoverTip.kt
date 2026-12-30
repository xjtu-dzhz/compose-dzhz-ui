package io.github.dzhz.ui.controls

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import io.github.dzhz.ui.input.LocalInputProfile
import io.github.dzhz.ui.overlay.LocalOverlayPrivacy
import io.github.dzhz.ui.overlay.guardOverlay
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.floatingSurface
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.delay

/** 鼠标停在只有图标的按钮上半秒，下面写出它是干什么的；按下就收走。触屏上什么都不做，读屏念图标自己的说明。 */
@Composable
fun HoverTip(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (!enabled || text.isBlank() || !LocalInputProfile.current.isPointer) return Box(modifier) { content() }
    var hovered by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(hovered) {
        if (hovered) delay(500)
        shown = hovered
    }
    val seen = animateFloatAsState(if (shown) 1f else 0f, tween(if (shown) 160 else 100))
    Box(
        modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Enter -> hovered = event.changes.any { it.type != PointerType.Touch && !it.pressed }
                        // 按下也要取消尚未到期的半秒等待，下次移入才重新计时。
                        PointerEventType.Exit, PointerEventType.Press -> hovered = false
                    }
                }
            }
        },
    ) {
        content()
        if (seen.value > 0.01f) {
            val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
            val privacy = LocalOverlayPrivacy.current
            Popup(remember(gap) { BelowAnchor(gap) }) {
                Box(
                    Modifier.guardOverlay(privacy).padding(8.dp).graphicsLayer {
                        alpha = seen.value
                        scaleX = 0.94f + 0.06f * seen.value
                        scaleY = scaleX
                    }.floatingSurface(ContinuousCapsule, elevation = 8.dp).padding(horizontal = 12.dp, vertical = 7.dp),
                ) { Text(text, style = DzhzTheme.type.note, maxLines = 1) }
            }
        }
    }
}

/** 正下方居中，下面放不下就到上面，左右不出窗口。 */
private class BelowAnchor(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val below = anchorBounds.bottom + gap
        return IntOffset(x, if (below + popupContentSize.height <= windowSize.height) below else (anchorBounds.top - gap - popupContentSize.height).coerceAtLeast(0))
    }
}

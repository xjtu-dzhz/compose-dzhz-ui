package io.github.dzhz.ui.controls

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import io.github.dzhz.ui.overlay.LocalOverlayPrivacy
import io.github.dzhz.ui.overlay.guardOverlay
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.floatingSurface
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.delay

/**
 * 只有图标的控件，说明它是干什么的：鼠标停半秒，或手指长按时写出来，鼠标按下、手指抬起就收走。
 * 长按看过说明的这一下不算点击。读屏念图标自己的说明，这里不重复。
 *
 * [AppIconButton] 和顶栏圆钮自带这个，用的是图标的 `contentDescription`，不用再包一层。
 */
@Composable
fun HoverTip(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (!enabled || text.isBlank()) return Box(modifier) { content() }
    val tip = rememberIconTip()
    IconTipLabel(text, tip)
    Box(modifier.showsTip(tip)) {
        // 里面的图标按钮不再各出一份
        CompositionLocalProvider(LocalIconTip provides IconTip.Silent) { content() }
        IconTipPopup(tip)
    }
}

/** 一个图标按钮的说明：叫什么由里面的图标报上来，什么时候出现由 [showsTip] 定。 */
internal class IconTip(val haptics: HapticFeedback?) {
    private val labels = mutableListOf<String>()

    /** 图标换掉时新的先来、旧的后走，以最后来的为准。 */
    val text: String? get() = labels.lastOrNull()

    var hovered by mutableStateOf(false)
    var held by mutableStateOf(false)

    fun add(label: String) { labels += label }
    fun remove(label: String) { labels -= label }

    companion object {
        /** 外面已经有人写说明了。 */
        val Silent = IconTip(null)
    }
}

internal val LocalIconTip = staticCompositionLocalOf<IconTip?> { null }

@Composable
internal fun rememberIconTip(): IconTip {
    val haptics = LocalHapticFeedback.current
    val outer = LocalIconTip.current
    return if (outer === IconTip.Silent) outer else remember(haptics) { IconTip(haptics) }
}

/** 图标把自己的说明报给所在的按钮；不在按钮里什么都不做。 */
@Composable
internal fun IconTipLabel(label: String?, tip: IconTip? = LocalIconTip.current) {
    if (tip == null || tip === IconTip.Silent || label.isNullOrBlank()) return
    DisposableEffect(tip, label) {
        tip.add(label)
        onDispose { tip.remove(label) }
    }
}

internal fun Modifier.showsTip(tip: IconTip, enabled: Boolean = true): Modifier =
    if (!enabled || tip === IconTip.Silent) this else pointerInput(tip) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Enter -> tip.hovered = event.changes.any { it.type != PointerType.Touch && !it.pressed }
                        // 按下也要取消尚未到期的半秒等待，下次移入才重新计时。
                        PointerEventType.Exit, PointerEventType.Press -> tip.hovered = false
                    }
                    val finger = event.changes.singleOrNull()
                    if (finger != null && finger.type == PointerType.Touch && finger.changedToDownIgnoreConsumed()) holdForTip(tip, finger)
                }
            }
        } finally {
            tip.hovered = false
            tip.held = false
        }
    }

/** 按住不动到长按时长就写出说明，抬手收走，并把这次抬手用掉，底下不当成点击。滑动、多指都算了。 */
private suspend fun AwaitPointerEventScope.holdForTip(tip: IconTip, down: PointerInputChange) {
    fun PointerInputChange.stays() = pressed && (position - down.position).getDistance() <= viewConfiguration.touchSlop
    val given = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull()?.stays() == true) Unit
    }
    if (given != null || tip.text == null) return
    tip.held = true
    tip.haptics?.performHapticFeedback(HapticFeedbackType.LongPress)
    try {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return
            if (!change.pressed) {
                // 主线程卡住时，计时会先于早就抬起的手指跑完：实际没按够的仍是普通点击
                if (change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) change.consume()
                return
            }
            if (!change.stays()) tip.held = false
            // 这根手指被列表滚动、拖动排序接走了：之后都归它们，抬手也不能用掉，否则甩不出惯性
            val settled = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: return
            if (settled.isConsumed && settled.positionChangedIgnoreConsumed()) return
        }
    } finally {
        tip.held = false
    }
}

/** 说明本身，放在按钮的 Box 里，贴着按钮出现。平时不占任何东西。 */
@Composable
internal fun IconTipPopup(tip: IconTip) {
    val wanted = tip.hovered || tip.held
    var text by remember { mutableStateOf<String?>(null) }
    if (!wanted && text == null) return
    val touched = tip.held
    var above by remember { mutableStateOf(false) }
    LaunchedEffect(wanted, touched) {
        if (wanted) {
            if (!touched) delay(500)
            above = touched
            text = tip.text
        } else {
            delay(FadeOut.toLong())
            text = null
        }
    }
    val seen = animateFloatAsState(if (wanted && text != null) 1f else 0f, tween(if (wanted) 160 else FadeOut))
    val label = text ?: return
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    val privacy = LocalOverlayPrivacy.current
    Popup(remember(gap, above) { BesideAnchor(gap, above) }) {
        Box(
            Modifier.guardOverlay(privacy).padding(8.dp).graphicsLayer {
                alpha = seen.value
                scaleX = 0.94f + 0.06f * seen.value
                scaleY = scaleX
            }.floatingSurface(ContinuousCapsule, elevation = 8.dp).padding(horizontal = 12.dp, vertical = 7.dp),
        ) { Text(label, style = DzhzTheme.type.note, color = DzhzTheme.colors.ink, maxLines = 1) }
    }
}

private const val FadeOut = 100

/** 水平居中。鼠标指着时在下面；手指按着时先放上面，免得被挡住。那一边放不下就换另一边，左右不出窗口。 */
private class BesideAnchor(private val gap: Int, private val above: Boolean) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val over = anchorBounds.top - gap - popupContentSize.height
        val under = anchorBounds.bottom + gap
        val fitsUnder = under + popupContentSize.height <= windowSize.height
        return IntOffset(x, if (if (above) over < 0 else fitsUnder) under else over.coerceAtLeast(0))
    }
}

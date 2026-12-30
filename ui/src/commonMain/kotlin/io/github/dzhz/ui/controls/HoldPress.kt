package io.github.dzhz.ui.controls

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 一次按住只认最先按下的手指或按键。确认用实际按住的时间，不能随系统动画倍率缩短。 */
@Composable
internal fun Modifier.holdPress(
    enabled: Boolean,
    timeoutMillis: Long,
    onPress: () -> Unit,
    onHold: () -> Unit,
    onRelease: (held: Boolean, cancelled: Boolean) -> Unit,
    slack: Dp? = null,
    onDragAfterHold: ((distanceUp: Float) -> Unit)? = null,
): Modifier {
    val scope = rememberCoroutineScope()
    val press by rememberUpdatedState(onPress)
    val hold by rememberUpdatedState(onHold)
    val release by rememberUpdatedState(onRelease)
    val drag by rememberUpdatedState(onDragAfterHold)
    var timer by remember { mutableStateOf<Job?>(null) }
    var held by remember { mutableStateOf(false) }
    var key by remember { mutableStateOf<Key?>(null) }

    fun begin(input: Key? = null) {
        key = input
        held = false
        press()
        timer = scope.launch {
            delay(timeoutMillis)
            held = true
            hold()
        }
    }
    fun finish(cancelled: Boolean) {
        timer?.cancel() ?: return
        timer = null
        key = null
        release(held, cancelled)
    }
    DisposableEffect(enabled) { onDispose { finish(cancelled = true) } }
    return onFocusChanged { if (!it.isFocused && key != null) finish(cancelled = true) }
        .onKeyEvent {
            if (!enabled) return@onKeyEvent false
            if (it.key == Key.Escape && key != null) {
                finish(cancelled = true)
                return@onKeyEvent true
            }
            if (it.key != Key.Enter && it.key != Key.NumPadEnter && it.key != Key.Spacebar) return@onKeyEvent false
            if (it.type == KeyEventType.KeyDown && timer == null) begin(it.key)
            if (it.type == KeyEventType.KeyUp && it.key == key) finish(cancelled = false)
            true
        }.focusable(enabled).pointerInput(enabled, timeoutMillis, slack) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                if (timer != null) return@awaitEachGesture
                val padding = slack?.toPx()?.let { Size(it, it) } ?: extendedTouchPadding
                begin()
                var released = false
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        val move = drag
                        if (held && move != null) {
                            // 松手这一帧也可能刚好滑入或滑出取消区。
                            move(down.position.y - change.position.y)
                            change.consume()
                        } else if (change.isOutOfBounds(size, padding)) break
                        if (!change.pressed) {
                            change.consume()
                            released = true
                            break
                        }
                        // 父级滚动在 Main 的后半程才接走移动。
                        if (!change.isConsumed && awaitPointerEvent(PointerEventPass.Final).changes.any { it.id == down.id && it.isConsumed }) break
                    }
                } finally {
                    finish(cancelled = !released)
                }
            }
        }
}

package io.github.dzhz.ui.input

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 只看着、不拦：此刻有没有手指或鼠标按着。滚轮滚出来的嵌套滚动和手指拖的来源一样，又没有松手那一下，
 * 要等松手才归位的地方靠它分开。挂在 `nestedScroll` 前面，先知道按没按，再收到滚动。
 */
internal fun Modifier.watchHeld(onChange: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) onChange(awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed })
    }
}

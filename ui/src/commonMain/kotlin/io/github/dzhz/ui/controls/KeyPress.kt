package io.github.dzhz.ui.controls

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.theme.DzhzTheme

/**
 * 触摸另外处理的按钮补上键盘操作：能用 Tab 选中，按回车或空格，松开时算点了一下；按着时移开焦点不算。
 * 选中时沿边画一圈主题色，离边 [inset]。[onPressed] 告诉外面键按着没有，用来显示按下的样子。
 */
@Composable
internal fun Modifier.keyPress(enabled: Boolean, inset: Dp = 0.dp, onPressed: (Boolean) -> Unit = {}, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val ring = animateFloatAsState(if (focused) 1f else 0f, tween(120))
    val color = DzhzTheme.colors.accent
    val report by rememberUpdatedState(onPressed)
    val click by rememberUpdatedState(onClick)
    val down = remember { booleanArrayOf(false) }
    return drawWithContent {
        drawContent()
        if (ring.value > 0.01f) {
            val line = 1.5.dp.toPx()
            val side = inset.toPx() + line / 2f
            val box = Size(size.width - side * 2f, size.height - side * 2f)
            drawRoundRect(color, Offset(side, side), box, CornerRadius(box.minDimension / 2f), Stroke(line), alpha = ring.value)
        }
    }.onFocusChanged {
        if (!it.isFocused && down[0]) {
            down[0] = false
            report(false)
        }
    }.onKeyEvent {
        if (it.key != Key.Enter && it.key != Key.NumPadEnter && it.key != Key.Spacebar) return@onKeyEvent false
        if (it.type == KeyEventType.KeyDown && !down[0]) {
            down[0] = true
            report(true)
        } else if (it.type == KeyEventType.KeyUp && down[0]) {
            down[0] = false
            report(false)
            click()
        }
        true
    }.focusable(enabled, source)
}

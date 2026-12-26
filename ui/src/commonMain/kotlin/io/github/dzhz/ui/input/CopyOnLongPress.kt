package io.github.dzhz.ui.input

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import io.github.dzhz.ui.LocalUiWords

/** 长按复制 [text]，带触感，鼠标右键也行；真正放进剪贴板由 [copy] 做。单击没有反应，除非给了 [onTap]。 */
@Composable
fun Modifier.copyOnLongPress(text: String, copy: (String) -> Unit, onTap: (() -> Unit)? = null): Modifier {
    val haptic = LocalHapticFeedback.current
    val label = LocalUiWords.current.copyText
    val tap = rememberUpdatedState(onTap)
    return semantics(mergeDescendants = true) {
        onLongClick(label = label) { copy(text); true }
        if (onTap != null) onClick { tap.value?.invoke(); true }
    }
        .pointerInput(text, copy, onTap != null) {
            detectTapGestures(onTap = if (onTap != null) { _ -> tap.value?.invoke() } else null, onLongPress = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                copy(text)
            })
        }
        .onSecondaryClick { copy(text) }
}

package io.github.dzhz.ui.platform

import java.util.WeakHashMap
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/** 同一个 View 上可能有好几处要常亮，最后一处走了才放开。都在主线程上用。 */
private val holders = WeakHashMap<View, Int>()

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    if (!enabled) return
    DisposableEffect(view) {
        holders[view] = (holders[view] ?: 0) + 1
        view.keepScreenOn = true
        onDispose {
            val left = (holders[view] ?: 1) - 1
            if (left > 0) holders[view] = left else { holders.remove(view); view.keepScreenOn = false }
        }
    }
}

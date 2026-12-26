package io.github.dzhz.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collectLatest

/** 页面可见且宿主至少 STARTED 时运行，恢复时从头校准。动画可额外避开转场。 */
@Composable
fun VisiblePageEffect(
    key: Any? = Unit,
    pauseWhileSettling: Boolean = false,
    block: suspend () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val visible = LocalPageVisible.current
    val settling = if (pauseWhileSettling) LocalPageSettling.current else null
    val latest by rememberUpdatedState(block)
    // 在副作用里订阅，避免整页为可见性变化重组。
    LaunchedEffect(lifecycle, visible, settling, key) {
        lifecycle.repeatWhilePageVisible(visible, settling) { latest() }
    }
}

internal suspend fun Lifecycle.repeatWhilePageVisible(
    visible: PageSignal,
    settling: PageSignal?,
    block: suspend () -> Unit,
) {
    snapshotFlow { visible.value && settling?.value != true }.collectLatest { shown ->
        if (shown) repeatOnLifecycle(Lifecycle.State.STARTED) { block() }
    }
}

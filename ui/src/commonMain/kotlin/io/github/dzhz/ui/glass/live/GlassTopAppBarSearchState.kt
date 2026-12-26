// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope

@Stable
class GlassTopAppBarSearchState internal constructor(
    scope: CoroutineScope,
    internal val renderer: GlassFloatingRenderer,
    expandedState: State<Boolean>,
) {
    internal val motion = GlassSearchMotion(scope, true, expandedState)
    internal var sourceCenter by mutableStateOf<Offset?>(null)
    internal var expandedWidth by mutableFloatStateOf(0f)
    /** 0 = 收起成圆钮，1 = 展开成搜索框；取消胶囊的融球分裂用同一条进度。 */
    val progress: Float get() = motion.progress
    /** 普通顶栏动作随搜索展开淡出/缩小用的进度。 */
    val toolbarAlpha: Float get() = motion.toolbarAlpha
}

@Composable
fun rememberGlassTopAppBarSearchState(
    expanded: Boolean,
    renderer: GlassFloatingRenderer = remember { GlassFloatingRenderer.standalone() },
): GlassTopAppBarSearchState {
    val expandedState = rememberUpdatedState(expanded)
    val scope = rememberCoroutineScope()
    val state = remember(renderer) { GlassTopAppBarSearchState(scope, renderer, expandedState) }
    SideEffect { state.motion.updateTarget(expanded) }
    DisposableEffect(state) { onDispose { state.motion.dispose() } }
    return state
}

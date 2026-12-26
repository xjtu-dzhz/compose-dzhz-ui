package io.github.dzhz.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.selected
import kotlinx.coroutines.launch

/** 「几个里选一个」那块底现在在哪：第几列、第几行、显出几成。绘制时读。 */
@Stable
internal class Slide(private val x: Animatable<Float, AnimationVector1D>, private val y: Animatable<Float, AnimationVector1D>, private val seen: State<Float>) {
    val col get() = x.value
    val row get() = y.value
    val shown get() = seen.value
}

/** 选中的换了就滑过去；从没选到选中是就地亮起来，不从别处滑。[selected] 为 -1 是没有选中的。 */
@Composable
internal fun rememberSlide(selected: Int, columns: Int = Int.MAX_VALUE): Slide {
    val here = selected >= 0
    val col = if (here) (selected % columns).toFloat() else 0f
    val row = if (here) (selected / columns).toFloat() else 0f
    val x = remember { Animatable(col) }
    val y = remember { Animatable(row) }
    val seen = animateFloatAsState(if (here) 1f else 0f, tween(200))
    LaunchedEffect(selected, columns) {
        if (!here) return@LaunchedEffect
        if (seen.value < 0.05f) { x.snapTo(col); y.snapTo(row); return@LaunchedEffect }
        launch { x.animateTo(col, spring(0.8f, 340f)) }
        y.animateTo(row, spring(0.8f, 340f))
    }
    return remember { Slide(x, y, seen) }
}

package io.github.dzhz.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import io.github.dzhz.ui.page.LocalPageSettling
import io.github.dzhz.ui.page.LocalPageVisible
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

/** 宿主按正在运行动画的标识汇总帧率请求。0 表示撤销，不覆盖手势和转场的高帧率。 */
internal val LocalAnimationFrameRate = staticCompositionLocalOf<((Any, Int) -> Unit)?> { null }

/**
 * 常驻动画走了多少秒，约 30 帧/秒推进：慢漂移用不着更密，无限动画每个 vsync 都改一次值，整页会跟着一直重画。
 * 页面看不见、正在转场、应用不在前台、系统关掉了动画时停下，回来接着走；快慢跟系统的动画时长。
 *
 * 只在绘制阶段读，不引起重组。
 *
 * @param decorative 只是好看的背景：开了「减少动画」、窗口失去焦点时也停。在告诉人「还在忙」的（加载、思考中）给 false
 */
@Composable
fun rememberAmbientSeconds(running: Boolean = true, decorative: Boolean = true): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val awake = lifecycle.isAtLeast(if (decorative) Lifecycle.State.RESUMED else Lifecycle.State.STARTED) && !(decorative && LocalReducedEffects.current)
    val scale = windowMotionScale()
    if (running && awake && scale > 0f && LocalPageVisible.current.value && !LocalPageSettling.current.value) {
        val report = LocalAnimationFrameRate.current
        LaunchedEffect(report, scale) {
            var last = TimeSource.Monotonic.markNow()
            try {
                while (true) {
                    delay(FRAME_MS)
                    report?.invoke(this, 30)
                    seconds.floatValue += last.elapsedNow().inWholeMicroseconds / 1_000_000f / scale
                    last = TimeSource.Monotonic.markNow()
                }
            } finally {
                report?.invoke(this, 0)
            }
        }
    }
    return seconds
}

private const val FRAME_MS = 33L

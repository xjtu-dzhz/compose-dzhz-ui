package io.github.dzhz.ui.motion

import androidx.compose.runtime.staticCompositionLocalOf

/** 有限转场独立投票，不能被 30 Hz 的背景动画限速。宿主可忽略该请求。 */
internal val LocalTransitionFrameRate = staticCompositionLocalOf<((Any, Int) -> Unit)?> { null }

/** 复用转场的帧时钟。反向仍沿用原 token，不再创建一条帧循环。 */
internal class TransitionFrames(private val report: (Any, Int) -> Unit) {
    private var last: Long? = null

    fun frame(now: Long, moving: Boolean) {
        if (!moving) return clear()
        val previous = last
        // CPF 约每 80ms 续期。同一帧和连续的高刷帧不必重复创建投票对象。
        if (previous != null && now >= previous && now - previous < 40_000_000L) return
        last = now
        report(this, 120)
    }

    fun clear() {
        if (last == null) return
        last = null
        report(this, 0)
    }
}

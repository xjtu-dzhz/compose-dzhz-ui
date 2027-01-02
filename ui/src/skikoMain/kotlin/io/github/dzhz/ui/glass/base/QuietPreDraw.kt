package io.github.dzhz.ui.glass.base

/** 只在停止出帧的间隙借用当前绑定。与回调内剩余预算分开，不能用它放宽活动帧的门槛。 */
internal class QuietPreDraw {
    private var lastFrame = 0L
    private var lastActivity = 0L
    private var home = false
    private var detail = false
    private var inFlight = false
    private var stopped = false

    fun onDraw(frame: Long, now: Long) {
        lastFrame = frame
        lastActivity = now
    }

    fun canTry(detailPage: Boolean) = !stopped && !inFlight && !(if (detailPage) detail else home)

    fun eligible(detailPage: Boolean, frame: Long, now: Long, hz: Float): Boolean {
        if (!canTry(detailPage)) return false
        if (frame <= 0L || lastFrame <= 0L || now < lastActivity || lastActivity <= 0L) return false
        if (frame != lastFrame) {
            onDraw(frame, now)
            return false
        }
        if (!hz.isFinite() || hz <= 0f) return false
        // 至少两个刷新周期。短暂的调度抖动和刚落稳的最后几帧不算空闲。
        val quiet = maxOf(48_000_000L, (2_000_000_000.0 / hz).toLong())
        return now - lastActivity >= quiet
    }

    fun claim(detailPage: Boolean, frame: Long, now: Long, hz: Float): Boolean {
        if (!eligible(detailPage, frame, now, hz)) return false
        if (detailPage) detail = true else home = true
        inFlight = true
        return true
    }

    fun finish(completed: Boolean, overrun: Boolean) {
        inFlight = false
        if (!completed || overrun) stopped = true
    }
}

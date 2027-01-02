package io.github.dzhz.ui.nav

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

internal val LocalReturnPreparation = staticCompositionLocalOf<ReturnPreparation?> { null }

/**
 * 详情页稳定期与返回入口的轻量准备协调器（默认关闭，不触发真实导航或阻塞返回）。
 *
 * 覆盖：
 * - 详情稳定且首页有效图层就绪后，校验原卡 live / fallback 落点
 * - 页内返回箭头按下预备，滑出/取消立即撤销
 * - 边缘返回取消、关闭中重开、原卡丢失时立即作废过期版本
 */
internal class ReturnPreparation {
    enum class State {
        Idle,
        SettledReady,
        BackArrowPressed,
        EdgeGestureActive,
        Cancelled,
        OriginLost,
    }

    var state: State = State.Idle
        private set
    var revision: Long = 0L
        private set
    var validatedLanding: Rect? = null
        private set
    var prepareReady: Boolean = false
        private set

    fun onDetailState(
        coveredFromOrigin: Boolean,
        settling: Boolean,
        origin: ExpandOrigins.Origin?,
        hasHomeBackdrop: Boolean,
    ) {
        if (!coveredFromOrigin || origin == null || origin.gone) {
            if (state != State.Idle && state != State.OriginLost) invalidate(State.OriginLost)
            else if (!coveredFromOrigin) reset()
            return
        }
        if (settling) {
            if (state == State.SettledReady) invalidate(State.Idle)
            return
        }
        if (!hasHomeBackdrop) {
            if (state != State.Idle) invalidate(State.Idle)
            return
        }
        val landing = origin.source?.liveBounds() ?: origin.fallbackBounds
        if (landing.width <= 0f || landing.height <= 0f) {
            invalidate(State.OriginLost)
            return
        }
        if (state == State.Idle || state == State.Cancelled || state == State.EdgeGestureActive ||
            validatedLanding != landing
        ) {
            revision++
            validatedLanding = landing
            state = State.SettledReady
            prepareReady = false
        }
    }

    /** 仅在异步/空闲准备真正完成且版本号仍匹配时标记就绪。 */
    fun markReady(forRevision: Long): Boolean {
        if (forRevision != revision || state !in READY_ELIGIBLE_STATES) return false
        prepareReady = true
        return true
    }

    fun onBackArrowPress(): Long? {
        if (state != State.SettledReady && state != State.Cancelled) return null
        revision++
        state = State.BackArrowPressed
        prepareReady = false
        return revision
    }

    fun onBackArrowCancel() {
        if (state == State.BackArrowPressed) invalidate(State.Cancelled)
    }

    /** 返回提交总是立即放行，返回当前版本是否已就绪（未就绪不等待）。 */
    fun consumeForReturn(): Boolean {
        val hit = prepareReady && state in READY_ELIGIBLE_STATES
        reset()
        return hit
    }

    fun onEdgeGestureStart() {
        if (state == State.Idle || state == State.OriginLost) return
        revision++
        state = State.EdgeGestureActive
    }

    fun onEdgeGestureCancel() {
        if (state == State.EdgeGestureActive) invalidate(State.Cancelled)
    }

    fun onReopen() = invalidate(State.Cancelled)

    fun onOriginLost() = invalidate(State.OriginLost)

    fun reset() {
        revision++
        state = State.Idle
        validatedLanding = null
        prepareReady = false
    }

    private fun invalidate(next: State) {
        revision++
        state = next
        prepareReady = false
        if (next == State.OriginLost || next == State.Idle) validatedLanding = null
    }

    private companion object {
        val READY_ELIGIBLE_STATES = setOf(State.SettledReady, State.BackArrowPressed, State.EdgeGestureActive)
    }
}

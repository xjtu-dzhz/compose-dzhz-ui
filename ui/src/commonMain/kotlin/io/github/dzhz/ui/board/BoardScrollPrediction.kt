package io.github.dzhz.ui.board

import kotlin.math.abs

internal enum class ScrollDirection { Idle, Down, Up }

internal data class ScrollLookahead(
    val abovePx: Float,
    val belowPx: Float,
    val residentBelowPx: Float,
    val direction: ScrollDirection,
)

/**
 * 看板滚动方向与速度预测器（仅调整准备范围，与驻留纹理上限分开控制）。
 * 急停、反向或重新抓取时立即切换或重置，不产生副作用，不干预滚动物理或手势。
 */
internal class BoardScrollPredictor(
    private val residentBelowFactor: Float = 2f,
    private val maxLookaheadFactor: Float = 3f,
    private val minVelocityPxPerSec: Float = 120f,
) {
    private var lastOffsetPx: Int? = null
    private var lastFrameNs: Long = Long.MIN_VALUE
    var direction: ScrollDirection = ScrollDirection.Idle
        private set
    var velocityPxPerSec: Float = 0f
        private set

    fun update(offsetPx: Int, frameNs: Long, viewportHeightPx: Int) {
        val prevOffset = lastOffsetPx
        val prevNs = lastFrameNs
        lastOffsetPx = offsetPx
        lastFrameNs = frameNs
        if (prevOffset == null || prevNs == Long.MIN_VALUE || frameNs <= prevNs || viewportHeightPx <= 0) {
            return
        }
        val delta = offsetPx - prevOffset
        if (delta == 0) {
            direction = ScrollDirection.Idle
            velocityPxPerSec = 0f
            return
        }
        val dtSec = (frameNs - prevNs) / 1e9f
        val instantVelocity = delta / dtSec.coerceAtLeast(1e-4f)
        val nextDir = if (delta > 0) ScrollDirection.Down else ScrollDirection.Up
        if (direction != ScrollDirection.Idle && direction != nextDir) {
            // 反向立即清零旧速度，不等平滑衰减。
            velocityPxPerSec = instantVelocity
        } else {
            velocityPxPerSec = velocityPxPerSec * 0.4f + instantVelocity * 0.6f
        }
        direction = nextDir
    }

    /** 急停、手势重抓或离开页面时立即清除预测状态。 */
    fun reset() {
        lastOffsetPx = null
        lastFrameNs = Long.MIN_VALUE
        direction = ScrollDirection.Idle
        velocityPxPerSec = 0f
    }

    fun lookahead(viewportHeightPx: Int): ScrollLookahead {
        val vh = viewportHeightPx.coerceAtLeast(0).toFloat()
        val resident = vh * residentBelowFactor
        val speedFactor = if (abs(velocityPxPerSec) >= minVelocityPxPerSec) {
            (abs(velocityPxPerSec) / vh.coerceAtLeast(1f)).coerceIn(0f, maxLookaheadFactor - residentBelowFactor)
        } else {
            0f
        }
        return when (direction) {
            ScrollDirection.Down -> ScrollLookahead(
                abovePx = vh * 0.5f,
                belowPx = resident + vh * speedFactor,
                residentBelowPx = resident,
                direction = direction,
            )
            ScrollDirection.Up -> ScrollLookahead(
                abovePx = vh * (1f + speedFactor),
                belowPx = resident,
                residentBelowPx = resident,
                direction = direction,
            )
            ScrollDirection.Idle -> ScrollLookahead(
                abovePx = vh * 0.5f,
                belowPx = resident,
                residentBelowPx = resident,
                direction = direction,
            )
        }
    }
}

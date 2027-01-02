package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.time.TimeSource

internal val LocalPreparationBudget = staticCompositionLocalOf<PreparationBudget?> { null }

/**
 * 统一跨帧准备预算（每个窗口只在 UI 线程分配和归还）。
 * 将 Tab 预组合、着色器编译、按压预录、首页小区域预绘、滚动预测和返回准备纳入同一份额度：
 * - CPU 执行切片限制与后台墙钟耗时分离
 * - GPU 在途工作上限（[maxGpuInFlight]）
 * - 额外纹理字节上限（支持 0 / 8 / 16 / 32 MiB 实验档位）
 * - 输入抢占（[onUserInput]）与长帧/超预算熔断暂停
 */
internal class PreparationBudget(
    private val available: () -> Boolean,
    private val clock: () -> Long = TimeSource.Monotonic.markNow().let { start ->
        { start.elapsedNow().inWholeNanoseconds }
    },
    private val maxTextureBytes: Long = DEFAULT_MAX_TEXTURE_BYTES,
    private val maxGpuInFlight: Int = 1,
    initialRefreshRate: Float = 60f,
) {
    enum class Part { Tab, Shader, Press, Home, Scroll, Return }

    private var active: Ticket? = null
    private var retryAfter = 0L
    private var inputEpoch = 0
    private var consecutiveOverruns = 0

    var refreshRateHz: Float = sanitizeHz(initialRefreshRate)
        private set
    var frameBudgetNs: Long = computeFrameBudgetNs(refreshRateHz)
        private set
    var currentAllocatedBytes: Long = 0L
        private set
    var currentGpuInFlight: Int = 0
        private set

    val isPaused: Boolean get() = clock() < retryAfter

    inner class Ticket internal constructor(
        val part: Part,
        val bytes: Long,
        private val createdEpoch: Int,
    ) {
        private val started = clock()
        private var gpuStarted = false
        private var released = false

        fun valid(): Boolean =
            !released && active === this && available() &&
                (part == Part.Press || createdEpoch == inputEpoch)

        fun beginGpu(): Boolean {
            if (!valid() || gpuStarted || currentGpuInFlight >= maxGpuInFlight) return false
            gpuStarted = true
            currentGpuInFlight++
            return true
        }

        fun release() = release(overrun = false)

        fun release(overrun: Boolean) {
            if (released) return
            released = true
            if (active === this) active = null
            if (gpuStarted) {
                gpuStarted = false
                currentGpuInFlight = (currentGpuInFlight - 1).coerceAtLeast(0)
            }
            if (bytes > 0L) {
                currentAllocatedBytes = (currentAllocatedBytes - bytes).coerceAtLeast(0L)
            }
            val now = clock()
            // 只计 UI 同步执行切片，不把后台任务经过的墙钟时间当作 UI 占用。
            if (part == Part.Tab && now - started > TAB_SLICE_LIMIT_NS) {
                retryAfter = maxOf(retryAfter, now + TAB_PAUSE_NS)
            }
            if (overrun) {
                consecutiveOverruns++
                val pause = if (consecutiveOverruns >= 2) OVERRUN_HEAVY_PAUSE_NS
                else maxOf(frameBudgetNs * 4L, OVERRUN_MIN_PAUSE_NS)
                retryAfter = maxOf(retryAfter, now + pause)
            } else {
                consecutiveOverruns = 0
            }
        }
    }

    fun request(part: Part): Ticket? = request(part, 0L)

    fun request(part: Part, bytes: Long): Ticket? {
        if (bytes < 0L) return null
        if (active != null || !available() || clock() < retryAfter) return null
        if (bytes > 0L && (maxTextureBytes <= 0L || currentAllocatedBytes + bytes > maxTextureBytes)) return null
        currentAllocatedBytes += bytes
        return Ticket(part, bytes, inputEpoch).also { active = it }
    }

    /** 新输入抢占：立即令当前非按压类投机票据失效，并让出短冷却窗口。 */
    fun onUserInput() {
        inputEpoch++
        val now = clock()
        val yieldNs = (frameBudgetNs * 2L).coerceIn(MIN_INPUT_YIELD_NS, MAX_INPUT_YIELD_NS)
        retryAfter = maxOf(retryAfter, now + yieldNs)
    }

    /** 刷新率变化只更新周期预算，不清空已有有效资源。 */
    fun updateRefreshRate(hz: Float) {
        refreshRateHz = sanitizeHz(hz)
        frameBudgetNs = computeFrameBudgetNs(refreshRateHz)
    }

    /** 记录实际帧耗时；超过 1.5 倍刷新周期时暂停投机性准备。 */
    fun recordFrameDuration(elapsedNs: Long, hz: Float = refreshRateHz) {
        updateRefreshRate(hz)
        if (elapsedNs <= 0L) return
        if (elapsedNs > (frameBudgetNs * 1.5).toLong()) {
            consecutiveOverruns++
            val pause = if (consecutiveOverruns >= 2) OVERRUN_HEAVY_PAUSE_NS
            else maxOf(frameBudgetNs * 4L, OVERRUN_MIN_PAUSE_NS)
            retryAfter = maxOf(retryAfter, clock() + pause)
        } else {
            consecutiveOverruns = 0
        }
    }

    companion object {
        const val TIER_OFF_BYTES: Long = 0L
        const val TIER_8_MIB_BYTES: Long = 8L * 1024 * 1024
        const val TIER_16_MIB_BYTES: Long = 16L * 1024 * 1024
        const val TIER_32_MIB_BYTES: Long = 32L * 1024 * 1024
        const val DEFAULT_MAX_TEXTURE_BYTES: Long = TIER_8_MIB_BYTES

        private const val TAB_SLICE_LIMIT_NS: Long = 4_000_000L
        private const val TAB_PAUSE_NS: Long = 120_000_000L
        private const val OVERRUN_MIN_PAUSE_NS: Long = 60_000_000L
        private const val OVERRUN_HEAVY_PAUSE_NS: Long = 250_000_000L
        private const val MIN_INPUT_YIELD_NS: Long = 16_000_000L
        private const val MAX_INPUT_YIELD_NS: Long = 48_000_000L

        private fun sanitizeHz(hz: Float): Float = if (hz.isFinite() && hz > 0f) hz else 60f
        private fun computeFrameBudgetNs(hz: Float): Long = (1_000_000_000.0 / hz).toLong()
    }
}

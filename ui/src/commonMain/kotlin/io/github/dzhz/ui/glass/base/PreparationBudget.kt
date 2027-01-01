package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.time.TimeSource

internal val LocalPreparationBudget = staticCompositionLocalOf<PreparationBudget?> { null }

// 每个窗口只在 UI 线程分配和归还。后台编译与 Tab 预组合不同时开始。
internal class PreparationBudget(
    private val available: () -> Boolean,
    private val clock: () -> Long = TimeSource.Monotonic.markNow().let { start ->
        { start.elapsedNow().inWholeNanoseconds }
    },
) {
    enum class Part { Tab, Shader }

    private var active: Ticket? = null
    private var retryAfter = 0L

    inner class Ticket internal constructor(private val part: Part) {
        private val started = clock()

        fun valid(): Boolean = active === this && available()

        fun release() {
            if (active !== this) return
            active = null
            // 只计 UI 同步执行切片，不把后台任务经过的墙钟时间当作 UI 占用。
            if (part == Part.Tab) {
                val now = clock()
                if (now - started > 4_000_000L) retryAfter = now + 120_000_000L
            }
        }
    }

    fun request(part: Part): Ticket? {
        if (active != null || !available() || clock() < retryAfter) return null
        return Ticket(part).also { active = it }
    }
}

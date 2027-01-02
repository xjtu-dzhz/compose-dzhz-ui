package io.github.dzhz.ui.glass.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.channels.Channel
import kotlin.time.TimeSource

/**
 * 跨帧未来帧准备调度器（#98 P0）。
 * 与 [PreparationBudget] 共用同一份 CPU / GPU / 纹理字节额度与输入抢占状态：
 * - [Mode.Off]：完全跳过调度；
 * - [Mode.Sequential]：按入队 FIFO 顺序分帧执行；
 * - [Mode.HeavyFirst]：按 [Task.estimatedCostMs] 降序（同权重按 FIFO）分帧执行。
 */
internal class FramePreparationScheduler(
    private val budget: PreparationBudget,
    val mode: Mode = Mode.Off,
    private val clock: () -> Long = TimeSource.Monotonic.markNow().let { start ->
        { start.elapsedNow().inWholeNanoseconds }
    },
) {
    enum class Mode {
        Off,
        Sequential,
        HeavyFirst,
        ;

        companion object {
            fun parse(raw: String): Mode = when (raw.lowercase()) {
                "seq", "sequential" -> Sequential
                "heavy", "heavyfirst", "heavy_first" -> HeavyFirst
                else -> Off
            }
        }
    }

    data class Task(
        val id: String,
        val part: PreparationBudget.Part,
        val estimatedCostMs: Float,
        val estimatedBytes: Long = 0L,
        val run: () -> Boolean,
    )

    private class QueuedTask(val task: Task, val seq: Long)

    private val queue = ArrayList<QueuedTask>()
    private val workSignal = Channel<Unit>(Channel.CONFLATED)
    private var nextSeq = 0L

    var completedCount: Int = 0
        private set
    var deferredCount: Int = 0
        private set
    var preemptedCount: Int = 0
        private set
    var totalCpuMs: Float = 0f
        private set

    val pendingCount: Int get() = queue.size

    fun enqueue(task: Task) {
        if (mode == Mode.Off) return
        if (queue.any { it.task.id == task.id }) return
        queue.add(QueuedTask(task, nextSeq++))
        workSignal.trySend(Unit)
    }

    /** 队列为空时挂起等待新任务，避免空闲帧持续唤醒 Compose 帧循环。 */
    internal suspend fun awaitWork() {
        while (queue.isEmpty()) {
            workSignal.receive()
        }
    }

    fun cancel(id: String): Boolean = queue.removeAll { it.task.id == id }

    fun clear() {
        queue.clear()
    }

    /**
     * 在当前帧内按预算执行一批准备任务，返回本帧完成的任务数。
     * - 每帧预算 = (frameBudgetNs * 0.30).coerceIn(2.0 ms, 4.5 ms)
     * - 申请不到票据（输入抢占、超预算冷却或纹理额度不足）立即停止并累加 [preemptedCount]
     * - 达到单帧切片上限后将剩余任务延后至下一帧并累加 [deferredCount]
     */
    fun runFrameSlice(): Int {
        if (mode == Mode.Off || queue.isEmpty()) return 0
        val frameMs = budget.frameBudgetNs / 1_000_000f
        val maxSliceMs = (frameMs * 0.30f).coerceIn(2.0f, 4.5f)
        val sliceStartNs = clock()
        var spentMs = 0f
        var executed = 0

        while (queue.isNotEmpty()) {
            if (executed > 0 && spentMs >= maxSliceMs) {
                deferredCount += queue.size
                break
            }
            val nextIdx = pickNextIndex()
            val entry = queue[nextIdx]
            val ticket = budget.request(entry.task.part, entry.task.estimatedBytes)
            if (ticket == null) {
                preemptedCount++
                break
            }
            queue.removeAt(nextIdx)
            val t0 = clock()
            val ok = try {
                entry.task.run()
            } finally {
                val dtMs = ((clock() - t0).coerceAtLeast(0L)) / 1_000_000f
                totalCpuMs += dtMs
                spentMs = ((clock() - sliceStartNs).coerceAtLeast(0L)) / 1_000_000f
                ticket.release(overrun = spentMs > maxSliceMs * 2f)
            }
            if (ok) {
                completedCount++
                executed++
            }
        }
        return executed
    }

    private fun pickNextIndex(): Int {
        if (mode != Mode.HeavyFirst) return 0
        var bestIdx = 0
        var best = queue[0]
        for (i in 1 until queue.size) {
            val cur = queue[i]
            if (cur.task.estimatedCostMs > best.task.estimatedCostMs ||
                (cur.task.estimatedCostMs == best.task.estimatedCostMs && cur.seq < best.seq)
            ) {
                bestIdx = i
                best = cur
            }
        }
        return bestIdx
    }

    fun summary(): String {
        val hundredths = (totalCpuMs * 100f).toInt()
        val whole = hundredths / 100
        val frac = (hundredths % 100).let { if (it < 0) -it else it }.toString().padStart(2, '0')
        return "mode=$mode completed=$completedCount deferred=$deferredCount preempted=$preemptedCount pending=${queue.size} cpuMs=$whole.$frac"
    }
}

/**
 * 面向宿主模块的跨帧准备调度器开关包装（[mode]: "off" / "seq" / "heavy"）。
 * 提供 [LocalPreparationBudget]，并在首帧后的空闲帧驱动轻量准备任务，同时响应触摸按下立即抢占。
 */
@Composable
fun WithFramePreparationScheduler(
    mode: String,
    active: Boolean = true,
    onSummary: (String) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val parsed = remember(mode) { FramePreparationScheduler.Mode.parse(mode) }
    if (parsed == FramePreparationScheduler.Mode.Off) {
        content()
        return
    }
    val budget = remember(active) {
        PreparationBudget(available = { active })
    }
    val scheduler = remember(budget, parsed) {
        FramePreparationScheduler(budget = budget, mode = parsed)
    }
    LaunchedEffect(scheduler, active) {
        if (!active) return@LaunchedEffect
        while (true) {
            scheduler.awaitWork()
            var prevFrameNs = 0L
            while (scheduler.pendingCount > 0) {
                val nowNs = withFrameNanos { it }
                if (prevFrameNs > 0L) {
                    budget.recordFrameDuration(nowNs - prevFrameNs)
                }
                prevFrameNs = nowNs
                scheduler.runFrameSlice()
            }
            onSummary(scheduler.summary())
        }
    }
    val preemptModifier = Modifier.pointerInput(budget) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press) {
                    budget.onUserInput()
                }
            }
        }
    }
    CompositionLocalProvider(LocalPreparationBudget provides budget) {
        Box(Modifier.fillMaxSize().then(preemptModifier)) {
            content()
        }
    }
}

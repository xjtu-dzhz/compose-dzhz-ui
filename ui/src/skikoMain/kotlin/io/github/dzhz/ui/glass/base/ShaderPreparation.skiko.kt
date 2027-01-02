package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.dzhz.ui.glass.WallpaperGlassShader
import io.github.dzhz.ui.glass.WallpaperGlassShaderString
import io.github.dzhz.ui.glass.live.GlassCausticShader
import io.github.dzhz.ui.glass.live.SpotlightShader
import io.github.dzhz.ui.glass.live.glassFloatingStandaloneShader
import io.github.dzhz.ui.glass.live.topBarGradientSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import org.jetbrains.skia.RuntimeEffect
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

// UI 线程创建和撤回票据。后台完成一项即可交接，启动期间无需等待 UI 消息循环空闲。
@OptIn(ExperimentalAtomicApi::class)
private class StartupTicket {
    private object Retired
    private val slot = AtomicReference<Any?>(null)
    val requested get() = slot.load() == null
    val ready get() = slot.load() is RuntimeEffect

    fun publish(effect: RuntimeEffect) {
        if (!slot.compareAndSet(null, effect)) effect.close()
    }

    fun retire(): RuntimeEffect? = slot.exchange(Retired) as? RuntimeEffect
}

// 首次组合就需要聚光，接着绘制底栏和焦散。最后预备首次壁纸快照到达才会用到的折射。
internal fun startupGlassSources(): List<String> =
    listOf(SpotlightShader, glassFloatingStandaloneShader(), GlassCausticShader, WallpaperGlassShaderString)

internal fun needsStartupProgram(source: String): Boolean =
    if (source == WallpaperGlassShaderString) WallpaperGlassShader.needsProgram
    else !SharedRuntimeShaders.containsProgram(source)

private suspend fun compileIdleProgram(text: String): RuntimeEffect {
    // 切回 UI 线程途中可能取消。关闭未能交接的原生程序。
    var compiled: RuntimeEffect? = null
    try {
        withContext(Dispatchers.Default) { compiled = RuntimeEffect.makeForShader(text) }
        return checkNotNull(compiled)
    } catch (failure: Throwable) {
        compiled?.close()
        throw failure
    }
}

/**
 * 只在宿主 UI 线程持有待领取的 SkSL 程序。交给实际创建者后立即移出，由它决定生命周期。
 * 不缓存可变 builder，不持有页面、截图、图层或 GL 上下文。驱动生成的 GPU 程序仍归 Skia 管理。
 */
internal class ShaderPreparation(private val capacity: Int = 2) {
    private val prepared = mutableMapOf<String, RuntimeEffect>()
    // 每次申请独立标记。暂停后重新进入时，旧任务不能占用名额或删除新任务。
    private val pending = mutableMapOf<String, Any>()
    internal var hits = 0
        private set
    internal var late = 0
        private set
    internal var unused = 0
        private set
    internal var queued = 0
        private set
    internal var completed = 0
        private set
    internal var discarded = 0
        private set

    internal fun summary(): String =
        "queued=$queued completed=$completed hits=$hits late=$late unused=$unused discarded=$discarded"
    private var owners = 0
    private var firstWallpaper: RuntimeEffect? = null

    suspend fun withOwner(block: suspend () -> Unit) {
        owners++
        try {
            block()
        } finally {
            if (--owners == 0) releaseUnused(firstWallpaper)
        }
    }

    // 首绘与看板协程接管之间可能暂时没有 owner。只保留已经编好的壁纸程序，仍占原来的名额。
    // 只在 UI 线程操作。没有就绪的票据就让正式绘制按原路径领取，不等待后台任务。
    suspend fun bridgeFirstWallpaper(lifecycle: Lifecycle) {
        val source = WallpaperGlassShaderString
        if (firstWallpaper != null || lifecycle.currentState != Lifecycle.State.RESUMED) return
        val effect = prepared[source] ?: run {
            val ticket = pending[source] as? StartupTicket ?: return
            if (!ticket.ready) return
            pending.remove(source)
            checkNotNull(ticket.retire()).also { prepared[source] = it }
        }
        firstWallpaper = effect
        try {
            withTimeoutOrNull(600) {
                lifecycle.currentStateFlow.first { it != Lifecycle.State.RESUMED }
            }
        } finally {
            if (firstWallpaper === effect) {
                firstWallpaper = null
                if (owners == 0 && prepared[source] === effect) {
                    prepared.remove(source)
                    unused++
                    effect.close()
                }
            }
        }
    }

    fun take(source: String): RuntimeEffect? {
        val ticket = pending.remove(source)
        val effect = prepared.remove(source) ?: (ticket as? StartupTicket)?.retire()
        if (effect === firstWallpaper) firstWallpaper = null
        if (effect != null) hits++ else if (ticket != null) late++
        return effect
    }

    fun clear() {
        firstWallpaper = null
        releaseUnused(null)
    }

    private fun releaseUnused(keep: RuntimeEffect?) {
        for (ticket in pending.values) {
            val effect = (ticket as? StartupTicket)?.retire() ?: continue
            unused++
            effect.close()
        }
        pending.clear()
        val entries = prepared.entries.iterator()
        while (entries.hasNext()) {
            val effect = entries.next().value
            if (effect === keep) continue
            entries.remove()
            unused++
            effect.close()
        }
    }

    suspend fun startupBatch(
        sources: List<String>,
        needed: (String) -> Boolean,
        compile: (String) -> RuntimeEffect = { RuntimeEffect.makeForShader(it) },
    ) {
        // 启动期最多占四个名额。窗口密度就绪时，只用剩余名额预备顶栏。
        val batch = mutableMapOf<String, StartupTicket>()
        for (source in sources) {
            if (prepared.size + pending.size >= 4) break
            if (source in prepared || source in pending || !needed(source)) continue
            val ticket = StartupTicket()
            batch[source] = ticket
            pending[source] = ticket
            queued++
        }
        if (batch.isEmpty()) return
        var complete = false
        try {
            withContext(Dispatchers.Default) {
                for ((source, ticket) in batch) {
                    yield()
                    if (!ticket.requested) continue
                    try {
                        ticket.publish(compile(source))
                        completed++
                    } catch (failure: Error) {
                        // 与空闲准备相同，Skiko 编译失败保留原来的按需路径。
                        if (failure::class != Error::class) throw failure
                    }
                }
            }
            complete = true
        } finally {
            for ((source, ticket) in batch) {
                if (pending[source] !== ticket) continue
                pending.remove(source)
                val effect = ticket.retire() ?: continue
                if (complete && needed(source)) prepared[source] = effect else {
                    discarded++
                    effect.close()
                }
            }
        }
    }

    suspend fun prepare(
        source: String,
        needed: () -> Boolean,
        compile: suspend (String) -> RuntimeEffect = ::compileIdleProgram,
    ) {
        if (prepared.size + pending.size >= capacity || source in prepared || source in pending || !needed()) return
        val ticket = Any()
        pending[source] = ticket
        queued++
        try {
            val effect = compile(source)
            completed++
            try {
                if (pending[source] === ticket && needed()) prepared[source] = effect
            } finally {
                if (prepared[source] !== effect) {
                    discarded++
                    effect.close()
                }
            }
        } finally {
            if (pending[source] === ticket) pending.remove(source)
        }
    }
}

internal val idlePrograms = ShaderPreparation()

// 已经绘制过悬浮导航的看板才预备顶栏。只准备 SkSL，不涉及 EGL 或后端程序。
internal fun glassPreparationOrder(density: Float, has: (String) -> Boolean): List<String> =
    if (has(GlassCausticShader)) topBarGradientSources(density).filterNot(has) else emptyList()

internal fun missedWarmupFrame(elapsedNanos: Long, refreshRate: Float): Boolean {
    val hz = refreshRate.takeIf { it.isFinite() && it > 0f } ?: 60f
    // 两次回调相距超过 1.5 个周期时先让出时间，容忍正常的时钟抖动。
    return elapsedNanos <= 0 || elapsedNanos > 1_500_000_000.0 / hz
}

// 刷新率可能因触摸频繁变化。只更新帧预算，不能因此重启看板协程、清空待领取的程序。
@Composable
internal fun rememberBoardPreparation(
    lifecycle: Lifecycle,
    density: Float,
    refreshRate: Float,
    available: () -> Boolean,
    budget: PreparationBudget? = null,
): BoardPreparation {
    val rate = rememberUpdatedState(refreshRate)
    LaunchedEffect(lifecycle) { idlePrograms.bridgeFirstWallpaper(lifecycle) }
    return remember<BoardPreparation>(lifecycle, density, available, budget) {
        { idle ->
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val ready = { available() && idle() }
                idlePrograms.withOwner {
                    snapshotFlow(ready).collectLatest {
                        if (it) prepareGlassPrograms(density, { rate.value }, ready, budget)
                    }
                }
            }
        }
    }
}

private suspend fun prepareGlassPrograms(
    density: Float, refreshRate: () -> Float, ready: () -> Boolean, budget: PreparationBudget?,
) {
    // 让首帧、首次布局及转场先退出。期间页面变化或宿主暂停会取消本轮。
    delay(360)
    if (!ready()) return
    val cache = SharedRuntimeShaders
    for (source in glassPreparationOrder(density, cache::containsProgram)) {
        // 每次只领一项。先等一对正常帧，刚发生长帧时留出恢复窗口。
        val start = withFrameNanos { it }
        val end = withFrameNanos { it }
        if (missedWarmupFrame(end - start, refreshRate())) delay(160)
        if (!ready()) return
        // 预备失败不改变原来的按需编译和各材质原有回退逻辑。
        val permit = budget?.request(PreparationBudget.Part.Shader)
        if (budget != null && permit == null) return
        try {
            idlePrograms.prepare(source, { ready() && permit?.valid() != false && !cache.containsProgram(source) })
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Error) {
            if (failure::class != Error::class) throw failure
            // Skiko 在 SkSL 编译失败时抛出 Error；保留按需初始化的原始处理。
        } finally {
            permit?.release()
        }
    }
}

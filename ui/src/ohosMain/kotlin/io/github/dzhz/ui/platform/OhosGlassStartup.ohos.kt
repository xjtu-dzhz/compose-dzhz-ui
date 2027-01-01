package io.github.dzhz.ui.platform

import io.github.dzhz.ui.glass.base.SharedRuntimeShaders
import io.github.dzhz.ui.glass.base.idlePrograms
import io.github.dzhz.ui.glass.base.startupGlassSources
import io.github.dzhz.ui.glass.live.topBarGradientSources
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 可选的启动期 SkSL 准备。在安装主线程处理器后由宿主 UI 线程创建，首帧或窗口销毁时关闭。
 * 仅后台编译 CPU 程序，不创建图层、GL 上下文或可变的着色器实例。界面不等待其完成。
 */
class OhosGlassStartup : AutoCloseable {
    private val density = CompletableDeferred<Float>()
    private val job = CoroutineScope(Dispatchers.Main).launch(start = CoroutineStart.UNDISPATCHED) {
        // 窗口始终未挂载时也释放资源。这是任务上限，不是启动等待时间。
        withTimeoutOrNull(2_000) {
            if (skiaLowMemory) return@withTimeoutOrNull
            idlePrograms.withOwner {
                val needed = { source: String -> !skiaLowMemory && !SharedRuntimeShaders.containsProgram(source) }
                idlePrograms.startupBatch(startupGlassSources(), needed)
                val scale = density.await()
                idlePrograms.startupBatch(topBarGradientSources(scale), needed)
                awaitCancellation()
            }
        }
    }

    fun onDensityAvailable(scale: Float) {
        density.complete(scale)
    }

    override fun close() = job.cancel()
}

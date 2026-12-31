package io.github.dzhz.ui.rive

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.rive.RenderContextStatus
import app.rive.Result
import app.rive.Rive
import app.rive.RiveFileSource
import app.rive.RiveFrameRate
import app.rive.RivePointerInputMode
import app.rive.ViewModelInstance
import app.rive.ViewModelSource
import app.rive.core.RiveWorker
import app.rive.rememberArtboardResult
import app.rive.rememberRiveFile
import app.rive.rememberStateMachineResult
import app.rive.rememberViewModelInstanceResult
import app.rive.runtime.kotlin.core.ViewModel.PropertyDataType
import kotlinx.coroutines.CancellationException

private const val TAG = "DzhzRive"
private val FRAME_RATE = RiveFrameRate.Capped(60f)

/** 用 rive-android 加载素材。可复用同一个源，每个播放位置单独持有画板、状态机和属性。 */
public fun androidRiveSource(source: RiveFileSource): RiveSource = AndroidRiveSource(source)

private class AndroidRiveSource(private val source: RiveFileSource) : RiveSource {
    @Composable
    override fun Render(
        binding: RiveBinding,
        playing: Boolean,
        modifier: Modifier,
        onReady: (Map<String, RiveProperty>, RiveSink) -> Unit,
        onFailed: () -> Unit,
    ) {
        val context = LocalContext.current
        val worker = remember { WorkerLease(context) }.worker ?: return LoadFailure(onFailed)
        // SDK 检测到上下文丢失后会永久停止绘制，已就绪的会话也要回退。
        val status by worker.renderContextStatus.collectAsState()
        if (status == RenderContextStatus.Lost) return LoadFailure(onFailed)
        val file = when (val result = rememberRiveFile(source, worker)) {
            is Result.Loading -> return
            is Result.Error -> return LoadFailure(onFailed, result.throwable)
            is Result.Success -> result.value
        }
        // SDK 写入缺失属性时只打日志，在创建实例、画板和状态机之前核对必需属性。
        val name = binding.viewModelName
        val fail by rememberUpdatedState(onFailed)
        var properties by remember(file, name) { mutableStateOf<Map<String, RiveProperty>?>(null) }
        LaunchedEffect(file, name) {
            try {
                val found = file.getViewModelProperties(name)
                properties = buildMap {
                    for (property in found) {
                        when (property.type) {
                            PropertyDataType.NUMBER -> put(property.name, RiveProperty.NUMBER)
                            PropertyDataType.TRIGGER -> put(property.name, RiveProperty.TRIGGER)
                            else -> Unit
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cannot read Rive ViewModel properties", e)
                fail()
            }
        }
        val schema = properties ?: return
        if (!binding.accepts(schema)) return LoadFailure(onFailed)
        val model = remember(name) { ViewModelSource.Named(name).defaultInstance() }
        val instance = when (val result = rememberViewModelInstanceResult(file, model)) {
            is Result.Loading -> return
            is Result.Error -> return LoadFailure(onFailed, result.throwable)
            is Result.Success -> result.value
        }
        // 显式检查画板和状态机，避免 SDK 对缺失项静默留白。
        val artboard = when (val result = rememberArtboardResult(file)) {
            is Result.Loading -> return
            is Result.Error -> return LoadFailure(onFailed, result.throwable)
            is Result.Success -> result.value
        }
        val machine = when (val result = rememberStateMachineResult(artboard)) {
            is Result.Loading -> return
            is Result.Error -> return LoadFailure(onFailed, result.throwable)
            is Result.Success -> result.value
        }

        val sink = remember(instance) { AndroidSink(instance) }
        val ready by rememberUpdatedState(onReady)
        DisposableEffect(sink) { onDispose { sink.disposed = true } }
        Rive(
            file = file,
            modifier = modifier,
            playing = playing,
            artboard = artboard,
            stateMachine = machine,
            viewModelInstance = instance,
            pointerInputMode = RivePointerInputMode.PassThrough,
            frameRate = FRAME_RATE,
            onBitmapAvailable = {
                // 纹理重新挂载或异步回调晚于页面离开时，不能重复交付或访问已关闭的实例。
                if (!sink.disposed && !sink.delivered) {
                    sink.delivered = true
                    ready(schema, sink)
                }
            },
        )
    }
}

@Composable
private fun LoadFailure(onFailed: () -> Unit, cause: Throwable? = null) {
    val fail by rememberUpdatedState(onFailed)
    LaunchedEffect(Unit) {
        if (cause != null) Log.w(TAG, "Cannot open Rive asset", cause)
        fail()
    }
}

private class AndroidSink(private val instance: ViewModelInstance) : RiveSink {
    var delivered = false
    var disposed = false

    override fun number(name: String, value: Float) {
        if (!disposed) instance.setNumber(name, value)
    }

    override fun fire(name: String) {
        if (!disposed) instance.fireTrigger(name)
    }
}

/** 组合可能中途作废，那时 DisposableEffect 不会执行。 */
private class WorkerLease(context: Context) : RememberObserver {
    private var shared = SharedWorker.acquire(context)
    val worker: RiveWorker? get() = shared?.worker

    override fun onRemembered() = Unit
    override fun onForgotten() = release()
    override fun onAbandoned() = release()

    private fun release() {
        val held = shared ?: return
        shared = null
        held.release()
    }
}

/** 主线程共享一条工作线程和一个 GL 上下文，最后一个实例离开时释放，不启动音频引擎。 */
private class SharedWorker private constructor(val worker: RiveWorker) {
    private var users = 0

    fun release() {
        if (--users > 0) return
        if (current === this) current = null
        worker.release(TAG, "No active Rive players")
    }

    companion object {
        private var current: SharedWorker? = null

        fun acquire(context: Context): SharedWorker? {
            // 旧会话可能尚未退出。新挂载不能复用失效的 worker，两者各自计数和释放。
            val shared = current?.takeIf { it.worker.renderContextStatus.value == RenderContextStatus.Ready } ?: try {
                app.rive.runtime.kotlin.core.Rive.init(context.applicationContext)
                SharedWorker(RiveWorker()).also { current = it }
            } catch (e: Throwable) {
                // 缺失或不匹配的原生库会抛出 LinkageError。
                if (e is CancellationException || (e !is LinkageError && e !is Exception)) throw e
                Log.w(TAG, "Cannot initialize Rive worker", e)
                return null
            }
            shared.users++
            return shared
        }
    }
}

package io.github.dzhz.ui.rive

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException

/**
 * 一次挂载的输入端，只在界面线程调用。只接受 [RiveBinding] 声明且类型匹配的属性。
 * 暂停时保留数值的最新状态，忽略一次性事件，回到前台不补播。卸载后写入无效。
 */
class RiveSession internal constructor(
    binding: RiveBinding,
    schema: Map<String, RiveProperty>,
    private var sink: RiveSink?,
    active: Boolean,
    private var onFailure: (() -> Unit)?,
) : RiveSink {
    val properties = (binding.required + binding.optional).filter { (name, kind) -> schema[name] == kind }
    var isPlaying by mutableStateOf(active)
        private set
    internal var pending by mutableStateOf(false)
        private set
    private val values = linkedMapOf<String, Float>()

    override fun number(name: String, value: Float) {
        if (sink == null || properties[name] != RiveProperty.NUMBER || !value.isFinite()) return
        values[name] = value
        pending = true
    }

    override fun fire(name: String) {
        if (!isPlaying || properties[name] != RiveProperty.TRIGGER) return
        flush()
        submit { fire(name) }
    }

    internal fun setActive(active: Boolean) {
        isPlaying = active && sink != null
    }

    internal fun flush() {
        if (!pending || !isPlaying) return
        pending = false
        submit { numbers(values) }
        values.clear()
    }

    private inline fun submit(block: RiveSink.() -> Unit) {
        val target = sink ?: return
        try {
            target.block()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            val fail = onFailure
            close()
            fail?.invoke()
        }
    }

    internal fun close() {
        sink = null
        onFailure = null
        isPlaying = false
        pending = false
        values.clear()
    }
}

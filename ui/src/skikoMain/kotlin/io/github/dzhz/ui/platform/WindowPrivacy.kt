package io.github.dzhz.ui.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 每个窗口在 UI 线程上统一处理宿主请求、敏感区域和取图许可。 */
internal class WindowPrivacy(
    private val read: () -> Boolean?,
    private val hostRequest: () -> Boolean? = { false },
    private val set: (Boolean) -> Boolean,
) {
    private var count = 0
    private var changed = false

    // 一次敏感状态切换就使之前的许可失效，即使取图任务运行前敏感内容已经离开。
    var capturePermit by mutableStateOf<Any?>(Any())
        private set
    val requested get() = capturePermit == null

    fun acquire(): () -> Unit {
        if (++count == 1) sync()
        var released = false
        return {
            if (!released) {
                released = true
                if (--count == 0) sync()
            }
        }
    }

    fun sync() {
        val host = hostRequest()
        val protect = host == true || count > 0
        if (protect) capturePermit = null else if (requested) capturePermit = Any()
        when {
            // 默认由宿主独占系统开关。交还控制权时不撤销仍然生效的保护。
            host == null -> changed = false
            protect && !changed && read() == false -> changed = set(true)
            !protect && changed && set(false) -> changed = false
        }
    }

    /** 和 acquire 在同一线程同步执行。后台线程只能拿到已经采集好的缩略图。 */
    fun <T> capture(permit: Any, readPixels: () -> T): T? =
        if (capturePermit === permit && count == 0 && hostRequest() != true) readPixels() else null
}

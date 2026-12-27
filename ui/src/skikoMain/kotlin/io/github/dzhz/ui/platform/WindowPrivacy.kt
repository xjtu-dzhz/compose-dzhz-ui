package io.github.dzhz.ui.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dzhz.ui.overlay.OverlayPrivacy

/** 每个窗口在 UI 线程上统一处理宿主请求、敏感区域和取图许可。 */
internal class WindowPrivacy(
    private val read: () -> Boolean?,
    private val hostRequest: () -> Boolean? = { false },
    private val set: (Boolean) -> Boolean,
) : OverlayPrivacy {
    private var count by mutableIntStateOf(0)
    private var changed = false
    private var enableFailed = false
    var releasePending by mutableStateOf(false)
        private set

    /** null 表示没有委托保护请求。只有系统确认生效后才能显示受保护的内容。 */
    var protectionConfirmed by mutableStateOf<Boolean?>(null)
        private set
    override val canDrawOverlay get() = !requested || canDrawSensitive
    val canShowWindow get() = hostRequest() != true || protectionConfirmed == true
    val canDrawSensitive get() = hostRequest() == null || protectionConfirmed == true

    // 宿主独占时，外部开关变化对 Compose 不可见，不允许缓存窗口画面。
    private var permit by mutableStateOf<Any?>(Any())
    override val capturePermit get() = if (hostRequest() == false) permit else null
    val requested get() = count > 0 || hostRequest() == true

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
        if (host == null || requested) permit = null
        when {
            // 交还控制权时不撤销仍然生效的保护。
            host == null -> {
                changed = false
                enableFailed = false
                releasePending = false
                protectionConfirmed = null
            }
            requested -> {
                protectionConfirmed = confirmProtection()
                releasePending = false
            }
            else -> {
                protectionConfirmed = null
                if (changed && set(false) && read() == false) changed = false
                releasePending = changed
                if (!changed && permit == null) permit = Any()
            }
        }
    }

    private fun confirmProtection(): Boolean {
        val active = read() ?: return false
        // 写入失败后系统属性仍可能变化。重试必须重新写入并读回，不能把它当作原有保护。
        if (active && !enableFailed && !releasePending) return true
        enableFailed = !set(true)
        if (enableFailed) return false
        changed = true
        return read() == true
    }

    /** 和 acquire 在同一线程同步执行。后台线程只能拿到已经采集好的缩略图。 */
    fun <T> capture(permit: Any, readPixels: () -> T): T? =
        if (capturePermit === permit && count == 0) readPixels() else null
}

package io.github.dzhz.ui.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** 一个窗口内可能有多个敏感区域。最后一处离开才恢复，宿主原先开启的隐私模式不动。 */
internal class WindowPrivacy(private val read: () -> Boolean?, private val set: (Boolean) -> Boolean) {
    private var count by mutableIntStateOf(0)
    private var changed = false
    val requested get() = count > 0

    fun acquire(): () -> Unit {
        if (++count == 1 && read() == false) changed = set(true)
        var released = false
        return {
            if (!released) {
                released = true
                if (--count == 0 && changed && set(false)) changed = false
            }
        }
    }
}

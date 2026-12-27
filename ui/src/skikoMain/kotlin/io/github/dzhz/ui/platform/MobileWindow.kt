package io.github.dzhz.ui.platform

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.github.dzhz.ui.HapticFeel

/** 窗口按实例持有请求。转场时前后两页都可能要求浅色图标或常亮。 */
internal class MobileWindow(
    private val feedback: HapticFeedback,
    private val lightIcons: (Boolean) -> Unit,
    private val isKeepScreenOn: () -> Boolean?,
    private val keepScreenOn: (Boolean) -> Boolean,
) : SkikoWindow {
    override val useShortEdge = false
    private var dark: Boolean? = null
    private var appliedIcons: Boolean? = null
    private var visible = false
    private var changedScreenOn = false
    private val icons = Requests { applyIcons() }
    private val screen = Requests { applyScreenOn() }

    override fun haptic(feel: HapticFeel) {
        if (!visible) return
        feedback.performHapticFeedback(when (feel) {
            HapticFeel.TICK -> HapticFeedbackType.SegmentTick
            HapticFeel.LOW_TICK -> HapticFeedbackType.SegmentFrequentTick
            HapticFeel.CLICK -> HapticFeedbackType.ContextClick
            HapticFeel.SUCCESS -> HapticFeedbackType.Confirm
            HapticFeel.ERROR -> HapticFeedbackType.Reject
        })
    }

    fun setVisible(value: Boolean) {
        visible = value
        if (!value) appliedIcons = null
        applyIcons()
        applyScreenOn()
    }

    override fun setSystemBars(darkTheme: Boolean) {
        dark = darkTheme
        applyIcons()
    }

    override fun acquireLightStatusBarIcons() = icons.acquire()
    override fun acquireScreenOn() = screen.acquire()

    private fun applyIcons() {
        // applySystemBars = false 时没有可恢复的主题，交给宿主全权管理。
        val theme = dark ?: return
        val light = icons.active || theme
        if (visible && appliedIcons != light) {
            lightIcons(light)
            appliedIcons = light
        }
    }

    private fun applyScreenOn() {
        if (visible && screen.active) {
            // 查不到原状态时不改，也不接管宿主自己开的常亮。
            if (!changedScreenOn && isKeepScreenOn() == false) changedScreenOn = keepScreenOn(true)
        } else if (changedScreenOn && keepScreenOn(false)) {
            changedScreenOn = false
        }
    }

    private class Requests(private val changed: () -> Unit) {
        private var count = 0
        val active get() = count > 0

        fun acquire(): () -> Unit {
            if (++count == 1) changed()
            var released = false
            return {
                if (!released) {
                    released = true
                    if (--count == 0) changed()
                }
            }
        }
    }
}

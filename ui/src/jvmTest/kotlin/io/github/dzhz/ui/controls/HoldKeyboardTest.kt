@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import io.github.dzhz.ui.motion.SystemMotion
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals

class HoldKeyboardTest {
    @Test fun realHoldTimeAndSingleCommitSurviveReducedMotionAndKeyRepeat() {
        val clock = StandardTestDispatcher()
        val instant = object : MotionDurationScale { override val scaleFactor = 0f }
        val events = mutableListOf<String>()
        val scene = ImageComposeScene(220, 180, coroutineContext = clock + instant) {
            DzhzTheme(dark = false) {
                Column {
                    PillButton("按住删除", { events += "删" }, holdToConfirm = true)
                    HoldKey(HoldPhase.Idle, { events += "开始" }, { events += "结束" },
                        onTap = { events += "点" }, onArm = { if (it) events += "取消" })
                }
            }
        }
        fun frames(count: Int) = repeat(count) {
            clock.scheduler.advanceTimeBy(16)
            scene.render(clock.scheduler.currentTime * 1_000_000L).close()
            clock.scheduler.runCurrent()
        }
        fun key(key: Key, down: Boolean) {
            scene.sendKeyEvent(KeyEvent(key, if (down) KeyEventType.KeyDown else KeyEventType.KeyUp))
            frames(2)
        }
        fun tab() { key(Key.Tab, true); key(Key.Tab, false) }
        try {
            frames(8)
            tab()
            key(Key.Enter, true)
            frames(20)
            assertEquals(emptyList(), events)
            frames(40)
            key(Key.Enter, true)
            frames(60)
            key(Key.Enter, false)
            assertEquals(listOf("删"), events)
            key(Key.Spacebar, true)
            frames(10)
            tab()
            frames(60)
            key(Key.Spacebar, false)
            assertEquals(listOf("删"), events)
            key(Key.Spacebar, true); key(Key.Spacebar, false)
            key(Key.Enter, true); frames(55); key(Key.Enter, false)
            assertEquals(listOf("删", "点", "开始", "结束"), events)
        } finally {
            scene.close()
            clock.scheduler.runCurrent()
            SystemMotion.attach(null)
        }
    }
}

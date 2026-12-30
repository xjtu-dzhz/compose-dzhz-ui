package io.github.dzhz.ui.board

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class EditMotionScaleTest {
    @Test fun reducingMotionMidSwitchSettlesBothTheBoardAndItsControls() {
        val clock = StandardTestDispatcher()
        var scale = 1f
        val motion = EditMotion(false) { scale }
        // 模拟宿主只改变减动效设置，Compose 的动画时钟仍是原速。
        val scene = ImageComposeScene(1, 1, coroutineContext = clock) {
            LaunchedEffect(Unit) { motion.animateSwitch(true) }
        }
        fun frame() {
            clock.scheduler.advanceTimeBy(16)
            scene.render(clock.scheduler.currentTime * 1_000_000L).close()
            clock.scheduler.runCurrent()
        }
        try {
            repeat(4) { frame() }
            assertTrue(motion.boardProgress() > 0f && motion.boardProgress() < 1f)
            scale = 0f
            repeat(2) { frame() }
            assertEquals(1f, motion.boardProgress())
            assertEquals(1f, motion.chromeProgress())
        } finally {
            scene.close()
            clock.scheduler.runCurrent()
        }
    }
}

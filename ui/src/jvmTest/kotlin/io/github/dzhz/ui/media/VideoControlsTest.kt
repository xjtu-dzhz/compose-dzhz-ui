package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 点画面收放、没人碰自己收、跳转不出头尾；出错时重试点得到。 */
class VideoControlsTest {
    private val state = VideoControlsState()
    private var playing by mutableStateOf(true)
    private var at by mutableLongStateOf(5_000L)
    private var error by mutableStateOf<String?>(null)
    private var retried = 0

    private fun scene(live: Boolean = false, block: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        VideoControls(state, "录像", playing, { playing = it }, at, 20_000L, { at = it }, Modifier.fillMaxSize(), live = live, playable = error == null, onSpeed = {}) {
            VideoPane(Modifier.fillMaxSize(), error = error, onRetry = { retried++ }) { Box(Modifier.fillMaxSize()) }
        }
    }, block)

    private fun InputScene.tap(at: Offset) { touchDown(at); touchUp(at); advance(500) }

    @Test fun hidesByItselfOnlyWhilePlaying() = scene {
        advance(4600); assertFalse(state.shown)
        tap(Offset(200f, 200f)); assertTrue(state.shown)
        tap(find("暂停")!!); assertFalse(playing)
        advance(6000); assertTrue(state.shown)
        tap(Offset(200f, 200f)); assertFalse(state.shown)
    }

    @Test fun touchingAKeyStartsTheWaitAgain() = scene {
        advance(3000); tap(find("快进 10 秒")!!)
        advance(2500); assertTrue(state.shown)
        advance(2500); assertFalse(state.shown)
    }

    @Test fun skipsStayInside() = scene {
        tap(find("快退 10 秒")!!); assertEquals(0L, at)
        repeat(3) { tap(find("快进 10 秒")!!) }; assertEquals(20_000L, at)
    }

    /** 拖着只看时间，松手才跳一次；拖着时控制层不收。 */
    @Test fun draggingSeeksOnceOnRelease() {
        var seeks = 0
        InputScene.run(InputProfile.Touch, {
            VideoControls(state, "录像", true, {}, at, 20_000L, { at = it; seeks++ }, Modifier.fillMaxSize()) { }
        }) {
            val bar = find("播放进度")!!
            touchDown(bar); for (i in 1..8) touchMove(bar + Offset(10f * i, 0f))
            assertTrue(state.scrubbing); assertEquals(0, seeks); assertEquals(5_000L, at)
            advance(4500); assertTrue(state.shown)
            touchUp(bar + Offset(80f, 0f)); advance(200)
            assertEquals(1, seeks); assertTrue(at > 10_000L); assertFalse(state.scrubbing)
        }
    }

    @Test fun interruptedDragClearsPreviewWithoutSeeking() {
        var seeks = 0
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    // 父层只接走第一次抬手。
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                        if (change.previousPressed && !change.pressed) {
                            change.consume()
                            break
                        }
                    }
                }
            }) {
                VideoControls(state, "录像", true, {}, at, 20_000L, { at = it; seeks++ }, Modifier.fillMaxSize()) { }
            }
        }) {
            val bar = find("播放进度")!!
            touchDown(bar)
            touchMove(bar + Offset(60f, 0f))
            assertTrue(state.scrubbing)
            touchUp(bar + Offset(80f, 0f))
            advance(200)
            assertFalse(state.scrubbing)
            assertNotNull(find("00:05"))
            assertEquals(0, seeks)
            assertEquals(5_000L, at)
            advance(4600)
            assertFalse(state.shown)
            tap(Offset(200f, 200f))
            touchDown(bar)
            touchMove(bar + Offset(60f, 0f))
            touchUp(bar + Offset(60f, 0f))
            assertEquals(1, seeks)
            assertTrue(at > 10_000L)
            assertFalse(state.scrubbing)
        }
    }

    @Test fun liveHasNoTimeline() = scene(live = true) {
        assertNull(find("快进 10 秒")); assertNull(find("播放进度")); assertNotNull(find("暂停"))
    }

    @Test fun retryIsReachableUnderTheControls() {
        error = "网络断了"
        scene { assertNull(find("暂停")); tap(find("重试")!!); assertEquals(1, retried); assertTrue(state.shown) }
    }

    @Test fun clockCountsHours() {
        assertEquals("00:05", videoClock(5_900)); assertEquals("59:59", videoClock(3_599_000)); assertEquals("1:02:03", videoClock(3_723_000)); assertEquals("00:00", videoClock(-1))
    }
}

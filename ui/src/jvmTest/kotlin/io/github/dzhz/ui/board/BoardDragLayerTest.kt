package io.github.dzhz.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardDragLayerTest {
    @Test fun consumedMotionBelowSlopCancelsPickupButConsumedDownDoesNot() {
        var pickups = 0
        var takeMotion = true
        var timeout = 0L
        var slop = 0f
        val session = BoardDragSession()
        InputScene.run(InputProfile.Touch, {
            timeout = LocalViewConfiguration.current.longPressTimeoutMillis
            slop = LocalViewConfiguration.current.touchSlop
            Box(Modifier.fillMaxSize().boardDragLayer(
                session = session, geometry = { error("未进入编辑态") }, handlePx = 0f, removePx = 0f,
                editing = { false }, idleGrab = { pickups++; null },
                onDown = { _, _ -> }, onMove = {}, onUp = {}, onCancel = {},
            )) {
                // 模拟卡片消费按下、滚动容器接手位移。
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach {
                            if (!it.previousPressed || takeMotion) it.consume()
                        }
                    }
                })
            }
        }) {
            val down = Offset(200f, 400f)
            val moved = down - Offset(0f, slop / 2f)
            touchDown(down)
            touchMove(moved)
            advance(timeout + 100)
            touchUp(moved)
            assertEquals(0, pickups)

            // 从边缘挪出界，位移虽小且未被消费，也不能在外面长按拿起。
            takeMotion = false
            val edge = Offset(slop / 4f, 400f)
            val outside = Offset(-slop / 4f, 400f)
            touchDown(edge)
            touchMove(outside)
            advance(timeout + 100)
            touchUp(outside)
            assertEquals(0, pickups)

            touchDown(down)
            touchMove(moved)
            advance(timeout + 100)
            touchUp(moved)
            assertEquals(1, pickups)
        }
    }
}

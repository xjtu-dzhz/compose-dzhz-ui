package io.github.dzhz.ui.input

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReorderDragTest {
    @Test fun parentTakingFirstSmallMoveCancelsTheWholeDrag() {
        var starts = 0
        var takeNextMove = true
        InputScene.run(InputProfile.Pointer, {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        // 父容器在子项的 Main 之后接走第一步，子项须在 Final 发现。
                        val change = awaitPointerEvent().changes.first()
                        if (takeNextMove && change.pressed && change.positionChanged()) {
                            change.consume()
                            takeNextMove = false
                        }
                    }
                }
            }) {
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectReorderDragGestures(
                        pointer = true, onDragStart = { starts++ },
                        onDrag = { _, _ -> }, onDragEnd = {}, onDragCancel = {},
                    )
                })
            }
        }) {
            // InputScene 将路径分十步，第一步 2 px，尚未越过鼠标起拖阈值。
            drag(Offset(200f, 400f), Offset(200f, 380f), PointerType.Mouse)
            assertEquals(false, takeNextMove)
            assertEquals(0, starts)
        }
    }

    @Test fun consumedMouseMoveCannotStartReorder() {
        for (pass in listOf(PointerEventPass.Initial, PointerEventPass.Main)) {
            var starts = 0
            var takeNextMove = true
            InputScene.run(InputProfile.Pointer, {
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectReorderDragGestures(
                        pointer = true, onDragStart = { starts++ },
                        onDrag = { _, _ -> }, onDragEnd = {}, onDragCancel = {},
                    )
                }) {
                    Box(Modifier.fillMaxSize().pointerInput(pass) {
                        awaitPointerEventScope {
                            while (true) {
                                val change = awaitPointerEvent(pass).changes.first()
                                if (takeNextMove && change.pressed && change.positionChanged()) {
                                    change.consume()
                                    takeNextMove = false
                                }
                            }
                        }
                    })
                }
            }) {
                val from = Offset(200f, 400f)
                val to = Offset(200f, 300f)
                drag(from, to, PointerType.Mouse)
                assertEquals(0, starts)
                drag(from, to, PointerType.Mouse)
                assertEquals(1, starts)
            }
        }
    }

    /** 行里的内容可以点：鼠标按住停过长按时长再慢慢拖，仍然拖得动。 */
    @Test fun clickableRowStillDragsAfterAPause() {
        for (step in listOf(1f, 3f)) {
            var starts = 0
            var moved = 0f
            var ends = 0
            InputScene.run(InputProfile.Pointer, {
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectReorderDragGestures(
                        pointer = true, onDragStart = { starts++ },
                        onDrag = { _, by -> moved += by.y }, onDragEnd = { ends++ }, onDragCancel = {},
                    )
                }) { Box(Modifier.fillMaxSize().clickable {}) }
            }) {
                var at = Offset(200f, 400f)
                mouseDown(at)
                advance(700)
                repeat((60 / step).toInt()) { at += Offset(0f, step); mouseMove(at) }
                mouseUp(at)
                assertEquals(1, starts, "step=$step")
                assertEquals(60f, moved, 0.01f, "step=$step")
                assertEquals(1, ends, "step=$step")
            }
        }
    }

    /** 停过以后才动的子控件（行里的滑杆）自己接走移动：行不跟它抢。 */
    @Test fun childDraggingAfterAPauseKeepsTheGesture() {
        var moved = 0f
        var child = 0f
        InputScene.run(InputProfile.Pointer, {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                detectReorderDragGestures(
                    pointer = true, onDragStart = {}, onDrag = { _, by -> moved += by.x }, onDragEnd = {}, onDragCancel = {},
                )
            }) { Box(Modifier.fillMaxSize().pointerInput(Unit) { detectHorizontalDragGestures { change, by -> change.consume(); child += by } }) }
        }) {
            var at = Offset(100f, 400f)
            mouseDown(at)
            advance(700)
            repeat(20) { at += Offset(3f, 0f); mouseMove(at) }
            mouseUp(at)
            assertEquals(0f, moved)
            assertTrue(child > 50f)
        }
    }
}

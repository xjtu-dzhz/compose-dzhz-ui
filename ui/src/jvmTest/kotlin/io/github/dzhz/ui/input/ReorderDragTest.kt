package io.github.dzhz.ui.input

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
}

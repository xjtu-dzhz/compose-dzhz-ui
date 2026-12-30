package io.github.dzhz.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardDragHandoffTest {
    @Test fun parentCancellingReleaseDiscardsThePreviewAndNextDragStillWorks() {
        var timeout = 0L
        val results = mutableListOf<String>()
        val session = BoardDragSession()
        InputScene.run(InputProfile.Touch, {
            timeout = LocalViewConfiguration.current.longPressTimeoutMillis
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (results.size == 1) event.changes.filter { !it.pressed }.forEach { it.consume() }
                    }
                }
            }) {
                Box(Modifier.fillMaxSize().boardDragLayer(
                    session = session, geometry = { error("未进入编辑态") }, handlePx = 0f, removePx = 0f,
                    editing = { false }, idleGrab = { BoardHit.Tile("tile", "group") },
                    onDown = { _, _ -> results += "拿起" }, onMove = {},
                    onUp = { results += "落下" }, onCancel = { results += "撤销" },
                ))
            }
        }) {
            repeat(2) {
                touchDown(Offset(150f, 200f))
                advance(timeout + 100)
                touchMove(Offset(150f, 300f))
                touchUp(Offset(150f, 300f))
            }
            assertEquals(listOf("拿起", "撤销", "拿起", "落下"), results)
        }
    }

    @Test fun edgeSpeedDependsOnDistanceAndTimeInsteadOfRefreshRate() {
        fun step(y: Float, hz: Int) = boardEdgeScroll(y, 800f, 100f, 14f, 1_000_000_000L / hz)
        for (hz in listOf(60, 90, 120)) {
            assertEquals(-840f, step(0f, hz) * hz, 0.001f)
            assertEquals(420f, step(750f, hz) * hz, 0.001f)
            assertEquals(0f, step(700f, hz))
            assertEquals(0f, step(400f, hz))
        }
        assertEquals(28f, step(800f, 2))
    }
}

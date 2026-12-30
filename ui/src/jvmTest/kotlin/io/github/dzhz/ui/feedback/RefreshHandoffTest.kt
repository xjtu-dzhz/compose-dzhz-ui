package io.github.dzhz.ui.feedback

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.overlay.DockDetent
import io.github.dzhz.ui.overlay.DockSheet
import io.github.dzhz.ui.overlay.DockSheetState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RefreshHandoffTest {
    @Test fun refreshInsideDockOwnsThePullAndCanBeWithdrawn() {
        val dock = DockSheetState()
        val scroll = ScrollState(0)
        var refreshes = 0
        var dismissals = 0
        lateinit var pull: DropRefreshState
        InputScene.run(InputProfile.Touch, {
            DockSheet(dock, true, { dismissals++ }, null, { 52f }, floor = DockDetent.Half) {
                DropRefresh(false, { refreshes++ }, Modifier.fillMaxSize()) {
                    pull = checkNotNull(LocalPull.current)
                    Box(Modifier.fillMaxSize().overScrollVertical().verticalScroll(scroll)) {
                        Box(Modifier.height(1600.dp))
                    }
                }
            }
        }) {
            advance(1200)
            fun at(y: Int) = Offset(200f, y.toFloat())
            touchDown(at(300))
            for (y in 310..600 step 10) touchMove(at(y))
            assertTrue(pull.broken)
            assertEquals(0f, dock.pull.value)
            for (y in 590 downTo 330 step 10) touchMove(at(y))
            assertFalse(pull.broken)
            touchUp(at(330))
            advance(900)
            assertEquals(0, refreshes)
            assertEquals(0, dismissals)
            assertEquals(0f, pull.pull.value, 1f)
            assertEquals(0f, dock.pull.value)
        }
    }
}

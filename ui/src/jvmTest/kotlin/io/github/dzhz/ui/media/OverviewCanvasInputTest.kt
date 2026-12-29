package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OverviewCanvasInputTest {
    @Test fun doubleTapShowsOverviewAndResetRestoresCoordinates() {
        var tapped: Offset? = null
        val content = Size(800f, 800f)
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(content, Modifier.fillMaxSize(), onTap = { tapped = it }) {
                assertEquals(content, size)
            }
        }) {
            val center = Offset(200f, 400f)
            assertNull(find("恢复全貌"))
            repeat(2) { touchDown(center); touchUp(center); advance(60) }
            advance(500)
            click(assertNotNull(find("恢复全貌")))
            advance(500)
            assertNull(find("恢复全貌"))
            click(Offset(200f, 100f))
            assertNull(tapped)
            click(Offset(100f, 300f))
            assertEquals(Offset(200f, 200f), tapped)
        }
    }

    @Test fun pendingTapUsesTheViewBeforeWheelZoom() {
        var tapped: Offset? = null
        InputScene.run(InputProfile.Pointer, {
            OverviewCanvas(Size(400f, 800f), Modifier.fillMaxSize(), maxZoom = 2f, onTap = { tapped = it }) {}
        }) {
            val center = Offset(200f, 400f)
            wheel(center, -10f, ctrl = true)
            val point = Offset(100f, 300f)
            touchDown(point)
            touchUp(point)
            assertNull(tapped)
            wheel(center, 10f, ctrl = true)
            advance(500)
            assertNull(find("恢复全貌"))
            assertEquals(Offset(150f, 350f), tapped)
        }
    }

    @Test fun wheelAtMaxZoomRestartsOverviewIdleTime() = InputScene.run(InputProfile.Pointer, {
        OverviewCanvas(Size(400f, 800f), Modifier.fillMaxSize(), maxZoom = 1.1f) {}
    }) {
        val center = Offset(200f, 400f)
        wheel(center, -1f, ctrl = true)
        advance(1300)
        wheel(center, -1f, ctrl = true)
        advance(1300)
        assertNotNull(find("恢复全貌"))
        advance(1300)
        assertNull(find("恢复全貌"))
    }

    @Test fun wheelOverviewFadesAfterIdle() = InputScene.run(InputProfile.Pointer, {
        OverviewCanvas(Size(400f, 800f), Modifier.fillMaxSize()) {}
    }) {
        val center = Offset(200f, 400f)
        wheel(center, -1f, ctrl = false)
        assertNull(find("恢复全貌"))
        wheel(center, -1f, ctrl = true)
        advance(1300)
        assertNotNull(find("恢复全貌"))
        advance(1300)
        assertNull(find("恢复全貌"))
    }
}

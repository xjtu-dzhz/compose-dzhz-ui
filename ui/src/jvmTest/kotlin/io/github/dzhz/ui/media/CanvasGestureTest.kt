package io.github.dzhz.ui.media

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CanvasGestureTest {
    @Test fun pinchKeepsTheListStillAndAllowsOneFingerPan() {
        for (overview in listOf(true, false)) {
            val scroll = ScrollState(0)
            var tapped: Offset? = null
            InputScene.run(InputProfile.Touch, {
                Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    Box(Modifier.height(1600.dp))
                    val canvas = Modifier.fillMaxWidth().height(800.dp)
                    if (overview) OverviewCanvas(Size(400f, 800f), canvas, onTap = { tapped = it }) {}
                    else ZoomableBox(canvas) { Box(it) }
                }
            }) {
                val upper = Offset(200f, 300f)
                val lower = Offset(200f, 500f)
                fingers(PointerEventType.Press, upper to true)
                fingers(PointerEventType.Press, upper to true, lower to true)
                // 第一指移 24px，双指中心与半径只变 12px。此时列表不能抢走缩放。
                val mid = Offset(200f, 276f)
                fingers(PointerEventType.Move, mid to true, lower to true)
                val a = Offset(200f, 200f)
                val b = Offset(200f, 600f)
                fingers(PointerEventType.Move, a to true, b to true)
                fingers(PointerEventType.Release, a to true, b to false)
                val pan = Offset(200f, 150f)
                fingers(PointerEventType.Move, pan to true)
                fingers(PointerEventType.Release, pan to false)
                advance(600)
                assertEquals(0, scroll.value)
                if (overview) {
                    assertNotNull(find("恢复全貌"))
                    click(Offset(200f, 350f))
                    // 最后一次缩放的旧中心为 (200,388)，平移后应落在 (200,350)。
                    assertEquals(388f, assertNotNull(tapped).y, 1f)
                }
            }
        }
    }
}

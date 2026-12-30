package io.github.dzhz.ui.media

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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
                    else ZoomableBox(canvas) { transform ->
                        Box(transform, contentAlignment = Alignment.Center) {
                            Box(Modifier.offset(y = (-50).dp).size(8.dp).semantics { contentDescription = "上标记" })
                            Box(Modifier.offset(y = 50.dp).size(8.dp).semantics { contentDescription = "下标记" })
                        }
                    }
                }
            }) {
                // 读变换后两个标记在根布局中的坐标，避免仅凭外层列表没动来判断图片在跟手。
                fun markers() = listOf("上标记", "下标记").map { assertNotNull(find(it)) }
                val initial = if (overview) emptyList() else markers()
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
                val zoomed = if (overview) emptyList() else markers()
                if (!overview) {
                    assertTrue(zoomed[1].y - zoomed[0].y > initial[1].y - initial[0].y)
                }
                fun assertPan(dy: Float) {
                    markers().forEachIndexed { i, point ->
                        assertEquals(zoomed[i].x, point.x, 1f)
                        assertEquals(zoomed[i].y + dy, point.y, 1f)
                    }
                }
                fingers(PointerEventType.Release, a to true, b to false)
                if (!overview) assertPan(0f)
                val pan = Offset(200f, 150f)
                fingers(PointerEventType.Move, pan to true)
                if (!overview) assertPan(-50f)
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

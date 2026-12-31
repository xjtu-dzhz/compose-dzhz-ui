package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OverviewViewportInputTest {
    @Test fun overviewOutlineTracksTheVisibleHeight() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        InputScene.run(InputProfile.Pointer, {
            OverviewCanvas(
                contentSize = Size(1000f, 1000f),
                viewportPadding = padding.value,
                maxZoom = 2f,
                drawOverview = { drawRect(Color.Black) },
            ) {}
        }) {
            wheel(Offset(200f, 240f), -10f, ctrl = true)
            advance(350)
            // 缩略图为 120 × 120，距左上各 10。480 px 可见高度映射到缩略图的 72 px。
            val outline = luminance(70, 34)
            assertTrue(outline > luminance(70, 22))
            padding.value = PaddingValues(0.dp)
            advance(150)
            // 收起后可见高度覆盖全图，旧上边线落到框内，着色应与中心相同。
            assertTrue(luminance(70, 34) < outline)
            assertEquals(luminance(70, 70), luminance(70, 34), 0.001f)
        }
    }

    @Test fun wheelAndDragCenterTheMarkerAcrossPanelChanges() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        val marker = Offset(50f, 950f)
        var tapped: Offset? = null
        InputScene.run(InputProfile.Pointer, {
            OverviewCanvas(
                contentSize = Size(1000f, 1000f),
                viewportPadding = padding.value,
                allowEdgeCentering = true,
                modifier = Modifier.fillMaxSize(),
                maxZoom = 2f,
                onTap = { tapped = it },
            ) {
                drawRect(Color.Black)
                drawCircle(Color.White, radius = 20f, center = marker)
            }
        }) {
            fun checkMarker(at: Offset) {
                assertTrue(luminance(at.x.toInt(), at.y.toInt()) > 0.9f)
                tapped = null
                click(at)
                assertTrue((assertNotNull(tapped) - marker).getDistance() < 0.01f)
            }
            // 可见区 400 × 480，原图上方留白 40 px。滚轮放大后圆心不动，半径从 8 变为 16。
            val anchor = Offset(20f, 420f)
            assertTrue(luminance(32, 420) < 0.1f)
            wheel(anchor, -10f, ctrl = true)
            assertTrue(luminance(32, 420) > 0.9f)
            checkMarker(anchor)
            val center = Offset(200f, 240f)
            touchDown(anchor)
            touchMove(center)
            touchUp(center)
            advance(100)
            checkMarker(center)

            padding.value = PaddingValues(0.dp)
            advance(100)
            checkMarker(Offset(200f, 400f))
            padding.value = PaddingValues(start = 120.dp)
            advance(100)
            assertTrue(assertNotNull(findNode("恢复全貌")).boundsInRoot.left >= 120f)
            checkMarker(Offset(260f, 400f))
            padding.value = PaddingValues(bottom = 800.dp)
            advance(400)
            assertNull(find("恢复全貌"))
            tapped = null
            click(center)
            assertNull(tapped)
            padding.value = PaddingValues(bottom = 320.dp)
            advance(100)
            checkMarker(center)
        }
    }

    @Test fun pinchKeepsItsOffCenterAnchorAndCoveredTapsAreIgnored() {
        val taps = mutableListOf<Offset>()
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(
                contentSize = Size(1000f, 1000f),
                viewportPadding = PaddingValues(start = 40.dp, top = 80.dp, bottom = 320.dp),
                allowEdgeCentering = true,
                onTap = { taps += it },
            ) {}
        }) {
            // 可见区中心 (220, 280)，初始比例 0.36。两指围绕 (175, 325) 放大到两倍。
            val left = Offset(135f, 325f)
            val right = Offset(215f, 325f)
            fingers(PointerEventType.Press, left to true)
            fingers(PointerEventType.Press, left to true, right to true)
            val a = Offset(95f, 325f)
            val b = Offset(255f, 325f)
            fingers(PointerEventType.Move, a to true, b to true)
            fingers(PointerEventType.Release, a to false, b to false)
            advance(400)
            click(Offset(175f, 325f))
            click(Offset(247f, 325f))
            click(Offset(175f, 510f)) // 仍在原图内，但被面板遮挡。
            assertEquals(2, taps.size)
            assertTrue((taps[0] - Offset(375f, 625f)).getDistance() < 0.01f)
            assertTrue((taps[1] - Offset(475f, 625f)).getDistance() < 0.01f)
        }
    }
}

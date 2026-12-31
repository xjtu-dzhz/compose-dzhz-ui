package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OverviewViewportInputTest {
    @Test fun doubleTapResetUsesTheViewportMeasuredInTheReleaseFrame() = checkResetOnResize(thumbnail = false)

    @Test fun thumbnailResetUsesTheViewportMeasuredInTheReleaseFrame() = checkResetOnResize(thumbnail = true)

    private fun checkResetOnResize(thumbnail: Boolean) {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        var tapped: Offset? = null
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), padding.value, onTap = { tapped = it }) {}
        }) {
            val center = Offset(200f, 240f)
            repeat(2) { touchDown(center); touchUp(center); advance(64) }
            advance(400)
            val reset = assertNotNull(findNode("恢复全貌"))
            val target = if (thumbnail) reset.boundsInRoot.center else center
            if (!thumbnail) {
                touchDown(center)
                touchUp(center)
                advance(64)
            }
            touchDown(target)
            padding.value = PaddingValues(bottom = 160.dp)
            // 布局已从 400 × 480 改成 400 × 640，下一帧重组前就松手。
            frame()
            touchUp(target)
            advance(400)
            assertNull(find("恢复全貌"))
            click(Offset(200f, 320f))
            assertEquals(Offset(500f, 500f), tapped)
        }
    }

    @Test fun rtlInsetsFollowDirectionWhileOverviewStaysAtTheVisibleTopLeft() {
        val taps = mutableListOf<Offset>()
        InputScene.run(InputProfile.Pointer, {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                OverviewCanvas(
                    Size(1000f, 1000f),
                    PaddingValues(start = 120.dp, end = 40.dp),
                    onTap = { taps += it },
                ) {}
            }
        }) {
            // RTL 下可见区为 x = 40..280。放大后两侧的遮挡区都在原图内。
            val center = Offset(160f, 400f)
            wheel(center, -10f, ctrl = true)
            assertEquals(50f, assertNotNull(findNode("恢复全貌")).boundsInRoot.left)
            click(Offset(20f, 400f))
            click(Offset(300f, 400f))
            click(center)
            assertEquals(listOf(Offset(500f, 500f)), taps)
        }
    }

    @Test fun tinyViewportHidesTheResetTargetWithoutBlockingCanvasTaps() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        var tapped: Offset? = null
        InputScene.run(InputProfile.Pointer, {
            OverviewCanvas(Size(1000f, 100f), padding.value, maxZoom = 2f, onTap = { tapped = it }) {}
        }) {
            wheel(Offset(200f, 240f), -10f, ctrl = true)
            assertNotNull(find("恢复全貌"))
            padding.value = PaddingValues(bottom = 776.dp)
            advance(64)
            assertNull(find("恢复全貌"))
            // 只剩 24 px 高，原缩略图下方仍可按当前 2 倍视角命中画布。
            click(Offset(80f, 12f))
            assertEquals(250f, assertNotNull(tapped).x, 0.01f)
            padding.value = PaddingValues(bottom = 320.dp)
            advance(350)
            click(assertNotNull(find("恢复全貌")))
            assertNull(find("恢复全貌"))
        }
    }

    @Test fun tapUsesTheContentUnderTheFingerAtPressEvenIfTheOriginMoves() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        val taps = mutableListOf<Offset>()
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), padding.value, onTap = { taps += it }) {}
        }) {
            val point = Offset(200f, 240f)
            touchDown(point)
            padding.value = PaddingValues(start = 40.dp, top = 20.dp, bottom = 320.dp)
            advance(64)
            touchUp(point)
            advance(400)
            assertEquals(listOf(Offset(500f, 500f)), taps)
        }
    }

    @Test fun doubleTapKeepsTheSecondPressAnchorWhenTheOriginMovesBeforeRelease() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        var tapped: Offset? = null
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), padding.value, maxZoom = 2f, allowEdgeCentering = true, onTap = { tapped = it }) {}
        }) {
            val first = Offset(180f, 240f)
            touchDown(first)
            touchUp(first)
            advance(64)
            val second = Offset(200f, 240f)
            touchDown(second)
            padding.value = PaddingValues(start = 40.dp, top = 20.dp, bottom = 320.dp)
            advance(64)
            touchUp(second)
            advance(400)
            assertNull(tapped)
            // 第二次按下的是原图中心。移到新视口后，放大仍应以原图中心为锚点。
            click(Offset(220f, 250f))
            assertEquals(Offset(500f, 500f), tapped)
        }
    }

    @Test fun cancelledSecondPressStillDeliversTheFirstTap() {
        val taps = mutableListOf<Offset>()
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), PaddingValues(bottom = 320.dp), onTap = { taps += it }) {}
        }) {
            val first = Offset(200f, 240f)
            touchDown(first)
            touchUp(first)
            advance(64)
            touchDown(Offset(180f, 240f))
            val outside = Offset(-100f, 240f)
            touchMove(outside)
            touchUp(outside)
            advance(400)
            assertEquals(listOf(Offset(500f, 500f)), taps)
        }
    }

    @Test fun panelResizeDoesNotCancelADragOrRestartTouchSlop() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        var tapped: Offset? = null
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), padding.value, maxZoom = 2f, onTap = { tapped = it }) {}
        }) {
            val center = Offset(200f, 240f)
            repeat(2) { touchDown(center); touchUp(center); advance(60) }
            advance(400)
            touchDown(center)
            touchMove(Offset(240f, 240f))
            // 底部面板连续变化。每次移动都小于触摸阈值，但整段拖动已被接管。
            repeat(4) { frame ->
                padding.value = PaddingValues(bottom = (280 - frame * 40).dp)
                advance(32)
                touchMove(Offset(250f + frame * 10f, 240f))
            }
            touchUp(Offset(280f, 240f))
            advance(400)
            click(Offset(280f, 320f))
            assertEquals(Offset(500f, 500f), tapped)
        }
    }

    @Test fun pinchContinuesWhenSidebarChangesWidth() {
        val padding = mutableStateOf(PaddingValues(0.dp))
        var tapped: Offset? = null
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), padding.value, onTap = { tapped = it }) {}
        }) {
            fun pinch(type: PointerEventType, half: Float, down: Boolean = true) {
                fingers(type, Offset(200f - half, 400f) to down, Offset(200f + half, 400f) to down)
            }
            fingers(PointerEventType.Press, Offset(150f, 400f) to true)
            pinch(PointerEventType.Press, 50f)
            pinch(PointerEventType.Move, 80f)
            padding.value = PaddingValues(end = 40.dp)
            advance(64)
            pinch(PointerEventType.Move, 100f)
            pinch(PointerEventType.Release, 100f, false)
            advance(400)
            // 新宽度为 360，捏合的两段合计放大到 2 倍。
            click(Offset(200f, 472f))
            assertEquals(600f, assertNotNull(tapped).y, 0.01f)
        }
    }

    @Test fun doubleTapAcrossPanelResizeUsesTheNewViewport() {
        val padding = mutableStateOf(PaddingValues(bottom = 320.dp))
        var tapped: Offset? = null
        InputScene.run(InputProfile.Touch, {
            OverviewCanvas(Size(1000f, 1000f), padding.value, maxZoom = 2f, allowEdgeCentering = true, onTap = { tapped = it }) {}
        }) {
            val point = Offset(200f, 240f)
            touchDown(point)
            touchUp(point)
            padding.value = PaddingValues(bottom = 160.dp)
            advance(64)
            touchDown(point)
            touchUp(point)
            advance(400)
            assertNull(tapped)
            assertNotNull(find("恢复全貌"))
            click(Offset(240f, 280f))
            assertEquals(Offset(550f, 350f), tapped)
        }
    }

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

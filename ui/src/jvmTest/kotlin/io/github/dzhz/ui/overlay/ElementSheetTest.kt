@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 从元素长出来的面板：藏元素、还元素、拖动的分寸，和没有来处时。 */
class ElementSheetTest {
    private var show by mutableStateOf(false)
    private var there by mutableStateOf(true)
    private var closed = 0
    private val anchor = ElementAnchor()

    private fun scene(from: ElementAnchor? = anchor, allowDismiss: Boolean = true, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        OverlayHost {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                if (there) Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
            }
            ElementSheet(show, { show = false }, { closed++ }, from, title = "标题", allowDismiss = allowDismiss) {
                Text("内容"); Box(Modifier.fillMaxWidth().height(260.dp))
            }
        }
    }, { advance(200); test() })

    private fun InputScene.pull(by: Float, slowly: Boolean = true) {
        val at = assertNotNull(find("标题"))
        touchDown(at)
        val steps = if (slowly) 20 else 4
        for (i in 1..steps) touchMove(at + Offset(0f, by * i / steps))
        if (slowly) advance(200)
        touchUp(at + Offset(0f, by))
    }

    @Test fun growsOutAndGoesBack() = scene {
        show = true
        frame(); frame(); frame()
        assertEquals(0f, anchor.presence)
        advance(1200)
        assertNotNull(find("内容"))
        show = false
        advance(1800)
        assertNull(find("内容"))
        assertEquals(1f, anchor.presence)
        assertEquals(1, closed)
    }

    @Test fun reversingTwiceOnlyFinishesTheLastDismissal() = scene {
        show = true; advance(160)
        show = false; advance(64)
        show = true; advance(1500)
        assertNotNull(find("内容"))
        assertEquals(0, closed)
        assertEquals(0f, anchor.presence)
        show = false; advance(1500)
        assertNull(find("内容"))
        assertEquals(1, closed)
        assertEquals(1f, anchor.presence)
    }

    @Test fun aSmallPullSpringsBackAndABigOneCloses() = scene {
        show = true
        advance(1500)
        val rest = assertNotNull(find("内容"))
        pull(50f)
        advance(900)
        assertTrue(show)
        assertEquals(rest.y, assertNotNull(find("内容")).y, 1f)
        pull(230f)
        advance(1800)
        assertFalse(show)
        assertNull(find("内容"))
        assertEquals(1f, anchor.presence)
    }

    /** 不许关的：拖得动一点点，松手回去。 */
    @Test fun aLockedSheetOnlyGivesALittle() = scene(allowDismiss = false) {
        show = true
        advance(1500)
        val rest = assertNotNull(find("内容"))
        val at = assertNotNull(find("标题"))
        touchDown(at)
        for (i in 1..20) touchMove(at + Offset(0f, 15f * i))
        val held = assertNotNull(find("内容")).y - rest.y
        assertTrue(held in 5f..100f, "跟了 $held")
        touchUp(at + Offset(0f, 300f))
        advance(900)
        assertTrue(show)
        assertEquals(rest.y, assertNotNull(find("内容")).y, 1f)
    }

    /** 元素直接放在玻璃或图片上：收起时面板的底逐渐退去，不在最后几帧突然撤走。 */
    @Test fun theBackgroundFadesBackIntoATransparentElement() = InputScene.run(InputProfile.Touch, {
        OverlayHost {
            // 页面全黑、面板全白，元素什么都不画：一点有多亮，面板的底就还剩几成
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.offset(20.dp, 600.dp).morphSource(anchor, containerColor = Color.Transparent).size(360.dp, 48.dp))
            }
            ElementSheet(show, { show = false }, { closed++ }, anchor, backgroundColor = Color.White) {
                Box(Modifier.fillMaxWidth().height(260.dp))
            }
        }
    }) {
        advance(200)
        show = true
        advance(1200)
        assertEquals(0f, anchor.presence, "应走元素变形路径")
        // 元素中间的一点，整个收起过程都在面板里
        fun white() = (framePixels()[(400 * 624 + 200) * 4].toInt() and 0xFF) / 255f
        val seen = mutableListOf(white())
        assertEquals(1f, seen.first(), 0.01f)
        show = false
        repeat(60) { seen += white() }
        assertEquals(0f, seen.last(), 0.01f)
        assertEquals(1, closed)
        val drop = seen.zipWithNext { a, b -> a - b }.max()
        assertTrue(drop < 0.36f, "一帧退掉了 $drop：$seen")
    }

    /** 没有来处：滑上来，关掉也要告诉调用方。 */
    @Test fun withoutAnElementItIsAPlainSheet() = scene(from = null) {
        show = true
        advance(1200)
        assertNotNull(find("内容"))
        assertEquals(1f, anchor.presence)
        pull(230f)
        advance(1200)
        assertNull(find("内容"))
        assertEquals(1, closed)
    }

    @Test fun closesWhenTheElementIsGone() = scene {
        show = true
        advance(1500)
        there = false
        advance(100)
        show = false
        advance(1500)
        assertNull(find("内容"))
        assertEquals(1, closed)
    }

    /** 元素没了、正往下滑出时又打开：要滑回原位，不能停在半路。 */
    @Test fun reopeningWhileItSlidesOutComesAllTheWayBack() = scene {
        show = true
        advance(1500)
        val rest = assertNotNull(find("内容"))
        there = false
        advance(100)
        show = false
        advance(80)
        show = true
        advance(1500)
        assertEquals(rest.y, assertNotNull(find("内容")).y, 1f)
    }

    /** 拖下去关掉，还没收完又点开：回到原位，不留刚才拖下来的那一截。 */
    @Test fun reopeningAfterAPullLeavesNoOffset() = scene {
        show = true
        advance(1500)
        val rest = assertNotNull(find("内容"))
        pull(230f)
        advance(80)
        show = true
        advance(1500)
        assertEquals(rest.y, assertNotNull(find("内容")).y, 1f)
    }

    /** 拖下去了，但应用没答应关：弹回原位。两种面板一样。 */
    @Test fun aRefusedPullSpringsBack() = listOf(anchor, null).forEach { from ->
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
                ElementSheet(show, {}, {}, from, title = "标题") { Text("内容"); Box(Modifier.fillMaxWidth().height(260.dp)) }
            }
        }) {
            show = false; advance(200); show = true; advance(1500)
            val rest = assertNotNull(find("内容"))
            pull(230f)
            advance(1200)
            assertEquals(rest.y, assertNotNull(find("内容")).y, 1f)
        }
    }

    /** 同一张面板，元素在不在屏上留白都一样。 */
    @Test fun paddingIsTheSameEitherWay() {
        val x = listOf(anchor, null).map { from ->
            var x = 0f
            InputScene.run(InputProfile.Touch, {
                OverlayHost {
                    Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
                    ElementSheet(show, {}, {}, from, contentPadding = PaddingValues(0.dp)) {
                        Box(Modifier.fillMaxWidth().height(200.dp).onGloballyPositioned { x = it.size.width.toFloat() })
                    }
                }
            }) { show = false; advance(200); show = true; advance(1500) }
            x
        }
        assertTrue(x.all { it > 380f }, "两边留了白：$x")
    }

    private class Insets : PlatformInsets {
        override var bottom by mutableIntStateOf(0)
        override val left = 0
        override val right = 0
        override val top = 0
    }

    private val insets = object : PlatformWindowInsets {
        override val navigationBars = Insets()
        override val systemBars = navigationBars
        override val ime = Insets()
        override val displayCutout = Insets()
    }
    private lateinit var body: LayoutCoordinates
    private var requested = 0

    private fun overflowingSheet(
        padding: PaddingValues = PaddingValues(top = 14.dp, bottom = 20.dp),
        check: InputScene.() -> Unit,
    ) {
        show = false
        requested = 0
        closed = 0
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalPlatformWindowInsets provides insets) {
                OverlayHost {
                    Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp))
                    ElementSheet(
                        show, { requested++; show = false }, { closed++ }, anchor,
                        backgroundColor = Color.White, contentPadding = padding,
                    ) {
                        Box(Modifier.fillMaxWidth().height(1200.dp).onGloballyPositioned { body = it }.background(Color.Red))
                    }
                }
            }
        }) {
            advance(200)
            show = true
            advance(1200)
            assertEquals(0f, anchor.presence, "应走元素变形路径")
            check()
        }
    }

    // InputScene 是 400 × 800、密度 1 的 BGRA 画面。只有溢出的正文是纯红色。
    private fun ByteArray.isBody(x: Int, y: Int): Boolean {
        val i = (400 * y + x) * 4
        return this[i] == 0.toByte() && this[i + 1] == 0.toByte() && this[i + 2] == (-1).toByte()
    }

    private fun InputScene.checkViewport(bottomInset: Int) {
        val pixels = framePixels()
        val top = ElementSheetDefaults.HandleAreaHeight.value.toInt() + 14
        val bottom = 800 - RoundSheetGeometry.INSET_DP.toInt() - 20 - bottomInset
        for (y in 0 until 800) {
            assertEquals(y in top until bottom, pixels.isBody(200, y), "y=$y, viewport=[$top, $bottom)")
        }
    }

    private fun InputScene.scrollUp() {
        val at = Offset(200f, 420f)
        touchDown(at)
        for (i in 1..12) touchMove(at - Offset(0f, 10f * i))
        advance(200)
        touchUp(at - Offset(0f, 120f))
        advance(800)
        assertTrue(body.positionInRoot().y < 0f, "正文应已滚动")
    }

    @Test fun overflowingContentKeepsTopAndBottomPaddingOutsideScroll() = overflowingSheet {
        checkViewport(0)
        insets.navigationBars.bottom = 48
        advance(120)
        checkViewport(48)
        scrollUp()
        checkViewport(48)
        insets.ime.bottom = 260
        advance(120)
        checkViewport(260)
        insets.ime.bottom = 0
        advance(120)
        checkViewport(48)
    }

    @Test fun settledSheetClipsBothBottomCorners() = overflowingSheet(PaddingValues(0.dp)) {
        val pixels = framePixels()
        assertTrue(pixels.isBody(200, 789))
        assertFalse(pixels.isBody(10, 789))
        assertFalse(pixels.isBody(389, 789))
    }

    // 导航区为 80px 时分别从上留白、下留白、导航栏留白和正文起手，滑动在窗口内结束。
    private val dragStarts = listOf(29f, 702f, 724f, 80f)

    @Test fun draggingFromPaddingAndNavigationBarScrollsTheBodyFirst() {
        insets.navigationBars.bottom = 80
        for (y in dragStarts) overflowingSheet {
            val at = Offset(200f, y)
            scrollUp()
            val before = body.positionInRoot().y
            touchDown(at)
            for (i in 1..8) touchMove(at + Offset(0f, 8f * i))
            advance(200)
            touchUp(at + Offset(0f, 64f))
            advance(800)
            assertEquals(0, requested, "中段误关，y=$y")
            val after = body.positionInRoot().y
            assertTrue(after > before && after < 0f, "中段未滚动，y=$y, $before → $after")
        }
    }

    @Test fun draggingFromPaddingAndNavigationBarDismissesAtTheTop() {
        insets.navigationBars.bottom = 80
        for (y in dragStarts) overflowingSheet {
            val at = Offset(200f, y)
            val rest = body.positionInRoot().y
            touchDown(at)
            for (i in 1..8) touchMove(at + Offset(0f, 8f * i), frameMs = 4)
            assertTrue(body.positionInRoot().y > rest, "弹层未跟手，y=$y")
            touchUp(at + Offset(0f, 64f))
            advance(1200)
            assertEquals(1, requested, "关闭请求，y=$y")
            assertEquals(1, closed, "收起完成，y=$y")
        }
    }
}

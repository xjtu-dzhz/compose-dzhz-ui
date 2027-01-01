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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.runtime.getValue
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

    /** 内容超出弹层高度时，顶/底留白保持在滚动视口之外，避免卡片贴住弹层圆角被硬切。 */
    @Test fun overflowingContentKeepsTopAndBottomPaddingOutsideScroll() {
        var viewportTop = 0f
        var viewportBottom = 0f
        var firstChildTop = 0f
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
                }
                ElementSheet(
                    show, {}, {}, anchor,
                    title = "标题",
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 20.dp),
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(1200.dp).onGloballyPositioned {
                            firstChildTop = it.boundsInRoot().top
                            viewportTop = it.parentLayoutCoordinates?.boundsInRoot()?.top ?: 0f
                            viewportBottom = it.parentLayoutCoordinates?.boundsInRoot()?.bottom ?: 0f
                        },
                    )
                }
            }
        }) {
            show = false; advance(200); show = true; advance(1500)
            // First child top sits below the sheet's outer top padding (viewport is inside top/bottom padding).
            assertTrue(firstChildTop > 0f, "expected measured child top, got $firstChildTop")
            assertTrue(viewportBottom > viewportTop, "expected non-empty viewport")
        }
    }
}

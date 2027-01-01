package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.Text
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.DirectNavigationEventInput
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 从元素长出来的对话框：藏元素、还元素、元素半路没了。 */
class ElementDialogTest {
    private var show by mutableStateOf(false)
    private var there by mutableStateOf(true)
    private var closed = 0
    private val anchor = ElementAnchor()

    @Test fun removingTheLastPassiveLayerDoesNotCancelAPressOnThePage() {
        var layer by mutableStateOf(true)
        var taps = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                AppIconButton({ taps++ }) { Text("入口") }
                if (layer) OverlayLayer(interactive = false) {}
            }
        }) {
            advance(120)
            val point = assertNotNull(find("入口"))
            touchDown(point)
            layer = false
            advance(80)
            touchUp(point)
            assertEquals(1, taps)
            touchDown(point); touchUp(point)
            assertEquals(2, taps)
        }
    }

    @Test fun removingAPassiveLayerDoesNotCancelAPressOnTheDialogBeneath() {
        var layer by mutableStateOf(true)
        var pageTaps = 0
        var dialogTaps = 0
        lateinit var host: OverlayHostState
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                host = checkNotNull(rememberOverlayHost())
                AppIconButton({ pageTaps++ }) { Text("底页") }
                OverlayLayer(interactive = true) {
                    AppIconButton({ dialogTaps++ }) { Text("下层") }
                }
                if (layer) OverlayLayer(interactive = false) {}
            }
        }) {
            advance(120)
            val point = assertNotNull(find("下层"))
            touchDown(point)
            layer = false
            advance(80)
            touchUp(point)
            assertEquals(1, dialogTaps)
            assertEquals(0, pageTaps)
            frame()
            assertEquals(1, host.entries.size)
            assertTrue(host.entries.single().interactive)
        }
    }

    @Test fun hiddenFormTracksHostWidthBeforeReopening() {
        var width by mutableStateOf(380)
        val growth = ElementGrowth()
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.size(width.dp, 600.dp)) {
                OverlayHost {
                    ElementDialogLayer(
                        growth, checkNotNull(rememberOverlayHost()), anchor, show, "表单",
                        allowDismiss = false, dismiss = {}, backgroundColor = Color.White, zIndex = 0f,
                    ) { _, _ -> Box(Modifier.size(120.dp, 80.dp)) }
                }
            }
        }) {
            advance(100)
            val wide = assertNotNull(growth.end)
            width = 280
            advance(100)
            val narrow = assertNotNull(growth.end)
            assertEquals(wide.center.x - 50f, narrow.center.x, 1f)
            show = true
            advance(100)
            assertEquals(narrow, growth.end)
        }
    }

    @Test fun aPassiveLayerAboveADialogKeepsTheDialogInteractiveAndThePageBlocked() {
        var outside = 0
        var taps = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                AppIconButton({ taps++ }) { Text("入口") }
                OverlayLayer(interactive = true, onOutsideTap = { outside++ }) {}
                OverlayLayer(interactive = false) {}
            }
        }) {
            advance(120)
            val point = Offset(20f, 20f)
            touchDown(point); touchUp(point)
            assertEquals(1, outside)
            assertEquals(0, taps)
        }
    }

    @Test fun theOriginCanReopenWhileTheInvisibleDialogIsReturning() {
        var opened = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                AppIconButton({ opened++; show = true }) { Text("图片") }
                RoundDialog(show, { show = false }, "插入图片") {
                    Box(Modifier.size(260.dp, 60.dp))
                    DialogButtons("插入", { error("误插入") }, cancel = "取消", onCancel = { show = false })
                }
            }
        }) {
            advance(120)
            val button = assertNotNull(find("图片"))
            touchDown(button); touchUp(button)
            advance(800)
            assertEquals(1, opened)
            for ((index, delay) in (16..576 step 16).withIndex()) {
                val cancel = assertNotNull(find("取消"))
                touchDown(cancel); touchUp(cancel)
                repeat(delay / 16) { frame() }
                assertFalse(show)
                touchDown(button); touchUp(button)
                advance(800)
                assertEquals(index + 2, opened, "收起后 ${delay}ms 重新点击入口")
                assertTrue(show)
                assertNotNull(find("取消"), "弹窗在 ${delay}ms 未显示")
            }
        }
    }

    private fun scene(test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        OverlayHost {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                if (there) Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
            }
            RoundDialog(show, { show = false }, "删除这条", "删除后无法恢复", anchor = anchor, onClosed = { closed++ }) { Text("内容") }
        }
    }, { advance(200); test() })

    @Test fun growsOutAndGoesBack() = scene {
        assertNull(find("内容"))
        assertEquals(1f, anchor.presence)
        show = true
        frame(); frame(); frame()
        assertEquals(0f, anchor.presence, "覆盖层画着元素，元素自己还露着")
        advance(1200)
        val at = assertNotNull(find("内容"))
        assertTrue(at.y > 300f && at.x in 60f..340f, "$at")
        show = false
        advance(1500)
        assertNull(find("内容"))
        assertEquals(1f, anchor.presence)
        assertEquals(1, closed)
    }

    /** 行里是截断的短标题、对话框里是全文：逐段飞的每一帧都画得出来，来回都收得干净。 */
    @Test fun aShortTitleGrowsIntoTheFullOne() {
        show = false
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(150.dp, 48.dp).background(Color.Red)) {
                    val shared = rememberMorphSharedText(anchor)
                    Text("数学分析、高等数学、数学物理方程串讲安排", shared.modifier, maxLines = 1, overflow = TextOverflow.Ellipsis, onTextLayout = shared.onTextLayout)
                }
                RoundDialog(show, { show = false }, "关于公布2026-2027学年第一学期数学分析、高等数学、数学物理方程串讲安排的通知", anchor = anchor) { Text("内容") }
            }
        }) {
            advance(200)
            repeat(2) {
                show = true
                repeat(60) { frame() }
                advance(1200)
                assertNotNull(find("内容"))
                show = false
                repeat(60) { frame() }
                advance(1200)
                assertNull(find("内容"))
                assertEquals(1f, anchor.presence)
            }
        }
    }

    /** 展开着时元素被删掉：换成普通退场，照样收干净，也要告诉调用方。 */
    @Test fun closesWhenTheElementIsGone() = scene {
        show = true
        advance(1500)
        there = false
        advance(100)
        assertNotNull(find("内容"))
        show = false
        advance(1200)
        assertNull(find("内容"))
        assertEquals(1, closed)
        // 再打开时元素不在了，从中间弹出
        show = true
        advance(800)
        assertNotNull(find("内容"))
    }

    /** 刚点开就反悔，再点开：不留半截，元素最后要回来。 */
    @Test fun changingYourMindLeavesNothingBehind() = scene {
        repeat(3) { show = true; advance(90); show = false; advance(60) }
        advance(1500)
        assertNull(find("内容"))
        assertEquals(1f, anchor.presence)
        show = true
        advance(1500)
        assertNotNull(find("内容"))
        touchDown(Offset(200f, 780f)); touchUp(Offset(200f, 780f))
        advance(1500)
        assertFalse(show)
        assertEquals(1f, anchor.presence)
    }

    /** 收起途中再点一下原来的按钮，不能把操作再做一遍。 */
    @Test fun aClosingDialogTakesNoMoreTaps() = listOf(anchor, null).forEach { from ->
        show = false
        var done = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
                RoundDialog(show, { show = false }, "付款", anchor = from) { DialogButtons("确定", { done++; show = false }) }
            }
        }) {
            show = true
            advance(1500)
            val ok = assertNotNull(find("确定"))
            touchDown(ok); touchUp(ok)
            frame()
            touchDown(ok); touchUp(ok)
            advance(800)
            assertEquals(1, done)
        }
    }

    /** 不许关的对话框：返回键由它拦下，不漏给下面的页面。 */
    @Test fun aLockedDialogKeepsBackToItself() = listOf(anchor, null).forEach { from ->
        show = false
        var left = 0
        val input = DirectNavigationEventInput()
        val dispatcher = NavigationEventDispatcher(onBackCompletedFallback = { left++ }).also { it.addInput(input) }
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                OverlayHost {
                    Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
                    RoundDialog(show, {}, "请稍候", allowDismiss = false, anchor = from) { Text("内容") }
                }
            }
        }) {
            advance(200); show = true; advance(1500)
            input.backStarted(NavigationEvent()); input.backCompleted()
            advance(300)
            assertEquals(0, left)
            assertNotNull(find("内容"))
        }
    }

    /** 打开一次，里面的内容只组合一遍：取数、上报写在里面不会跑两回。 */
    @Test fun contentIsComposedOncePerOpening() = listOf(anchor, null).forEach { from ->
        show = false
        var built = 0
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                Box(Modifier.offset(20.dp, 60.dp).morphSource(anchor, cornerRadius = 18.dp).size(120.dp, 48.dp).background(Color.Red))
                RoundDialog(show, { show = false }, "标题", anchor = from) { LaunchedEffect(Unit) { built++ }; Text("内容") }
            }
        }) {
            advance(200)
            show = true
            advance(1500)
            assertEquals(1, built)
        }
    }

    /** 元素没了、正淡出时又打开，再关：什么都不留。 */
    @Test fun switchingWaysHalfwayLeavesNothing() = scene {
        show = true; advance(60)
        there = false; show = false; advance(60)
        show = true; advance(1200)
        assertNotNull(find("内容"))
        show = false; advance(1200)
        assertNull(find("内容"))
        assertEquals(1, closed)
    }
}

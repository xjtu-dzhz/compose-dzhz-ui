package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dzhz.ui.glass.GlassIconMenu
import io.github.dzhz.ui.glass.live.DesktopGraphics
import io.github.dzhz.ui.glass.live.LocalGlassToolbarBackdrop
import io.github.dzhz.ui.glass.live.glassBackdrop
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 返回手势拖着菜单：跟手朝来处缩一点，取消弹回原样，确认收掉。 */
class MenuBackTest {
    private var open by mutableStateOf(false)
    private val input = DirectNavigationEventInput()

    @AfterTest fun off() { DesktopGraphics.accelerated = false }

    @Test fun buttonMenuFollowsTheFinger() = scene({
        GlassIconMenu(open, { open = it }, icon = { Text("⋯") }) { option("新建") {}; option("收藏") {}; option("多选") {} }
    }) { followsTheFinger() }

    @Test fun rowMenuFollowsTheFinger() = scene({
        Box { Text("排序"); AppDropdownMenu(open, { open = false }) { for (name in listOf("新建", "收藏", "多选")) option(name) {} } }
    }) { followsTheFinger() }

    private fun InputScene.followsTheFinger() {
        open = true; advance(1200)
        val rest = span()
        drag()
        assertTrue(span() < rest * 0.97f && span() > rest * 0.8f, "原来 $rest，拖着时 ${span()}")
        input.backCancelled(); advance(900)
        assertEquals(rest, span(), 0.5f)
        assertTrue(open)
        drag()
        val held = span()
        input.backCompleted(); frame()
        assertFalse(open)
        // 从拖着的样子接着收，不先跳回原大
        find("多选")?.let { assertTrue(span() <= held + 1f, "松手反而变大：$held → ${span()}") }
        advance(1500)
        assertNull(find("多选"))
        open = true; advance(1200)
        assertEquals(rest, span(), 0.5f)
    }

    /** 头尾两项隔多远：菜单缩了它跟着变小。 */
    private fun InputScene.span() = assertNotNull(find("多选")).y - assertNotNull(find("新建")).y

    private fun InputScene.drag() {
        fun event(p: Float) = NavigationEvent(progress = p, swipeEdge = NavigationEvent.EDGE_LEFT)
        input.backStarted(event(0f)); frame()
        for (i in 1..8) { input.backProgressed(event(i / 10f)); frame() }
    }

    private fun scene(menu: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) {
        DesktopGraphics.accelerated = true
        val dispatcher = NavigationEventDispatcher().also { it.addInput(input) }
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                OverlayHost {
                    val backdrop = rememberGlassBackdrop()
                    Box(Modifier.fillMaxSize().glassBackdrop(backdrop).background(Color(0xFFBFD8FF)))
                    CompositionLocalProvider(LocalGlassToolbarBackdrop provides backdrop) {
                        Box(Modifier.fillMaxSize().padding(12.dp), Alignment.TopEnd) { menu() }
                    }
                }
            }
        }, { advance(300); test() })
    }
}

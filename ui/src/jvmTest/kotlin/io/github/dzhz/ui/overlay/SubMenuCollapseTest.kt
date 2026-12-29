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
import io.github.dzhz.ui.glass.GlassIconMenu
import io.github.dzhz.ui.glass.live.DesktopGraphics
import io.github.dzhz.ui.glass.live.LocalGlassToolbarBackdrop
import io.github.dzhz.ui.glass.live.glassBackdrop
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 开着子菜单时整组收回按钮：子菜单带头，不能当场消失、一级面板也不能跳回原大。 */
class SubMenuCollapseTest {
    private var open by mutableStateOf(false)

    @AfterTest fun off() { DesktopGraphics.accelerated = false }

    @Test fun groupShrinksTogether() = scene {
        openSubMenu()
        shot("sub-open")
        val before = framePixels()
        open = false
        // 关掉以后的头一帧和关之前几乎一样：没有东西当场消失或跳大小
        val first = changed(before, framePixels())
        assertTrue(first < 0.06f, "头一帧就变了 $first")
        assertNotNull(find("按名称"))
        repeat(5) { frame() }
        shot("sub-closing")
        advance(900)
        assertNull(find("按名称"))
        assertNull(find("多选"))
        // 再打开是干净的一级菜单
        open = true; advance(900)
        assertNotNull(find("多选"))
        assertNull(find("按名称"))
    }

    /** 收到一半又点开：原路退回去，子菜单还开着。 */
    @Test fun reopeningHalfwayGoesBack() = scene {
        openSubMenu()
        val settled = framePixels()
        open = false; advance(90)
        open = true; advance(1200)
        assertNotNull(find("按名称"))
        assertTrue(changed(settled, framePixels()) < 0.02f)
        open = false; advance(1200)
        assertNull(find("按名称"))
    }

    private fun InputScene.openSubMenu() {
        val trigger = assertNotNull(find("⋯"))
        touchDown(trigger); touchUp(trigger); advance(900)
        assertTrue(open)
        val row = assertNotNull(find("排序方式"))
        touchDown(row); touchUp(row); advance(900)
        assertNotNull(find("按名称"))
    }

    /** 两帧里变得看得出来的像素占几成。 */
    private fun changed(a: ByteArray, b: ByteArray): Float {
        var n = 0
        for (i in a.indices step 4) if (abs((a[i].toInt() and 255) - (b[i].toInt() and 255)) > 24) n++
        return n / (a.size / 4f)
    }

    private fun scene(test: InputScene.() -> Unit) {
        DesktopGraphics.accelerated = true
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                val backdrop = rememberGlassBackdrop()
                Box(Modifier.fillMaxSize().glassBackdrop(backdrop).background(Color(0xFFBFD8FF)))
                CompositionLocalProvider(LocalGlassToolbarBackdrop provides backdrop) {
                    Box(Modifier.fillMaxSize().padding(12.dp), Alignment.TopEnd) {
                        GlassIconMenu(open, { open = it }, icon = { Text("⋯") }) {
                            option("新建") {}
                            submenu("排序方式") { for (name in listOf("按时间", "按名称", "按大小")) option(name) {} }
                            option("多选") {}
                        }
                    }
                }
            }
        }, { advance(300); test() })
    }
}

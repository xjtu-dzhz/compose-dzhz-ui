package io.github.dzhz.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 弹层怎么走：被页面直接拿走的也有收场；收起途中不再收触摸。 */
class LeavingOverlayTest {
    private var picked by mutableStateOf<String?>(null)
    private lateinit var host: OverlayHostState

    @Test fun visibleLayersRespectWindowAndPrivacyBoundaries() {
        val window = Any()
        val outer = OverlayHostState(window)
        val nested = OverlayHostState(window, outer)
        val other = OverlayHostState(Any(), outer)
        val privacy = object : OverlayPrivacy {
            override var canDrawOverlay = false
            override val capturePermit: Any? = null
        }
        outer.notices.add(NoticeEntry())
        outer.sheets.add(1, separateWindow = true)
        outer.entries.add(OverlayEntry(privacy))
        assertFalse(nested.hasVisibleOverlayLayer)
        privacy.canDrawOverlay = true
        assertTrue(nested.hasVisibleOverlayLayer)
        assertFalse(outer.blocking)
        assertFalse(other.hasVisibleOverlayLayer)
    }

    @Test fun `写在 if 里的对话框被直接拿走也会淡掉`() = InputScene.run(InputProfile.Touch, {
        OverlayHost {
            host = checkNotNull(rememberOverlayHost())
            Box(Modifier.fillMaxSize().background(Color.White))
            picked?.let { name -> RoundDialog(show = true, { picked = null }, name) { Text(name) } }
        }
    }) {
        advance(300)
        val empty = framePixels()
        picked = "删除"
        advance(900)
        val open = framePixels()
        picked = null
        val first = framePixels()
        assertTrue(change(open, first) < change(open, empty) * 0.5f, "拿走的那一帧就没了")
        advance(48)
        assertFalse(host.blocking)
        assertTrue(host.hasVisibleOverlayLayer)
        advance(500)
        assertFalse(host.hasVisibleOverlayLayer)
        assertEquals(0f, change(empty, framePixels()), 0.001f)
    }

    @Test fun `面板收起途中连点不会选到别的`() {
        var show by mutableStateOf(false)
        val got = mutableListOf<Int>()
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                host = checkNotNull(rememberOverlayHost())
                Box(Modifier.fillMaxSize())
                RoundSheet(show, { show = false }, "提醒") {
                    Column { for (i in 0..5) Box(Modifier.fillMaxWidth().height(48.dp).clickable { got += i; show = false }) { Text("第 $i 项") } }
                }
            }
        }) {
            show = true
            advance(900)
            val at = assertNotNull(find("第 3 项"))
            touchDown(at); touchUp(at)
            repeat(4) { frame() }
            assertFalse(host.blocking)
            assertTrue(host.hasVisibleOverlayLayer)
            touchDown(at); touchUp(at)
            advance(900)
            assertFalse(host.hasVisibleOverlayLayer)
            assertEquals(listOf(3), got)
        }
    }

    /** 面板往下滑出去，不是在原处变淡：上沿一帧比一帧低，面板本身一直是实的。 */
    @Test fun `写在 if 里的面板被直接拿走会往下滑`() {
        var open by mutableStateOf(false)
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                host = checkNotNull(rememberOverlayHost())
                Box(Modifier.fillMaxSize().background(Color.Blue))
                if (open) RoundSheet(show = true, { open = false }, backgroundColor = Color.Red) { Box(Modifier.fillMaxWidth().height(300.dp)) }
            }
        }) {
            // 画面是 400 × 800 的 BGRA；正中间那一列从上往下第一个纯红的点就是面板上沿附近
            fun top(): Int = framePixels().let { p -> (0 until 800).firstOrNull { y -> p[(y * 400 + 100) * 4 + 2] == (-1).toByte() && p[(y * 400 + 100) * 4] == 0.toByte() } ?: 800 }
            advance(300)
            open = true
            advance(900)
            val start = top()
            assertTrue(start in 300..600, "$start")
            open = false
            val tops = List(8) { top() }
            assertEquals(tops.sorted(), tops)
            assertTrue(tops.last() > start + 20, "$start → $tops")
            advance(500)
            assertFalse(host.hasVisibleOverlayLayer)
            assertEquals(800, top())
        }
    }

    private fun change(a: ByteArray, b: ByteArray): Float = a.indices.count { abs((a[it].toInt() and 255) - (b[it].toInt() and 255)) > 12 } / a.size.toFloat()
}

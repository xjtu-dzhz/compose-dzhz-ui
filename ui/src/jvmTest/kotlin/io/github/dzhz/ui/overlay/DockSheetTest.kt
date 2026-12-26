package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.glass.GlassBottomTabs
import io.github.dzhz.ui.glass.GlassTab
import io.github.dzhz.ui.glass.LocalGlassBarBackdrop
import io.github.dzhz.ui.glass.rememberGlassBarBackdrop
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.glass.live.DesktopGraphics
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 底栏长成面板、再收回去：全程是同一块，稳稳到位，还回去那一帧看不出换过。 */
class DockSheetTest {
    private val state = DockSheetState()
    private val dock = ElementAnchor()
    private var open by mutableStateOf(false)

    @AfterTest fun off() { DesktopGraphics.accelerated = false }

    @Test fun `长大时四条边都不过冲`() = scene {
        open = true
        val path = follow()
        val end = path.last()
        for ((name, side) in listOf<Pair<String, (Rect) -> Float>>("上沿" to { it.top }, "下沿" to { it.bottom }, "左边" to { it.left }, "右边" to { it.right })) {
            path.zipWithNext { a, b -> assertTrue(abs(side(b) - side(end)) <= abs(side(a) - side(end)) + 0.5f, "$name 往回弹：${side(a)} → ${side(b)}，终点 ${side(end)}") }
        }
        // 外框立住以后，没有哪条边还在单独走
        val still = path.indexOfFirst { abs(it.left - end.left) < 0.5f }
        assertTrue(abs(path[still].top - end.top) < 1.5f, "左右到位时上沿还差 ${path[still].top - end.top}")
    }

    @Test fun `收回去和底栏重合`() = scene {
        val before = framePixels()
        open = true; follow()
        open = false
        val path = follow()
        val bar = assertNotNull(dock.surfaceBoundsInWindow)
        val last = path.last()
        for ((a, b) in listOf(last.left to bar.left, last.top to bar.top, last.right to bar.right, last.bottom to bar.bottom)) assertEquals(b, a, 0.6f, "$last 对 $bar")
        val after = framePixels()
        assertTrue(difference(before, after) < 0.002f, "收回以后画面和原来差 ${difference(before, after)}")
    }

    /** 收回的最后一段，胶囊里不能比真底栏深：玻璃自己的投影、面板的影子都不许透出来。 */
    @Test fun `快到位时和真底栏一样亮`() { for (dark in listOf(false, true)) scene(dark) {
        val rest = framePixels()
        open = true; follow(); open = false
        var checked = 0
        while (true) {
            val now = framePixels()
            if (state.open.value < 0.002f) { assertTrue(darkest(rest, now) < 8, "深色=$dark，走到 ${state.open.value} 时暗了 ${darkest(rest, now)} 级"); checked++ }
            if (!state.holdsDock) break
        }
        assertTrue(checked > 2)
    } }

    private fun InputScene.follow(): List<Rect> = buildList {
        frame()
        while (state.open.isRunning) { add(state.now); frame() }
        add(state.now)
    }

    /** 有多少像素变得看得出来。 */
    private fun difference(a: ByteArray, b: ByteArray): Float {
        var changed = 0
        for (i in a.indices step 4) if ((0..2).any { abs((a[i + it].toInt() and 255) - (b[i + it].toInt() and 255)) > 10 }) changed++
        return changed / (a.size / 4f)
    }

    /** 底栏那一块平均暗了几级。 */
    private fun darkest(rest: ByteArray, now: ByteArray): Int {
        val bar = assertNotNull(dock.surfaceBoundsInWindow)
        var sum = 0L
        var count = 0
        for (y in bar.top.toInt() until bar.bottom.toInt()) for (x in bar.left.toInt() until bar.right.toInt()) { val i = (y * 400 + x) * 4; sum += (rest[i].toInt() and 255) - (now[i].toInt() and 255); count++ }
        return (sum / count).toInt()
    }

    private fun scene(dark: Boolean = false, test: InputScene.() -> Unit) {
        DesktopGraphics.accelerated = true
        InputScene.run(InputProfile.Touch, { DzhzTheme(dark = dark) {
            OverlayHost {
                val backdrop = rememberGlassBarBackdrop()
                val ink = DzhzTheme.colors.ink
                Box(Modifier.fillMaxSize().let { backdrop?.recordInto(it) ?: it }.background(DzhzTheme.colors.page).drawBehind { for (i in 0..12) drawRect(ink, Offset(40f, i * 80f + 20f), Size(120f + i * 14f, 12f)) })
                CompositionLocalProvider(LocalGlassBarBackdrop provides backdrop) {
                    Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
                        GlassBottomTabs(List(3) { i -> GlassTab(i) { Text("$i") } }, 0, {}, maxWidth = 232.dp, anchor = dock)
                    }
                }
                DockSheet(state, open, { open = false }, dock, { 60f }) { Box(Modifier.size(10.dp)) }
            }
        } }, { advance(400); test() })
    }
}

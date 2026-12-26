package io.github.dzhz.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SinkingDockTest {
    /** 进页退出、返回手势拖出来一点又反悔、来回快切，最后都停在该在的地方；退走以后不留在界面里挡点击。 */
    @Test fun dockComesAndGoes() {
        var away by mutableStateOf(false)
        var peek by mutableStateOf(0f)
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize()) {
                SinkingDock(away, Modifier.align(androidx.compose.ui.Alignment.BottomCenter), peek = { peek }) {
                    Box(Modifier.fillMaxWidth().height(80.dp)) { androidx.compose.foundation.text.BasicText("主页", Modifier.dockItem(0, 4)) }
                }
            }
        }) {
            val home = assertNotNull(find("主页"))
            away = true; advance(1500)
            assertNull(find("主页"))
            for (p in 1..5) { peek = p / 10f; advance(32) }
            advance(300)
            assertNotNull(find("主页"))
            peek = 0f; advance(1500)
            assertNull(find("主页"))
            repeat(3) { away = false; advance(90); away = true; advance(60) }
            away = false; advance(2500)
            val back = assertNotNull(find("主页"))
            assertEquals(home.x, back.x, 1f)
            assertEquals(home.y, back.y, 1f)
        }
    }

    /** 底栏进出、沉没、半路折返时，停稳后的位置和站在栏上的东西一动不动，底栏不在了也问得到。 */
    @Test fun whatStandsOnTheDockStaysPut() {
        var away by mutableStateOf(false)
        val dock = DockState()
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize()) {
                SinkingDock(
                    away, Modifier.align(androidx.compose.ui.Alignment.BottomCenter), dock,
                    perch = { androidx.compose.foundation.text.BasicText("栏上", Modifier.align(androidx.compose.ui.Alignment.BottomEnd)) },
                ) {
                    Box(Modifier.fillMaxWidth().height(100.dp), androidx.compose.ui.Alignment.BottomCenter) {
                        Box(Modifier.fillMaxWidth(0.6f).height(60.dp).dockBody()) { androidx.compose.foundation.text.BasicText("主页") }
                    }
                }
            }
        }) {
            advance(50)
            val rest = assertNotNull(dock.restBounds)
            assertEquals(androidx.compose.ui.geometry.Rect(80f, 740f, 320f, 800f), rest)
            val stands = assertNotNull(find("栏上"))
            assertTrue(stands.y < rest.top && stands.x < rest.right && stands.x > rest.center.x)
            fun watch(ms: Int) = repeat(ms / 16) { frame(); assertEquals(rest, dock.restBounds); assertEquals(stands, find("栏上")) }
            away = true; watch(1500)
            assertNull(find("主页"))
            assertEquals(1f, dock.sunk)
            away = false; watch(150)
            away = true; watch(80)
            away = false; watch(2500)
            assertNotNull(find("主页"))
            assertEquals(0f, dock.sunk)
        }
    }

    /** 一开始就藏着的底栏，头一次出来时里面的图标也要出来。 */
    @Test fun dockItemsShowTheFirstTime() {
        var away by mutableStateOf(true)
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                SinkingDock(away, Modifier.align(androidx.compose.ui.Alignment.BottomCenter)) {
                    Box(Modifier.fillMaxWidth().height(80.dp).dockItem(0, 1).background(Color.Black))
                }
            }
        }) {
            assertTrue(luminance(200, 760) > 0.9f)
            away = false; advance(2500)
            assertTrue(luminance(200, 760) < 0.1f)
        }
    }
}

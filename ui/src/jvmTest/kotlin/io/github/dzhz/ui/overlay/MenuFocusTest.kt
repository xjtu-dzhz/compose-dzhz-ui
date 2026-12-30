package io.github.dzhz.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.glass.menu.GlassMenuItem
import io.github.dzhz.ui.glass.menu.Menu
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuFocusTest {
    @Test fun dropdownReturnsToTheTrigger() = keyboardRoundTrip(glass = false)
    @Test fun glassMenuReturnsToTheTrigger() = keyboardRoundTrip(glass = true)

    private fun keyboardRoundTrip(glass: Boolean) {
        val first = FocusRequester()
        var open by mutableStateOf(false)
        InputScene.run(InputProfile.Pointer, {
            OverlayHost {
                Box(Modifier.fillMaxSize(), Alignment.BottomEnd) {
                    Box {
                        Text("锚点")
                        val modifier = Modifier.focusRequester(first)
                        if (glass) {
                            Menu(
                                modifier, open, { open = false },
                                listOf(GlassMenuItem(0, "排序", children = listOf(GlassMenuItem(1, "按名称")))), {},
                            )
                        } else AppDropdownMenu(open, { open = false }, modifier) {
                            submenu("排序") { option("按名称") {} }
                        }
                    }
                }
            }
        }) {
            open = true; advance(1200)
            val trigger = assertNotNull(find("排序"))
            assertTrue(first.requestFocus())
            repeat(2) {
                press(Key.Enter); advance(400)
                val child = assertNotNull(find("按名称"))
                assertTrue(child.x in 0f..400f && child.y in 0f..800f)
                press(Key.Enter); advance(400)
                assertNull(find("按名称"))
                assertEquals(trigger, find("排序"))
                assertTrue(open)
            }
        }
    }
}

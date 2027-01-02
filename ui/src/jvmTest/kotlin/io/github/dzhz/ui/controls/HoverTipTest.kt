package io.github.dzhz.ui.controls

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.FadingBarSurface
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HoverTipTest {
    @Test fun pressingBeforeTheDelayCancelsTheTipUntilReentry() = InputScene.run(InputProfile.Pointer, {
        HoverTip("说明") { Box(Modifier.size(80.dp)) }
    }) {
        val button = Offset(40f, 40f)
        hover(button)
        assertNull(find("说明"))
        click(button); advance(700)
        assertNull(find("说明"))
        hover(Offset(250f, 200f)); hover(button); advance(400)
        assertNotNull(find("说明"))
        touchDown(button); touchUp(button); advance(700)
        assertNull(find("说明"))
    }

    @Test fun holdingAFingerShowsTheTipUntilItLifts() = InputScene.run(InputProfile.Touch, {
        HoverTip("说明") { Box(Modifier.size(80.dp)) }
    }) {
        val button = Offset(40f, 40f)
        touchDown(button); advance(200)
        assertNull(find("说明"))
        advance(500)
        assertNotNull(find("说明"))
        touchUp(button); advance(300)
        assertNull(find("说明"))
    }

    @Test fun slidingAwayIsNotAHold() = InputScene.run(InputProfile.Touch, {
        HoverTip("说明") { Box(Modifier.size(200.dp)) }
    }) {
        touchDown(Offset(40f, 40f)); touchMove(Offset(40f, 120f)); advance(800)
        assertNull(find("说明"))
        touchUp(Offset(40f, 120f))
    }

    @Test fun scrollingAfterTheTipStillFlings() {
        val scroll = ScrollState(0)
        InputScene.run(InputProfile.Touch, {
            Column(Modifier.size(300.dp).verticalScroll(scroll)) {
                Spacer(Modifier.height(200.dp))
                HoverTip("说明") { Box(Modifier.size(80.dp)) }
                Spacer(Modifier.height(4000.dp))
            }
        }) {
            touchDown(Offset(40f, 240f)); advance(700)
            assertNotNull(find("说明"))
            for (y in 220 downTo 40 step 20) touchMove(Offset(40f, y.toFloat()))
            touchUp(Offset(40f, 40f))
            val lifted = scroll.value
            advance(400)
            assertNull(find("说明"))
            assertTrue(lifted > 0 && scroll.value > lifted + 20, "松手时 $lifted，之后 ${scroll.value}")
        }
    }

    /** 说明取自图标的读屏说明；看过说明的那一下不触发按钮，普通点击照旧。 */
    @Test fun iconButtonsNameThemselvesWithoutFiring() {
        for (kind in listOf("页面里的", "没有玻璃的顶栏", "玻璃顶栏")) {
            var clicks = 0
            var label by mutableStateOf<String?>("删除")
            InputScene.run(InputProfile.Touch, {
                val icon = @Composable { Icon(SoftIcons.Trash.outline, label) }
                Box(Modifier.padding(100.dp)) {
                    when (kind) {
                        "页面里的" -> AppIconButton({ clicks++ }) { icon() }
                        "没有玻璃的顶栏" -> GlassToolbarActionButton({ clicks++ }) { icon() }
                        else -> FadingBarSurface(null, backgroundAlpha = { 0f }) { GlassToolbarActionButton({ clicks++ }) { icon() } }
                    }
                }
            }) {
                val button = assertNotNull(find("删除"), kind)
                touchDown(button); advance(700)
                assertEquals(2, count("删除"), "$kind：图标自己一处，写出来的说明一处")
                touchUp(button); advance(300)
                assertEquals(0, clicks, kind)
                assertEquals(1, count("删除"))

                touchDown(button); touchUp(button); advance(300)
                assertEquals(1, clicks, kind)

                label = null
                advance(50)
                touchDown(button); advance(700); touchUp(button); advance(300)
                assertEquals(2, clicks, "没有说明可写的，长按仍算点击")
            }
        }
    }

    @Test fun nestedTipsShowOnlyOnce() = InputScene.run(InputProfile.Pointer, {
        HoverTip("说明") { AppIconButton({}) { Icon(SoftIcons.Trash.outline, "删除") } }
    }) {
        hover(Offset(20f, 20f)); advance(500)
        assertNotNull(find("说明"))
        assertEquals(1, count("删除"))
    }
}

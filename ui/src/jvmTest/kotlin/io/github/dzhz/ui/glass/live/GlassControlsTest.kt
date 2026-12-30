package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppWheelPicker
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Switch
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.lists.AppSelectionBarHost
import io.github.dzhz.ui.lists.SelectionAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 移植来的开关、滚轮、多选操作条：手势、键鼠、打断、宿主不接受。 */
class GlassControlsTest {
    private var rtl = false

    private fun scene(content: @androidx.compose.runtime.Composable () -> Unit, test: InputScene.() -> Unit) =
        InputScene.run(InputProfile.Pointer, {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }, test)

    // ---- 开关：左上角 100,100，44×24 ----

    private var on by mutableStateOf(false)
    private var enabled by mutableStateOf(true)
    private var loading by mutableStateOf(false)
    private var accept = true
    private val changes = mutableListOf<Boolean>()
    private val switchAt = Offset(122f, 112f)

    private fun switch(test: InputScene.() -> Unit) = scene({
        Switch(on, { changes += it; if (accept) on = it }, Modifier.offset(100.dp, 100.dp), enabled = enabled, loading = loading)
    }, test)

    @Test fun switchTogglesByTapAndClick() = switch {
        touchDown(switchAt); touchUp(switchAt); advance(600)
        click(switchAt)
        assertEquals(listOf(true, false), changes)
    }

    @Test fun switchFollowsADrag() = switch {
        drag(Offset(109f, 112f), Offset(160f, 112f), PointerType.Touch)
        assertEquals(listOf(true), changes)
        // 同方向再拖一次：已经开着，不重复提交
        drag(Offset(130f, 112f), Offset(180f, 112f), PointerType.Touch)
        assertEquals(listOf(true), changes)
    }

    @Test fun switchDragsTheOtherWayWhenMirrored() {
        rtl = true
        // 从右到左时开关在右上角，往左是开
        switch { drag(Offset(290f, 112f), Offset(230f, 112f), PointerType.Touch) }
        assertEquals(listOf(true), changes)
    }

    @Test fun verticalSwipesAreLeftToThePage() = switch {
        drag(switchAt, Offset(124f, 180f), PointerType.Touch)
        assertEquals(emptyList(), changes)
    }

    @Test fun waitingSwitchIgnoresInput() {
        loading = true
        switch { click(switchAt); drag(Offset(109f, 112f), Offset(160f, 112f), PointerType.Touch) }
        assertEquals(emptyList(), changes)
    }

    @Test fun switchUsesTheFinalPositionWhenTheFingerReturnsOnRelease() = switch {
        val start = Offset(109f, 112f)
        touchDown(start)
        touchMove(Offset(155f, 112f))
        advance(160)
        touchUp(start)
        advance(700)
        assertEquals(emptyList(), changes)
        assertEquals(false, on)
    }

    @Test fun disablingDuringAttachmentPreventsALateCommit() = switch {
        val end = Offset(155f, 112f)
        touchDown(Offset(109f, 112f))
        touchMove(end)
        touchUp(end)
        enabled = false
        advance(700)
        assertEquals(emptyList(), changes)
        enabled = true
        frame()
        touchDown(switchAt); touchUp(switchAt)
        advance(700)
        assertEquals(listOf(true), changes)
    }

    // ---- 滚轮：100×135，中间一格 y=67 ----

    private var hour by mutableIntStateOf(9)
    private val hours = mutableListOf<Int>()

    private fun wheel(range: IntRange = 0..23, test: InputScene.() -> Unit) = scene({
        AppWheelPicker(hour, { hours += it; if (accept) hour = it }, range, "小时", Modifier.width(100.dp))
    }, test)

    @Test fun wheelStepsByTapKeyAndMouseWheel() = wheel {
        click(Offset(50f, 120f)); assertEquals(10, hour)
        click(Offset(50f, 15f)); assertEquals(9, hour)
        wheel(Offset(50f, 60f), 1f, ctrl = false); advance(300); assertEquals(10, hour)
        press(Key.Tab); press(Key.DirectionDown); assertEquals(11, hour)
    }

    @Test fun wheelWrapsAroundAndStopsAtWholeItems() {
        hour = 23
        wheel { click(Offset(50f, 120f)); assertEquals(0, hour) }
    }

    @Test fun shortRangesDoNotWrap() {
        hour = 0
        wheel(0..0) { click(Offset(50f, 120f)); drag(Offset(50f, 100f), Offset(50f, 20f), PointerType.Touch) }
        assertEquals(emptyList(), hours)
    }

    @Test fun wheelFlingsThroughSeveralItems() = wheel {
        drag(Offset(50f, 110f), Offset(50f, -150f), PointerType.Touch); advance(3000)
        assertTrue(hours.size >= 7, "只走了 $hours")
        assertEquals(hour, hours.last())
    }

    @Test fun wheelKeepsTravelWhenTheSystemCombinesMoves() = wheel {
        // 两次各滑过 70 px，越过起拖阈值后都应走一格。停一下再松手，排除惯性。
        touchDown(Offset(50f, 110f))
        touchMove(Offset(50f, 40f))
        advance(160)
        touchUp(Offset(50f, 40f))
        advance(600)
        assertEquals(listOf(10), hours)
        touchDown(Offset(50f, 110f))
        touchMove(Offset(50f, 86f))
        advance(160)
        touchUp(Offset(50f, 40f))
        advance(600)
        assertEquals(listOf(10, 11), hours)
    }

    @Test fun rejectedValueRollsBack() {
        accept = false
        wheel {
            click(Offset(50f, 120f)); advance(400)
            assertEquals(listOf(10), hours); assertEquals(9, hour)
            // 又从 9 走到 10，说明滚轮自己退回去了
            click(Offset(50f, 120f)); advance(400)
            assertEquals(listOf(10, 10), hours)
        }
    }

    // ---- 多选操作条 ----

    private var selecting by mutableStateOf(false)
    private var actions by mutableStateOf(listOf("全选", "下载"))
    private val used = mutableListOf<String>()
    private val icons = mapOf("全选" to SoftIcons.SelectAll.outline, "下载" to SoftIcons.Save.outline,
        "分享" to SoftIcons.Share.outline, "删除" to SoftIcons.Trash.outline)

    private fun selection(test: InputScene.() -> Unit) = scene({
        AppSelectionBarHost(selecting, "已选 2", actions.map { SelectionAction(it, it, icons[it] ?: SoftIcons.Share.outline) },
            { used += it }, Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
    }, test)

    @Test fun selectionBarComesAndGoes() = selection {
        assertNull(find("下载"))
        selecting = true; advance(800)
        assertNotNull(find("已选 2")); click(assertNotNull(find("下载")))
        assertEquals(listOf("下载"), used)
        selecting = false; advance(1200)
        assertNull(find("下载"))
    }

    @Test fun selectionBarFollowsItsActions() = selection {
        selecting = true; advance(800)
        actions = listOf("全选", "分享", "删除"); advance(2500)
        assertNull(find("下载")); click(assertNotNull(find("删除")))
        assertEquals(listOf("删除"), used)
    }

    @Test fun actionsThatDoNotFitGoToTheMenu() {
        actions = List(12) { "操作$it" }
        selection {
            selecting = true; advance(800)
            assertNotNull(find("操作0")); assertNull(find("操作11"))
            assertNotNull(find("更多"))
        }
    }
}

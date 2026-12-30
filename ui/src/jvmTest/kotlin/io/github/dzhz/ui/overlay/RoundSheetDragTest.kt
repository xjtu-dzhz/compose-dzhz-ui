@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** 用手指真拖圆角面板（场景 400×800，密度 1）：拖够就收起，没拖够弹回，列表里也能拖走。 */
class RoundSheetDragTest {
    private var show by mutableStateOf(true)

    @Test fun largeMoveCrossingTheTopLeavesItsRemainderAndFlingForTheList() = runTest(BroadcastFrameClock()) {
        val state = RoundSheetState().apply { density = 1f; scope = backgroundScope }
        settled(state) { state.place(760f, 760f, 800f, 0f, 400f, 0f) }
        val connection = state.nestedScrollConnection()
        state.held = true
        val gap = 760f - state.rise
        assertTrue(gap > 0f)
        val taken = connection.onPreScroll(Offset(12f, -gap - 90f), NestedScrollSource.UserInput)
        assertEquals(Offset(0f, -gap), taken)
        assertEquals(760f, state.rise, 0.1f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(100f, -820f)))
    }

    @Test fun cancellingAfterResizeRestoresTheOriginalDetentAtItsNewHeight() = runTest(BroadcastFrameClock()) {
        val clock = coroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        var now = 0L
        fun finishSpring() {
            testScheduler.runCurrent()
            repeat(80) {
                now += 16_000_000
                clock.sendFrame(now)
                testScheduler.runCurrent()
            }
        }
        suspend fun checkResize(content: Float, expanded: Boolean, newContent: Float, available: Float, expected: Float) {
            val state = RoundSheetState().apply { density = 1f; scope = backgroundScope }
            settled(state) { state.place(content, 1000f, 1000f, 0f, 400f, 0f) }
            if (expanded) {
                state.dragBy(1000f - state.rise)
                state.release(0f)
                finishSpring()
                assertEquals(1000f, state.rise, 0.5f)
            }
            state.dragBy(-20f)
            state.place(newContent, available, available, 0f, 400f, 0f)
            state.cancelDrag()
            finishSpring()
            assertEquals(expected, state.rise, 0.5f)
            assertEquals(0, state.asked)
        }
        checkResize(1000f, true, 900f, 1000f, 900f)
        // 旧中档或单档像素值碰巧等于新大档，也不能自动升档。
        checkResize(1000f, false, 560f, 700f, 392f)
        checkResize(600f, false, 600f, 760f, 425.6f)
        checkResize(1000f, true, 600f, 1000f, 600f)
    }

    @Test
    fun draggingShortPanelDownClosesIt() = scene(long = false) {
        val at = assertNotNull(find("内容"))
        slowDrag(at, 150f)
        assertEquals(false, show)
    }

    @Test
    fun smallDragSpringsBack() = scene(long = false) {
        val before = assertNotNull(find("内容"))
        slowDrag(before, 40f)
        assertEquals(true, show)
        assertEquals(before.y, assertNotNull(find("内容")).y, 1f)
    }

    @Test
    fun lockedPanelStays() = scene(long = false, locked = true) {
        slowDrag(assertNotNull(find("内容")), 180f)
        assertEquals(true, show)
    }

    @Test
    fun listAtTopDragsThePanelAway() = scene(long = true) {
        slowDrag(assertNotNull(find("第 2 行")), 200f)
        assertEquals(false, show)
    }

    @Test fun cancelledDirectAndNestedDragsRestoreThePanelWithoutDismissing() {
        for (long in listOf(false, true)) {
            show = true
            var taken = false
            scene(long, hostModifier = Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                        if (change.previousPressed && !change.pressed) {
                            change.consume()
                            taken = true
                            break
                        }
                    }
                }
            }) {
                val label = if (long) "第 2 行" else "内容"
                val before = assertNotNull(find(label))
                touchDown(before)
                for (i in 1..20) touchMove(before + Offset(0f, 10f * i))
                assertTrue(assertNotNull(find(label)).y > before.y + 80f, "未拖动 $label")
                touchUp(before + Offset(0f, 200f))
                advance(900)
                assertTrue(taken, "宿主未接走 $label 的抬手")
                assertTrue(show, "$label 取消后误关")
                assertEquals(before.y, assertNotNull(find(label)).y, 1f)
                slowDrag(before, 200f)
                assertEquals(false, show)
            }
        }
    }

    @Test
    fun fullHeightListClosesFromTheTitle() = scene(long = true) {
        slowDrag(assertNotNull(find("第 5 行")), -300f)
        assertEquals(true, show)
        slowDrag(assertNotNull(find("标题")), 200f)
        assertEquals(false, show)
    }

    /** 滚轮没有松手那一下：往下滚面板自己升到顶，滚回头也不把面板带下来。 */
    @Test
    fun wheelNeverLeavesThePanelHalfway() = scene(long = true) {
        val middle = assertNotNull(find("标题")).y
        wheel(Offset(200f, 600f), 1f, ctrl = false)
        advance(900)
        val top = assertNotNull(find("标题")).y
        assertTrue(top < 60f && top < middle - 200f, "从 $middle 停在了 $top")
        repeat(6) { wheel(Offset(200f, 600f), -3f, ctrl = false) }
        advance(900)
        assertEquals(top, assertNotNull(find("标题")).y, 1f)
        assertEquals(true, show)
    }

    /** 停在大半屏时键盘升起来：面板用满剩下的高度，不把下半截压在键盘后面；键盘收了回到大半屏。 */
    @Test
    fun keyboardGivesTheHalfPanelAllTheRoom() = runTest(BroadcastFrameClock()) {
        val clock = coroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        val state = RoundSheetState().apply { density = 1f; scope = backgroundScope }
        fun place(keyboard: Float) = state.place(
            content = 760f - keyboard, available = 760f - keyboard, bottom = 800f - keyboard, left = 0f, width = 400f, screenCorner = 0f, typing = keyboard > 0f,
        )
        settled(state) { place(0f) }
        val half = state.frame!!.naturalHeight
        assertEquals(760f * 0.56f, half, 1f)
        var now = 0L
        fun move(keyboards: Iterable<Int>) {
            for (k in keyboards) { place(k.toFloat()); testScheduler.runCurrent(); now += 16_000_000; clock.sendFrame(now); testScheduler.runCurrent() }
        }
        move((20..300 step 20) + List(60) { 300 })
        assertEquals(460f, state.frame!!.naturalHeight, 1f)
        move((280 downTo 0 step 20) + List(60) { 0 })
        assertEquals(half, state.frame!!.naturalHeight, 1f)
    }

    /** 匀速往下拖：面板基本贴着手指，一步都不能丢（丢了就越拖越落后，看着像拖不动）。 */
    @Test
    fun panelFollowsTheFingerAtConstantSpeed() = glass {
        val at = assertNotNull(find("内容"))
        touchDown(at)
        for (i in 1..12) touchMove(at + Offset(0f, 8f * i))
        val half = assertNotNull(find("内容")).y
        for (i in 13..18) touchMove(at + Offset(0f, 8f * i))
        frame()
        assertEquals(48f * 0.94f, assertNotNull(find("内容")).y - half, 7f)
        touchUp(at + Offset(0f, 144f))
    }

    /** 快速往上抬再松手：面板只走手指的一小截，松手后不再往上窜，最后回到原位、不弹。 */
    @Test
    fun quickLiftIsHeavyAndDoesNotShootUp() = glass {
        val at = assertNotNull(find("内容"))
        fun lifted() = at.y - assertNotNull(find("内容")).y
        touchDown(at)
        for (i in 1..5) touchMove(at - Offset(0f, 40f * i))
        frame()
        val held = lifted()
        assertTrue(held in 5f..45f, "手指走了 200，面板抬了 $held")
        touchUp(at - Offset(0f, 200f))
        var peak = 0f
        var lowest = 0f
        repeat(60) {
            frame()
            peak = maxOf(peak, lifted())
            lowest = minOf(lowest, lifted())
        }
        assertTrue(peak <= held + 15f, "松手后又窜到 $peak")
        assertTrue(lowest >= -1f, "回落冲过头 $lowest")
        assertEquals(0f, lifted(), 1f)
        assertEquals(true, show)
    }

    /** 快速往下拽：面板当场就在手指该在的地方，不落后；停住后没拖够就松手，直接回到原位。 */
    @Test
    fun quickPullDownKeepsUp() = glass {
        val at = assertNotNull(find("内容"))
        fun sunk() = (find("内容") ?: at).y - at.y
        touchDown(at)
        for (i in 1..3) touchMove(at + Offset(0f, 25f * i))
        val quick = sunk()
        repeat(30) { touchMove(at + Offset(0f, 75f)) }
        val held = sunk()
        // 手指开头十几个像素用来判定是不是在拖，不算
        assertTrue(held in 45f..60f, "停住后面板在 $held")
        assertEquals(held, quick, 1f)
        touchUp(at + Offset(0f, 75f))
        var deepest = 0f
        repeat(60) { frame(); deepest = maxOf(deepest, sunk()) }
        assertTrue(deepest <= held + 1f, "松手后又往下窜到 $deepest")
        assertEquals(0f, sunk(), 1f)
        assertEquals(true, show)
    }

    /** 拖不走的面板：往下越拉越难，松手不窜。 */
    @Test
    fun lockedPanelPullsLikeRubber() = scene(long = false, locked = true) {
        val at = assertNotNull(find("内容"))
        fun sunk() = assertNotNull(find("内容")).y - at.y
        touchDown(at)
        for (i in 1..5) touchMove(at + Offset(0f, 40f * i))
        val held = sunk()
        assertTrue(held in 5f..45f, "手指走了 200，面板走了 $held")
        touchUp(at + Offset(0f, 200f))
        var deepest = 0f
        repeat(60) { frame(); deepest = maxOf(deepest, sunk()) }
        assertTrue(deepest <= held + 15f, "松手后又窜到 $deepest")
        assertEquals(0f, sunk(), 1f)
        assertEquals(true, show)
    }

    /** 同样的距离，慢慢抬和快速抬停在同一个高度：阻力只看距离。 */
    @Test
    fun slowLiftSettlesUnderTheFinger() = glass {
        val at = assertNotNull(find("内容"))
        fun heldAfter(steps: Int): Float {
            touchDown(at)
            for (i in 1..steps) touchMove(at - Offset(0f, 200f * i / steps))
            frame()
            val held = at.y - assertNotNull(find("内容")).y
            touchUp(at - Offset(0f, 200f))
            advance(1200)
            return held
        }
        val slow = heldAfter(40)
        assertTrue(slow in 30f..45f, "$slow")
        assertEquals(slow, heldAfter(4), 2f)
    }

    @Test
    fun quickFlickClosesIt() = glass {
        val at = assertNotNull(find("内容"))
        touchDown(at)
        for (i in 1..5) touchMove(at + Offset(0f, 16f * i))
        touchUp(at + Offset(0f, 80f))
        advance(900)
        assertEquals(false, show)
    }

    @Test
    fun draggingFromTheButtonAlsoWorks() = glass {
        slowDrag(assertNotNull(find("完成")), 170f)
        assertEquals(false, show)
    }

    /**
     * 键盘匀速升起、再快速收下（可用高度和底边逐帧变）：每一帧面板的底边都贴着键盘、高度正好放得下，
     * 不慢半拍，停下来以后也不再动。
     */
    @Test
    fun keyboardIsFollowedExactly() = runTest(BroadcastFrameClock()) {
        val state = RoundSheetState().apply { density = 1f; scope = backgroundScope; halfFirst = false }
        fun place(keyboard: Float) {
            val bottom = 800f - keyboard
            state.place(content = minOf(700f, bottom - 40f), available = bottom - 40f, bottom = bottom, left = 0f, width = 400f, screenCorner = 0f)
        }
        settled(state) { place(0f) }
        for (keyboard in (0..300 step 20) + (300 downTo 0 step 60) + listOf(0, 0, 0)) {
            place(keyboard.toFloat())
            val f = state.frame!!
            val bottom = f.top + f.naturalHeight * f.scale + f.inset
            assertEquals(800f - keyboard, bottom, 0.6f, "键盘 $keyboard")
            assertEquals(minOf(700f, 760f - keyboard), f.naturalHeight, 0.6f, "键盘 $keyboard")
        }
    }

    /** 内容自己展开、收起：底边不动，上沿紧跟内容，落后不多、不冲过头，停下来马上停住。 */
    @Test
    fun contentIsFollowedClosely() = runTest(BroadcastFrameClock()) {
        val clock = coroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        val state = RoundSheetState().apply { density = 1f; scope = backgroundScope }
        fun place(content: Float) = state.place(content, available = 760f, bottom = 800f, left = 0f, width = 400f, screenCorner = 0f)
        settled(state) { place(300f) }
        var now = 0L
        fun frame() { now += 16_000_000; clock.sendFrame(now); testScheduler.runCurrent() }
        fun run(from: Float, to: Float) {
            val low = minOf(from, to) - 0.6f
            val high = maxOf(from, to) + 0.6f
            for (i in 1..18) {
                val goal = from + (to - from) * i / 18f
                place(goal); testScheduler.runCurrent(); frame()
                val f = state.frame!!
                assertEquals(800f, f.top + f.naturalHeight * f.scale + f.inset, 0.6f, "底边动了")
                assertTrue(f.naturalHeight in low..high, "冲过头 ${f.naturalHeight}")
                // 180 像素 0.29 秒，落后 0.08 秒大约是 50 像素
                assertTrue(abs(f.naturalHeight - goal) < 60f, "落后太多 ${f.naturalHeight} / $goal")
            }
            repeat(20) { frame() }
            assertEquals(to, state.frame!!.naturalHeight, 0.6f)
        }
        run(300f, 480f)
        run(480f, 300f)
    }

    /** 拖下去收起，再打开：回到原来的位置，不会卡在底下。 */
    @Test
    fun reopensAfterBeingDraggedAway() = scene(long = false) {
        val before = assertNotNull(find("内容"))
        repeat(2) {
            slowDrag(before, 150f)
            assertEquals(false, show)
            show = true
            advance(900)
            assertEquals(before.y, assertNotNull(find("内容")).y, 1f)
        }
    }

    /** 还在滑上来时内容变高（数据刚加载好）：面板接着往上走，不在半路停住。 */
    @Test
    fun keepsRisingWhenContentGrowsWhileOpening() = runTest(BroadcastFrameClock()) {
        val clock = coroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        val state = RoundSheetState().apply { density = 1f; scope = backgroundScope; halfFirst = false }
        var now = 0L
        fun frame(content: Float) {
            state.place(content, available = 760f, bottom = 800f, left = 0f, width = 400f, screenCorner = 0f)
            Snapshot.sendApplyNotifications()
            testScheduler.runCurrent()
            now += 16_000_000
            clock.sendFrame(now)
            testScheduler.runCurrent()
        }
        backgroundScope.launch { state.open() }
        testScheduler.runCurrent()
        repeat(6) { frame(300f) }
        assertTrue(state.rise in 1f..299f, "还没走到一半：${state.rise}")
        repeat(8) {
            val last = state.rise
            frame(480f)
            assertTrue(state.rise > last + 1f, "第 $it 帧停在 $last")
        }
        repeat(60) { frame(480f) }
        assertEquals(480f, state.rise, 0.6f)
    }

    /** 直接摆到停稳的样子。 */
    private suspend fun TestScope.settled(state: RoundSheetState, place: () -> Unit) {
        val clock = coroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        val opening = backgroundScope.launch { state.open() }
        testScheduler.runCurrent()
        place()
        Snapshot.sendApplyNotifications()
        testScheduler.runCurrent()
        var now = -4_000_000_000L
        while (opening.isActive) {
            now += 16_000_000
            clock.sendFrame(now)
            testScheduler.runCurrent()
            check(now < 0) { "打不开" }
        }
    }

    /** 和应用里一样的搭法：玻璃窗口里，内容带按钮。 */
    private fun glass(test: InputScene.() -> Unit) {
        InputScene.run(InputProfile.Touch, {
            GlassWindow(glass = true) {
                Box(Modifier.fillMaxSize())
                RoundSheet(show, { show = false }, title = "标题") {
                    Column {
                        Box(Modifier.fillMaxWidth().height(200.dp)) { Text("内容") }
                        PillButton("完成", {}, Modifier.fillMaxWidth())
                    }
                }
            }
        }) {
            advance(900)
            test()
        }
    }

    /** 慢慢拖，停一会儿再松手：只看拖了多远，不靠甩。 */
    private fun InputScene.slowDrag(from: Offset, dy: Float) {
        touchDown(from)
        for (i in 1..20) touchMove(from + Offset(0f, dy * i / 20f))
        repeat(12) { touchMove(from + Offset(0f, dy)) }
        touchUp(from + Offset(0f, dy))
        advance(900)
    }

    private fun scene(long: Boolean, locked: Boolean = false, hostModifier: Modifier = Modifier, test: InputScene.() -> Unit) {
        InputScene.run(InputProfile.Touch, {
            OverlayHost(hostModifier) {
                Box(Modifier.fillMaxSize())
                RoundSheet(show, { show = false }, title = "标题", allowDismiss = !locked) {
                    if (long) {
                        LazyColumn { items(40) { Text("第 ${it + 1} 行", Modifier.fillMaxWidth().height(48.dp)) } }
                    } else {
                        Box(Modifier.fillMaxWidth().height(200.dp)) { Text("内容") }
                    }
                }
            }
        }) {
            advance(900)
            test()
        }
    }
}

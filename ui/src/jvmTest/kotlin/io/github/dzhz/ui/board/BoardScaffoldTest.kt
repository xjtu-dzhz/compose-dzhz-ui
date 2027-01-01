package io.github.dzhz.ui.board

import io.github.dzhz.ui.controls.SoftIcons
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerButton
import io.github.dzhz.ui.head.HeadState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.HistoricalChange
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.dzhz.ui.head.HeadCard
import io.github.dzhz.ui.head.HeadContent
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.HeadLead
import io.github.dzhz.ui.head.HeadLine
import io.github.dzhz.ui.head.rememberHead
import io.github.dzhz.ui.theme.DzhzTheme
import javax.swing.SwingUtilities
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher

/** 整页真跑：长按拿起、进出编辑态。 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class BoardScaffoldTest {
    // 最上面一组是空的（只在编辑态显示）、第二组没名字（编辑态才有标题行）：进出编辑态时它们在眼前的卡片上面一增一减
    private val layout = BoardLayout(
        listOf(BoardGroup("empty"), BoardGroup("g0", tiles = row("g0"))) + (1..8).map { BoardGroup("g$it", "第 $it 组", tiles = row("g$it")) },
    )

    private lateinit var headState: HeadState

    private fun row(id: String) = List(4) { BoardTile("$id/$it", "$id-$it", x = it % 2 * 2f, y = (it / 2).toFloat(), w = 2f, h = 1f) }
    private val faces = layout.groups.flatMap { it.tiles }.associate { tile ->
        tile.faceKey to CardFace(tile.faceKey, SoftIcons.Add.outline, tile.faceKey, colors = CardColors.of(Color(0xFF2B76FF)), onClick = {})
    }

    private inner class Page(val scene: ImageComposeScene, val clock: TestDispatcher, val board: () -> BoardState, val timeout: () -> Long) {
        var now = 0L

        fun frame() {
            clock.scheduler.advanceTimeBy(16)
            now += 16
            scene.render(now * 1_000_000)
            clock.scheduler.runCurrent()
        }

        fun frames(count: Int) = repeat(count) { frame() }

        /** 按没裁过的位置看：滚出屏幕的部分会被裁掉。不合并子树：平时整张卡能点，字会并进卡里，进出编辑态找到的就不是同一块。 */
        fun find(label: String): Rect? {
            fun SemanticsNode.look(): SemanticsNode? =
                if (config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label } || label in config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()) this
                else children.firstNotNullOfOrNull { it.look() }
            return scene.semanticsOwners.first().unmergedRootSemanticsNode.look()?.let { Rect(it.positionInRoot, it.size.toSize()) }
        }

        fun send(type: PointerEventType, at: Offset, time: Long = now, pointer: PointerType = PointerType.Touch) =
            scene.sendPointerEvent(type, at, timeMillis = time, type = pointer)

        fun longPress(at: Offset) {
            send(PointerEventType.Press, at)
            frames((timeout() / 16 + 3).toInt())
        }

        /** 走完 [count] 帧，返回一帧里最多挪了多少。 */
        fun watch(title: String, count: Int): Float {
            var most = 0f
            var last = assertNotNull(find(title)).top
            repeat(count) { frame(); val at = assertNotNull(find(title)).top; most = maxOf(most, abs(at - last)); last = at }
            return most
        }
    }

    private fun page(scroll: ScrollState = ScrollState(0), saved: (BoardLayout) -> Unit = {}, width: Int = 400, side: Dp = 0.dp, direction: LayoutDirection = LayoutDirection.Ltr, block: Page.() -> Unit) = SwingUtilities.invokeAndWait {
        val clock = StandardTestDispatcher()
        var timeout = 0L
        lateinit var board: BoardState
        val scene = ImageComposeScene(width, 800, Density(1f), direction, coroutineContext = clock) {
            DzhzTheme(dark = false) {
                timeout = LocalViewConfiguration.current.longPressTimeoutMillis
                board = rememberBoard(layout, saved, scroll = scroll)
                val head = rememberHead(scroll, HeadImage.Solid(Color(0xFF2B76FF))).also { headState = it }
                BoardScaffold(
                    board, faces, BoardLook(),
                    sideInsets = PaddingValues(start = side),
                    head = head,
                    headContent = { width ->
                        HeadContent(head, width) {
                            Spacer(Modifier.height(80.dp))
                            HeadCard(head) {
                                HeadLead(head, "头条", {}, time = "8:00", detail = "说明")
                                HeadLine(head, "小行", more = 3)
                            }
                        }
                    },
                )
            }
        }
        try {
            Page(scene, clock, { board }) { timeout }.run { frames(60); block() }
        } finally {
            scene.close()
        }
    }

    @Test fun liftedCardFollowsSubpixelMovesAndReversalsOnTheSameFrame() = dragIn(LayoutDirection.Ltr)

    @Test fun liftedCardStaysUnderTheFingerInRtl() = dragIn(LayoutDirection.Rtl)

    private fun dragIn(direction: LayoutDirection) = page(direction = direction) {
        fun position() = assertNotNull(find("g1-0")).topLeft
        val from = assertNotNull(find("g1-0")).center
        longPress(from)
        frames(64)
        assertTrue(board().session.draggingTile)
        val start = position()
        assertEquals(from.x, assertNotNull(find("g1-0")).center.x, 12f, "拿起时卡片应留在手指下")
        for (dy in listOf(0.25f, 0.5f, 0.75f, 1f, 0.5f, -0.25f, 0f)) {
            val delta = Offset(-dy / 2, dy)
            send(PointerEventType.Move, from + delta)
            frame()
            val moved = position() - start
            assertEquals(delta.x, moved.x, 0.01f, "水平位移 $delta")
            assertEquals(delta.y, moved.y, 0.01f, "垂直位移 $delta")
        }
        send(PointerEventType.Release, from)
        frames(60)
        assertFalse(board().session.active || board().ghostSettling)
    }

    private fun switchEditing(from: Int, title: String, slides: Boolean = false) {
        val scroll = ScrollState(0)
        page(scroll) {
            scroll.dispatchRawDelta(from.toFloat())
            frames(10)
            val start = scroll.value
            val rest = assertNotNull(find(title)).top
            longPress(Offset(5f, 400f))
            send(PointerEventType.Release, Offset(5f, 400f))
            val entering = watch(title, 120)
            assertNotNull(find("新建分组"), "没进编辑态")
            assertTrue(board().editing.on)
            board().saveAndQuitEdit()
            val leaving = watch(title, 120)
            // 整页收拢本身会挪一点，一帧不超过十来个像素；空组和标题行加起来有上百，跳一下就超
            assertTrue(entering < 24f, "进编辑态跳了 $entering")
            assertTrue(leaving < 24f, "出编辑态跳了 $leaving")
            if (!slides) {
                assertEquals(rest, assertNotNull(find(title)).top, 1.5f, "回来后不在原处")
                assertEquals(start.toFloat(), scroll.value.toFloat(), 1.5f)
            }
        }
    }

    @Test fun editingKeepsThePlaceInTheMiddle() = switchEditing(500, "g4-0")

    @Test fun editingKeepsThePlaceAtTheTop() = switchEditing(0, "g0-0")

    @Test fun editingAtTheBottomDoesNotJump() = switchEditing(100_000, "g7-0", slides = true)

    @Test fun leavingWithoutChangesSavesNothing() {
        var saved: BoardLayout? = null
        page(saved = { saved = it }) {
            longPress(Offset(5f, 400f))
            send(PointerEventType.Release, Offset(5f, 400f))
            frames(30)
            board().saveAndQuitEdit()
            frames(30)
        }
        assertNull(saved)
    }

    /** 同一段下拉有时会排到长按回调之后。只信事件时间，不拿主线程恢复时的时间来猜。 */
    @OptIn(androidx.compose.ui.InternalComposeUiApi::class)
    @Test fun delayedPullReturnsToTheTopWithoutSavingADrag() {
        for (batched in listOf(false, true)) {
            var saved = 0
            val scroll = ScrollState(96)
            page(scroll, saved = { saved++ }) {
                val from = assertNotNull(find("g1-0")).center
                val to = from + Offset(0f, 172f)
                val start = now
                fun sendTouch(type: PointerEventType, at: Offset, time: Long, samples: List<HistoricalChange> = emptyList()) =
                    scene.sendPointerEvent(type, listOf(ComposeScenePointer(
                        PointerId(0L), at, type != PointerEventType.Release, PointerType.Touch, historical = samples,
                    )), timeMillis = time)

                sendTouch(PointerEventType.Press, from, start)
                clock.scheduler.advanceTimeBy(996)
                now += 996
                frame()
                assertTrue(board().session.active, "长按应已拿起卡片")
                if (batched) {
                    sendTouch(PointerEventType.Move, to, now, listOf(HistoricalChange(start + 140, to)))
                } else {
                    sendTouch(PointerEventType.Move, from + Offset(0f, 2f), start + 16)
                    sendTouch(PointerEventType.Move, to, start + 140)
                }
                frame()
                assertFalse(board().session.active)
                assertEquals(0, scroll.value)
                sendTouch(PointerEventType.Release, to, now)
                frames(35)
                assertEquals(0, saved)
            }
        }
    }

    @Test fun aRealLongPressCanPauseBeforeAndDuringTheDrag() {
        val scroll = ScrollState(96)
        page(scroll) {
            val from = assertNotNull(find("g1-0")).center
            val to = assertNotNull(find("g1-3")).center
            longPress(from)
            frames(32)
            send(PointerEventType.Move, from + Offset(0f, 4f))
            frames(36)
            send(PointerEventType.Move, to)
            frame()
            assertTrue(board().session.active)
            assertEquals(96, scroll.value)
            send(PointerEventType.Release, to)
            frames(35)
            assertFalse(board().session.active)
        }
    }

    @Test fun delayedShortReleaseAbortsPickupWithoutDroppingTheTile() {
        var saves = 0
        page(saved = { saves++ }) {
            val at = assertNotNull(find("g1-0")).center
            val start = now
            longPress(at)
            assertTrue(board().session.active)
            send(PointerEventType.Release, at, start + timeout() - 1)
            assertFalse(board().session.active)
            assertFalse(board().session.settling)
            assertFalse(board().ghostSettling)
            assertEquals(0, saves)

            val next = now
            longPress(at)
            send(PointerEventType.Release, at, next + timeout())
            assertTrue(board().session.settling, "达到长按时长的抬手仍应正常落下")
        }
    }

    @Test fun delayedStylusMoveHandsBackToScroll() {
        val scroll = ScrollState(96)
        page(scroll) {
            val from = assertNotNull(find("g1-0")).center
            val to = from + Offset(0f, 64f)
            val start = now
            send(PointerEventType.Press, from, pointer = PointerType.Stylus)
            frames((timeout() / 16 + 3).toInt())
            assertTrue(board().session.active)
            send(PointerEventType.Move, to, start + 120, PointerType.Stylus)
            assertFalse(board().session.active)
            frame()
            assertTrue(scroll.value in 1..95)
            send(PointerEventType.Release, to, pointer = PointerType.Stylus)
        }
    }

    @Test fun delayedHeaderScrollAbortsReorderingBeforeTheNextFrame() {
        val scroll = ScrollState(320)
        page(scroll) {
            val state = board()
            state.startEditing()
            frames(60)
            val initial = scroll.value
            val slot = state.dragGeometry.slots.first {
                state.session.viewportNow(Offset(it.left, it.top)).y in 200f..500f
            }
            val from = state.session.viewportNow(Offset(slot.left + slot.width / 2, (slot.top + slot.gridTop) / 2))
            val start = now
            longPress(from)
            assertEquals(BoardDragMode.GROUP, state.session.mode)
            val to = from + Offset(0f, 64f)
            send(PointerEventType.Move, to, start + 120)
            assertFalse(state.session.active)
            assertFalse(state.session.settling)
            assertNull(state.reorderSettleId)
            frame()
            assertNull(state.reorderLift(slot.groupId))
            assertTrue(scroll.value in 1 until initial)
            send(PointerEventType.Release, to)
        }
    }

    /** 常规态长按拿起一张挪到同组另一格：松手就存，别的组原样。 */
    @Test fun draggingACardSavesItsNewPlace() {
        var saved: BoardLayout? = null
        page(saved = { saved = it }) {
            val from = assertNotNull(find("g1-0")).center
            val to = assertNotNull(find("g1-3")).center
            longPress(from)
            for (step in 1..12) { send(PointerEventType.Move, from + (to - from) * (step / 12f)); frame() }
            frames(40)
            send(PointerEventType.Release, to)
            frames(80)
        }
        val after = assertNotNull(saved, "没存")
        val moved = assertNotNull(after.tile("g1/0"))
        assertEquals(2f to 1f, moved.x to moved.y)
        assertTrue(after.isConsistent())
        assertEquals(layout.groups.last(), after.groups.last())
    }

    /** 旁边有侧栏：列数按让开以后剩下的宽度算；头图仍按整页宽，裁剪框里大卡才在屏幕上那个位置。 */
    @Test fun aSideBarNarrowsTheCardsButNotTheHead() {
        fun lefts(side: Dp) = buildList { page(width = 800, side = side) { add(assertNotNull(find("g0-0"))); add(assertNotNull(find("g1-0"))); add(assertNotNull(find("头条"))) } }
        val (one, two) = lefts(0.dp)
        assertTrue(abs(two.left - one.left) > 200f, "800 宽、没有侧栏时应该两列")
        val (first, second, title) = lefts(148.dp)
        assertEquals(first.left, second.left, 1f, "让开以后只剩 652，应该一列")
        assertTrue(first.left > 148f && title.left > 148f)
        val frame = assertNotNull(headState.frame)
        assertEquals(800.dp, frame.width)
        assertTrue(frame.card.left * 800f > 148f && frame.card.left * 800f <= title.left, "大卡记成了 ${frame.card}")
    }

    /** 鼠标在卡片上点右键进编辑态。 */
    @Test fun rightClickOnACardStartsEditing() = page {
        val at = assertNotNull(find("g1-0")).center
        val held = PointerButtons(isSecondaryPressed = true)
        scene.sendPointerEvent(PointerEventType.Move, at, timeMillis = now, type = PointerType.Mouse); frame()
        scene.sendPointerEvent(PointerEventType.Press, at, timeMillis = now, type = PointerType.Mouse, buttons = held, button = PointerButton.Secondary); frame()
        scene.sendPointerEvent(PointerEventType.Release, at, timeMillis = now, type = PointerType.Mouse, buttons = PointerButtons(), button = PointerButton.Secondary)
        frames(60)
        assertTrue(board().editing.on)
    }
}

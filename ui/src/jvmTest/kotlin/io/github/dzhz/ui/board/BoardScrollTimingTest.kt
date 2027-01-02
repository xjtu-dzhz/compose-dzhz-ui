package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.feedback.DropRefresh
import io.github.dzhz.ui.feedback.LocalPull
import io.github.dzhz.ui.glass.base.BoardPreparation
import io.github.dzhz.ui.glass.base.LocalBoardPreparation
import io.github.dzhz.ui.head.HeadContent
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.HeadState
import io.github.dzhz.ui.head.rememberHead
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 按下起算，记录首次滚动以及接管后的每帧位移。 */
class BoardScrollTimingTest {
    private val layout = BoardLayout(List(6) { index ->
        BoardGroup("g$index", "组 $index", tiles = listOf(BoardTile("tile$index", "page$index", 0f, 0f, 4f, 2f)))
    })
    private var clicks = 0
    private val faces = layout.groups.associate {
        val id = it.tiles.single().faceKey
        id to CardFace(id, SoftIcons.Add.outline, id, colors = CardColors.of(Color.Blue), onClick = { clicks++ })
    }

    @Test fun idleWorkYieldsOnDownAndResumesAfterReleaseCancellationOrInertia() {
        val scroll = ScrollState(0)
        val enabled = mutableStateOf(true)
        lateinit var idle: () -> Boolean
        val observe: BoardPreparation = { check -> idle = check }
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalBoardPreparation provides observe) {
                BoardScaffold(rememberBoard(layout, {}, scroll = scroll), faces, BoardLook(), enabled = enabled.value)
            }
        }) {
            advance(900)
            val start = assertNotNull(find("page1"))
            assertTrue(idle())
            touchDown(start)
            assertFalse(idle())
            assertFalse(scroll.isScrollInProgress)
            touchUp(start)
            advance(300)
            assertTrue(idle())
            assertEquals(1, clicks)

            // 覆盖层使手势节点在抬手前退出。恢复时不能留下按住的标记。
            touchDown(start)
            enabled.value = false
            advance(64)
            assertFalse(idle())
            touchUp(start)
            enabled.value = true
            advance(300)
            assertTrue(idle())

            val before = clicks
            touchDown(start)
            for (i in 1..8) {
                touchMove(start - Offset(0f, 16f * i))
                assertFalse(idle())
            }
            assertTrue(scroll.value > 0)
            touchUp(start - Offset(0f, 128f))
            assertTrue(scroll.isScrollInProgress)
            assertFalse(idle())
            advance(2_000)
            assertTrue(idle())
            assertEquals(before, clicks)
        }
    }

    @Test fun topOverscrollStretchesTheHeadPictureAndReleasesItWithTheContent() {
        for (page in listOf(BoardLayout(), layout)) {
            val scroll = ScrollState(0)
            lateinit var head: HeadState
            InputScene.run(InputProfile.Touch, {
                head = rememberHead(scroll, HeadImage.Solid(Color.Blue))
                BoardScaffold(
                    rememberBoard(page, {}, scroll = scroll), faces, BoardLook(), head = head,
                    headContent = { width -> HeadContent(head, width) { Spacer(Modifier.height(180.dp)) } },
                )
            }) {
                advance(800)
                val picture = assertNotNull(head.still?.coordinates)
                fun pictureBottom() = picture.localToRoot(Offset(0f, picture.size.height.toFloat())).y
                fun contentTop() = assertNotNull(head.content).positionInRoot().y
                val bottom = pictureBottom()
                val top = contentTop()
                fun checkStretch() {
                    assertEquals(contentTop() - top, pictureBottom() - bottom, 0.01f, "头图底边应该跟着内容移动")
                    assertEquals(0f, picture.positionInRoot().y, 0.01f)
                }
                val start = Offset(180f, 120f)
                touchDown(start)
                for (step in 1..12) {
                    touchMove(start + Offset(0f, 12f * step))
                    checkStretch()
                }
                assertTrue(contentTop() - top > 8f, "没有拉动内容，滚动范围 ${scroll.maxValue}")
                assertEquals(0, scroll.value)
                advance(64)
                touchUp(start + Offset(0f, 144f))
                repeat(30) {
                    frame()
                    checkStretch()
                }
                advance(500)
                assertEquals(top, contentTop(), 0.01f)
                assertEquals(bottom, pictureBottom(), 0.01f)
            }
        }
    }

    @Test fun steadyVerticalDragsStartWithinThreeFramesAndFollowEveryMove() {
        for (step in listOf(4, 16)) {
            val scroll = ScrollState(0)
            var slop = 0f
            InputScene.run(InputProfile.Touch, {
                slop = LocalViewConfiguration.current.touchSlop
                BoardScaffold(rememberBoard(layout, {}, scroll = scroll), faces, BoardLook())
            }) {
                advance(900)
                assertTrue(scroll.maxValue > 34 * step)
                val from = Offset(96f, 680f)
                touchDown(from)
                var first = 0
                var y = from.y
                val positions = List(34) { index ->
                    y -= step
                    val before = scroll.value
                    touchMove(Offset(from.x, y))
                    if (first != 0) assertEquals(before + step, scroll.value, "起滚后的第 ${index + 1} 帧")
                    if (scroll.value > 0 && first == 0) first = index + 1
                    if (step == 16) {
                        val expected = (from.y - y - slop).coerceAtLeast(0f).roundToInt()
                        assertEquals(expected, scroll.value, "快滑照旧使用系统阈值")
                    }
                    scroll.value
                }
                assertEquals(if (step == 4) 3 else 2, first)
                // 每一个可匹配的指尖位置从按下开始计时，包含触摸阈值造成的跟随距离。
                val lags = (1..34).mapNotNull { sample ->
                    positions.indexOfFirst { it >= sample * step }.takeIf { it >= 0 }?.let { (it + 1 - sample) * 16 }
                }
                assertTrue(lags.size >= 31 && lags.max() <= 50, "跟随延迟 $lags")
                repeat(3) {
                    y += step
                    val before = scroll.value
                    touchMove(Offset(from.x, y))
                    assertEquals(before - step, scroll.value)
                }
                touchUp(Offset(from.x, y))
                assertEquals(0, clicks)
            }
        }
    }

    @Test fun movesDeliveredTogetherReachTheLatestPositionInOneFrame() {
        val scroll = ScrollState(0)
        val look = BoardLook()
        InputScene.run(InputProfile.Touch, {
            BoardScaffold(rememberBoard(layout, {}, scroll = scroll), faces, look)
        }) {
            advance(900)
            val from = Offset(96f, 640f)
            fun at(dy: Float) = from - Offset(0f, dy)
            touchDown(from)
            touchMove(at(40f))
            val initial = scroll.value
            assertTrue(initial > 0)
            touchBurst(listOf(at(42.25f), at(48.5f), at(59f)))
            assertEquals(initial + 19, scroll.value)
            touchBurst(listOf(at(55f), at(46.75f), at(43f)))
            assertEquals(initial + 3, scroll.value)
            frame()
            assertEquals(initial + 3, scroll.value)
            touchUp(at(43f))
            assertEquals(0, clicks)
        }
    }

    @Test fun aContinuousSlowDragScrollsBeforeTheTileCanTakeItAsALongPress() {
        for (step in listOf(0.5f, 1f)) {
            val scroll = ScrollState(0)
            lateinit var board: BoardState
            InputScene.run(InputProfile.Touch, {
                board = rememberBoard(layout, {}, scroll = scroll)
                BoardScaffold(board, faces, BoardLook())
            }) {
                advance(900)
                val from = assertNotNull(find("page1"))
                touchDown(from)
                val count = (40f / step).toInt()
                for (i in 1..count) {
                    touchMove(from - Offset(0f, i * step))
                    assertTrue(!board.session.active && !board.editing.on, "第 ${i} 次移动误拿起卡片")
                    if (i * step >= 12f) {
                        assertEquals((i * step - 10.8f).roundToInt(), scroll.value, "第 ${i} 次移动")
                    }
                }
                touchUp(from - Offset(0f, 40f))
                assertEquals(0, clicks)
            }
        }
    }

    @Test fun aTapMayWobbleMoveDiagonallyOrPullAgainstTheTop() {
        val scroll = ScrollState(0)
        InputScene.run(InputProfile.Touch, {
            BoardScaffold(rememberBoard(layout, {}, scroll = scroll), faces, BoardLook())
        }) {
            advance(900)
            val from = assertNotNull(find("page1"))
            fun tap(vararg dy: Int, dx: Int = 0, cadence: Long = 16) {
                val before = clicks
                touchDown(from)
                for (y in dy) touchMove(from + Offset(dx.toFloat(), y.toFloat()), cadence)
                touchUp(from + Offset(dx.toFloat(), dy.last().toFloat()))
                advance(300)
                assertEquals(0, scroll.value)
                assertEquals(before + 1, clicks)
            }
            tap(-12)
            tap(-1, -2, -12)
            tap(-4, -2, -12)
            tap(-4, -8, -12, dx = 8)
            tap(-4, -8, -12, cadence = 100)
            tap(-2, -4, -6, -8, -10, -12, cadence = 48)
            tap(4, 8, 12)

            // 先停住再稳定挪动，不能套用连续慢拖的规则。
            val before = clicks
            touchDown(from)
            advance(96)
            for (i in 1..12) touchMove(from - Offset(0f, i.toFloat()))
            touchUp(from - Offset(0f, 12f))
            assertEquals(0, scroll.value)
            assertEquals(before + 1, clicks)
        }
    }

    @Test fun externalBarDoesNotStealTheBounceBeforeItReachesTheEdge() {
        var stolen = 0f
        val bar = object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                stolen += available.y.coerceAtLeast(0f)
                return available
            }
        }
        lateinit var head: HeadState
        InputScene.run(InputProfile.Touch, {
            val board = rememberBoard(layout, {})
            head = rememberHead(board.scroll, HeadImage.Solid(Color.Blue))
            BoardScaffold(board, faces, BoardLook(), head = head, scrollModifier = Modifier.nestedScroll(bar),
                headContent = { width -> HeadContent(head, width) { Spacer(Modifier.height(180.dp)) } })
        }) {
            advance(800)
            val from = Offset(180f, 120f)
            touchDown(from)
            repeat(10) { touchMove(from + Offset(0f, 12f * (it + 1))) }
            assertEquals(0f, stolen)
            assertTrue(head.pull > 8f)
            touchUp(from + Offset(0f, 120f))
        }
    }

    @Test fun bottomBounceAndEditingNeverStretchTheHeader() {
        lateinit var head: HeadState
        lateinit var board: BoardState
        InputScene.run(InputProfile.Touch, {
            board = rememberBoard(BoardLayout(), {})
            head = rememberHead(board.scroll, HeadImage.Solid(Color.Blue))
            BoardScaffold(board, faces, BoardLook(), head = head,
                headContent = { width -> HeadContent(head, width) { Spacer(Modifier.height(180.dp)) } })
        }) {
            advance(800)
            fun y() = assertNotNull(head.content).positionInRoot().y
            val top = y()
            val from = Offset(180f, 500f)
            touchDown(from)
            repeat(10) {
                touchMove(from - Offset(0f, 12f * (it + 1)))
                assertEquals(0f, head.pull)
            }
            assertEquals(0, board.scroll.maxValue)
            assertTrue(y() < top - 8f)
            touchUp(from - Offset(0f, 120f))
            advance(900)
            board.startEditing()
            repeat(48) {
                frame()
                assertEquals(0f, head.pull)
            }
            assertTrue(y() > top + 1f)
        }
    }

    @Test fun refreshOwnsIdlePullAndBusyRefreshStillAllowsEdgeStretch() {
        for (busy in listOf(false, true)) {
            lateinit var head: HeadState
            var refreshOffset: () -> Float = { error("missing DropRefresh") }
            var requests = 0
            InputScene.run(InputProfile.Touch, {
                val board = rememberBoard(layout, {})
                head = rememberHead(board.scroll, HeadImage.Solid(Color.Blue))
                BoardScaffold(board, faces, BoardLook(), head = head,
                    pull = { body ->
                        DropRefresh(busy, { requests++ }) {
                            val state = checkNotNull(LocalPull.current)
                            refreshOffset = { state.pull.value }
                            body()
                        }
                    },
                    headContent = { width -> HeadContent(head, width) { Spacer(Modifier.height(180.dp)) } })
            }) {
                advance(1200)
                val initial = refreshOffset()
                if (busy) assertTrue(initial > 0f) else assertEquals(0f, initial)
                val from = Offset(180f, 120f)
                touchDown(from)
                repeat(9) {
                    touchMove(from + Offset(0f, 12f * (it + 1)))
                    assertEquals(assertNotNull(head.content).positionInRoot().y, head.pull, 0.6f)
                }
                assertTrue(head.pull > initial + 8f)
                if (busy) assertEquals(initial, refreshOffset(), 0.6f) else assertEquals(refreshOffset(), head.pull, 0.6f)
                touchUp(from + Offset(0f, 108f))
                advance(1200)
                assertEquals(initial, head.pull, 0.6f)
                assertEquals(0, requests)
            }
        }
    }

    @Test fun aSecondPointerOrEditingKeepsTheOriginalThreshold() {
        val scroll = ScrollState(0)
        lateinit var board: BoardState
        InputScene.run(InputProfile.Touch, {
            board = rememberBoard(layout, {}, scroll = scroll)
            BoardScaffold(board, faces, BoardLook())
        }) {
            advance(900)
            val from = Offset(100f, 550f)
            val other = Offset(240f, 550f)
            fingers(PointerEventType.Press, from to true)
            fingers(PointerEventType.Press, from to true, other to true)
            for (i in 1..3) {
                val step = Offset(0f, 4f * i)
                fingers(PointerEventType.Move, from - step to true, other - step to true)
            }
            assertEquals(0, scroll.value)
            fingers(PointerEventType.Release, from to false, other to false)
            advance(600)
            board.startEditing()
            advance(900)
            val initial = scroll.value
            touchDown(from)
            for (i in 1..3) touchMove(from - Offset(0f, 4f * i))
            assertEquals(initial, scroll.value)
            touchUp(from - Offset(0f, 12f))
        }
    }
}

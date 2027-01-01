package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalViewConfiguration
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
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

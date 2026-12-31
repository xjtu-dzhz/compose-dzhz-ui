package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import javax.swing.SwingUtilities
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 拖动阈值是有意保留的距离。单独记录从按下起算的时间和滚动接管后逐帧的位移。 */
class BoardScrollTimingTest {
    @Test fun scrollStartsWhenTouchSlopIsCrossedThenFollowsEveryMove() = SwingUtilities.invokeAndWait {
        val layout = BoardLayout(List(6) { index ->
            BoardGroup("g$index", "组 $index", tiles = listOf(BoardTile("tile$index", "page$index", 0f, 0f, 4f, 2f)))
        })
        var clicks = 0
        val faces = layout.groups.associate {
            val id = it.tiles.single().faceKey
            id to CardFace(id, SoftIcons.Add.outline, id, colors = CardColors.of(Color.Blue), onClick = { clicks++ })
        }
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
                for (frame in 1..34) {
                    y -= step
                    touchMove(Offset(from.x, y))
                    if (scroll.value > 0 && first == 0) first = frame
                    val expected = (from.y - y - slop).coerceAtLeast(0f).roundToInt()
                    assertEquals(expected, scroll.value, "第 $frame 帧，步长 $step px，触发距离 $slop px")
                }
                assertEquals((slop / step).toInt() + 1, first)
                // 反向拖动时已拥有手势，不应再等一次触摸阈值。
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
}

package io.github.dzhz.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CardMarkRoomTest {
    /** 只有短句的大方块：和右下角图标齐平的行收窄，上面的行照常铺满。 */
    @Test fun plainLinesGoAroundTheCornerMark() {
        val lines = listOf("A", "B", "C", "D").map { CardLine(it.repeat(60)) }
        val face = CardFace("a", SoftIcons.Robot.duo, "Title", colors = CardColors.of(Color.Blue), onClick = {}, lines = lines, art = SoftIcons.Robot)
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.size(170.dp)) {
                val input = TileFaceInput(null, lines, null, false, Color.Black, Color.Black, Color.Gray, Color.Blue, makesRoomForMark = true)
                with(input) { FaceOfShape(CardShape.Large, face, 2f) }
            }
        }) {
            fun right(index: Int) = assertNotNull(findNode(lines[index].text)).boundsInRoot.right
            val mark = cardMarkSize(170.dp, 170.dp).value
            assertEquals(156f, right(0), 1f)
            assertTrue(right(3) <= 170f - mark + 1f, "${right(3)}")
        }
    }

    /** 卡片被拖得极窄、或首帧还没有宽度时，抬头给图标让位不能让出负数。 */
    @Test fun headerSurvivesCardsNarrowerThanTheMark() {
        val lines = listOf(CardLine("One", detail = "1"))
        val face = CardFace("a", SoftIcons.Robot.duo, "Title", colors = CardColors.of(Color.Blue), onClick = {}, lines = lines, art = SoftIcons.Robot)
        for (shape in listOf(CardShape.Large, CardShape.Tower, CardShape.Board)) for (width in listOf(0, 1, 30, 50)) {
            InputScene.run(InputProfile.Touch, {
                Box(Modifier.size(width.dp, 170.dp)) {
                    val input = TileFaceInput(null, lines, null, false, Color.Black, Color.Black, Color.Gray, Color.Blue, makesRoomForMark = true)
                    with(input) { FaceOfShape(shape, face, 2f) }
                }
            }) { frame() }
        }
    }
}

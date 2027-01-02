package io.github.dzhz.ui.board

import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class BoardDeleteGroupTest {
    /** 有卡片的组进了编辑态就能删，不用先点进组名；确认后才真的删。 */
    @Test fun filledGroupIsDeletedFromItsHeaderAfterConfirming() {
        val groups = List(2) { BoardGroup("g$it", "第 $it 组", tiles = listOf(BoardTile("tile$it", "card$it", 0f, 0f, 2f, 1f))) }
        val faces = List(2) {
            CardFace("card$it", SoftIcons.Card.duo, "card$it", colors = CardColors.of(Color.Blue), onClick = {}, art = SoftIcons.Card)
        }.associateBy { it.key }
        lateinit var board: BoardState
        InputScene.run(InputProfile.Touch, {
            DzhzTheme(dark = false, inputProfile = InputProfile.Touch) {
                board = rememberBoard(BoardLayout(groups), {})
                BoardScaffold(board, faces, BoardLook())
            }
        }) {
            fun tap(label: String) {
                val at = assertNotNull(find(label), label)
                touchDown(at)
                touchUp(at)
                advance(600)
            }
            advance(400)
            board.startEditing()
            advance(900)
            tap("删除这一组")
            assertEquals(listOf("g0", "g1"), board.layout.groups.map { it.id })
            tap("删除")
            assertEquals(listOf("g1"), board.layout.groups.map { it.id })
        }
    }
}

package io.github.dzhz.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerType
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardMouseDragTest {
    /** 常规态按住快速拖走：够算拖动的那一下已经滑出这张卡，拿起的仍是按下的那一张。 */
    @Test fun fastDragPicksUpTheCardUnderThePress() {
        // 第一下分别落在两张卡之间的缝里、落在旁边那张卡上
        for (firstStep in listOf(8f, 30f)) {
            val layout = BoardLayout(listOf(BoardGroup("g", "组", tiles = List(2) { BoardTile("t$it", "c$it", it.toFloat(), 0f, 1f, 1f) })))
            val faces = List(2) { CardFace("c$it", SoftIcons.Card.duo, "c$it", colors = CardColors.of(Color.Blue), onClick = {}) }.associateBy { it.key }
            lateinit var board: BoardState
            val saved = mutableListOf<BoardLayout>()
            InputScene.run(InputProfile.Pointer, {
                DzhzTheme(dark = false, inputProfile = InputProfile.Pointer) {
                    board = rememberBoard(layout, { saved += it })
                    BoardScaffold(board, faces, BoardLook())
                }
            }) {
                advance(1000)
                val session = board.session
                val box = checkNotNull(session.rootCoords).localBoundingBoxOf(checkNotNull(session.tileCoords["t0"]), clipBounds = false)
                val from = Offset(box.right - 4f, box.center.y)
                drag(from, from + Offset(firstStep * 10f, 0f), PointerType.Mouse)
                // 拿对了才会换位：拿成旁边那张往右拖，顺序不变
                assertEquals(listOf("t1", "t0"), saved.lastOrNull()?.groups?.single()?.tiles?.map { it.id }, "first step $firstStep")
            }
        }
    }

    /** 抓住右下角一下拖到位就松手：尺寸按手指走过的全程算，不丢掉起手那一段。 */
    @Test fun fastResizeCountsTheWholeDistance() {
        for (type in listOf(PointerType.Mouse, PointerType.Touch)) {
            val layout = BoardLayout(listOf(BoardGroup("g", "组", tiles = listOf(BoardTile("t", "c", 0f, 0f, 1f, 1f)))))
            val faces = mapOf("c" to CardFace("c", SoftIcons.Card.duo, "c", colors = CardColors.of(Color.Blue), onClick = {}))
            lateinit var board: BoardState
            InputScene.run(InputProfile.Pointer, {
                DzhzTheme(dark = false, inputProfile = InputProfile.Pointer) {
                    board = rememberBoard(layout, {})
                    BoardScaffold(board, faces, BoardLook())
                }
            }) {
                advance(600)
                board.startEditing()
                advance(900)
                val session = board.session
                session.refreshBoardFromCoordinates()
                val box = checkNotNull(session.rootCoords).localBoundingBoxOf(checkNotNull(session.tileCoords["t"]), clipBounds = false)
                val from = Offset(box.right - 6f, box.bottom - 6f)
                flick(from, from + Offset(box.width, 0f), type)
                assertEquals(2f, board.layout.tile("t")?.w, "$type")
            }
        }
    }

    /** 按住停一会儿再慢慢拖：停过了长按时长，卡片自己的长按不能把后面的移动占走。 */
    @Test fun cardFollowsAfterAPause() {
        for (editing in listOf(false, true)) for (step in listOf(1f, 3f)) twoCards(editing) { board, clicks, _ ->
            val from = center(board, "t0")
            hover(from)
            mouseDown(from)
            advance(700)
            var at = from
            repeat((90 / step).toInt()) { at += Offset(step, 0f); mouseMove(at) }
            assertEquals("t0", board.session.tileId, "editing=$editing step=$step")
            mouseUp(at)
            advance(800)
            assertEquals(listOf("t1", "t0"), board.layout.groups.first().tiles.map { it.id }, "editing=$editing step=$step")
            assertEquals(0, clicks())
        }
    }

    /** 按住很久又原地松开：不算点击，也不算摆过。 */
    @Test fun holdingStillNeitherOpensNorSaves() = twoCards(editing = false) { board, clicks, saves ->
        val at = center(board, "t0")
        hover(at)
        mouseDown(at)
        advance(900)
        mouseUp(at)
        advance(800)
        assertEquals(0, clicks())
        assertEquals(0, saves())
        assertEquals(null, board.session.tileId)
        // 之后照常能点
        click(at)
        assertEquals(1, clicks())
    }

    @Test fun groupFollowsAfterAPause() = twoCards(editing = true) { board, _, _ ->
        val from = center(board, "t0") - Offset(0f, 64f)
        mouseDown(from)
        advance(700)
        var at = from
        repeat(100) { at += Offset(0f, 3f); mouseMove(at) }
        mouseUp(at)
        advance(900)
        assertEquals(listOf("g2", "g"), board.layout.groups.map { it.id })
    }

    /** 在能点的明细上按住很久再松开：拿起过就不是点击，不打开那一条。 */
    @Test fun holdingALinkedLineDoesNotOpenIt() {
        val opened = mutableListOf<String>()
        val line = CardLine("明细", link = "link", detail = "1")
        val face = CardFace("c", SoftIcons.Card.duo, "卡", colors = CardColors.of(Color.Blue), onClick = {}, lines = listOf(line), onLink = { opened += it })
        InputScene.run(InputProfile.Pointer, {
            DzhzTheme(dark = false, inputProfile = InputProfile.Pointer) {
                BoardScaffold(rememberBoard(BoardLayout(listOf(BoardGroup("g", tiles = listOf(BoardTile("t", "c", 0f, 0f, 2f, 2f))))), {}), mapOf("c" to face), BoardLook())
            }
        }) {
            advance(1000)
            val at = checkNotNull(findNode("明细")).boundsInRoot.center
            mouseDown(at)
            advance(900)
            mouseUp(at)
            advance(800)
            assertEquals(emptyList(), opened)
            click(at)
            assertEquals(listOf("link"), opened)
        }
    }

    private fun InputScene.center(board: BoardState, id: String): Offset {
        board.session.refreshBoardFromCoordinates()
        return checkNotNull(board.session.rootCoords).localBoundingBoxOf(checkNotNull(board.session.tileCoords[id]), clipBounds = false).center
    }

    private fun twoCards(editing: Boolean, block: InputScene.(BoardState, clicks: () -> Int, saves: () -> Int) -> Unit) {
        val groups = listOf(
            BoardGroup("g", "一组", tiles = List(2) { BoardTile("t$it", "c$it", it.toFloat(), 0f, 1f, 1f) }),
            BoardGroup("g2", "二组", tiles = listOf(BoardTile("t2", "c0", 0f, 0f, 1f, 1f))),
        )
        var clicks = 0
        var saves = 0
        val faces = List(2) { CardFace("c$it", SoftIcons.Card.duo, "c$it", colors = CardColors.of(Color.Blue), onClick = { clicks++ }) }.associateBy { it.key }
        lateinit var board: BoardState
        InputScene.run(InputProfile.Pointer, {
            DzhzTheme(dark = false, inputProfile = InputProfile.Pointer) {
                var layout by remember { mutableStateOf(BoardLayout(groups)) }
                board = rememberBoard(layout, { layout = it; saves++ })
                BoardScaffold(board, faces, BoardLook())
            }
        }) {
            advance(1000)
            if (editing) { board.startEditing(); advance(900) }
            block(board, { clicks }, { saves })
        }
    }
}

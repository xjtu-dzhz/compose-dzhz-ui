package io.github.dzhz.ui.board

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.BoardWords
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.UiWords
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.rememberHead
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTileUpdateTest {
    @Test fun wideCardSwitchesBetweenBodyAndFigureAsStatsChange() {
        val look = BoardLook()
        val face = mutableStateOf(CardFace(
            "key", SoftIcons.Add.outline, "提醒", colors = CardColors.of(Color.Blue), onClick = {},
            stat = "今天没有安排", sentence = true, statDetail = "未读消息",
        ))
        InputScene.run(InputProfile.Touch, {
            BoardCard(face.value, 2f, 1f, look, modifier = Modifier.size(192.dp, 96.dp))
        }) {
            assertNotNull(find("今天没有安排"))
            assertNull(find("未读消息"))
            face.value = face.value.copy(stat = "42", sentence = false)
            advance(350)
            assertNotNull(find("42"))
            assertNotNull(find("未读消息"))
            face.value = face.value.copy(stat = "这是一条很长的消息")
            advance(350)
            assertNotNull(find("这是一条很长的消息"))
            assertNull(find("未读消息"))
        }
    }

    @Test fun headAndHandlerUpdatesSkipBadgesButKeepInkAndRemovalCurrent() {
        val layout = BoardLayout(List(2) { i ->
            BoardGroup("group$i", tiles = listOf(BoardTile("tile$i", "card$i", 0f, 0f, 2f, 2f)))
        })
        val look = BoardLook()
        val faces = mutableStateOf(layout.groups.associate { group ->
            val key = group.tiles.single().faceKey
            key to CardFace(key, SoftIcons.Add.outline, key, colors = CardColors.of(Color.Blue), onClick = {})
        })
        val revision = mutableIntStateOf(0)
        val headColor = mutableStateOf(Color.Black)
        val ink = mutableMapOf<String, Color?>()
        val removed = mutableListOf<String>()
        val labels = mutableListOf<String>()
        val words = UiWords(board = BoardWords(remove = { labels += it; "移除$it" }))
        lateinit var board: BoardState
        InputScene.run(InputProfile.Touch, {
            val version = revision.intValue
            CompositionLocalProvider(LocalUiWords provides words) {
                board = rememberBoard(layout, {})
                val head = rememberHead(board.scroll, HeadImage.Solid(headColor.value))
                BoardScaffold(
                    board, faces.value, look, head = head,
                    overlay = { face, _, _, _ ->
                        val color = LocalHeadOverlap.current?.ink
                        SideEffect { ink[face.key] = color }
                    },
                    onLastTile = { removed += "$version/${it.title}" },
                )
            }
        }) {
            assertTrue(labels.containsAll(listOf("card0", "card1")))
            assertEquals(mapOf("card0" to Color.White, "card1" to null), ink)
            labels.clear()
            headColor.value = Color.White
            advance(80)
            assertEquals(mapOf("card0" to Color.Black, "card1" to null), ink)
            assertTrue(labels.isEmpty(), "头图换色，不该重新组合移除角标：$labels")

            revision.intValue++
            advance(80)
            assertTrue(labels.isEmpty(), "只换回调，不该重新组合每张卡的移除角标：$labels")

            board.startEditing()
            advance(900)
            val updated = faces.value.getValue("card1").copy(title = "新卡面")
            faces.value = faces.value + (updated.key to updated)
            advance(80)
            revision.intValue++
            advance(80)
            val badge = assertNotNull(find("移除新卡面"))
            touchDown(badge)
            touchUp(badge)
            advance(100)
            assertEquals(listOf("2/新卡面"), removed)
        }
    }
}

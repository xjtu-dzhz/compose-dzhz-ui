package io.github.dzhz.ui.board

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.BoardWords
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.UiWords
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.effect.PrivacyVeilPrefs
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
    @Test fun solidCardIgnoresHeadInkChangesButKeepsItsContentAndActionCurrent() {
        val layout = BoardLayout(listOf(BoardGroup("g", tiles = listOf(BoardTile("a", "a", 0f, 0f, 2f, 1f)))))
        val look = BoardLook()
        val headColor = mutableStateOf(Color.Black)
        val opened = mutableListOf<String>()
        // 排版前要检查状态是否和明细重复。记录实际读取，避免仅用截图判断卡面有没有重组。
        var reads = 0
        val lines = object : AbstractList<CardLine>() {
            override val size = 1
            override fun get(index: Int): CardLine {
                reads++
                return CardLine("本周")
            }
        }
        val original = CardFace("a", SoftIcons.Add.outline, "课程", colors = CardColors.of(Color.Blue),
            onClick = { opened += "旧" }, stat = "3 门课", lines = lines)
        val faces = mutableStateOf(mapOf("a" to original))
        InputScene.run(InputProfile.Touch, {
            val board = rememberBoard(layout, {})
            val head = rememberHead(board.scroll, HeadImage.Solid(headColor.value))
            BoardScaffold(board, faces.value, look, head = head)
        }) {
            advance(600)
            assertNotNull(find("3 门课"))
            assertTrue(reads > 0)
            reads = 0
            headColor.value = Color.White
            advance(100)
            assertEquals(0, reads, "只换头图字色，不应重新读取实色卡片明细")
            faces.value = mapOf("a" to original.copy(stat = "2 门课", onClick = { opened += "新" }))
            advance(350)
            assertNull(find("3 门课"))
            val current = assertNotNull(find("2 门课"))
            touchDown(current)
            touchUp(current)
            advance(100)
            assertEquals(listOf("新"), opened)
        }
    }

    /** 余额卡片：打开开关后数字、说明、明细都遮住；点遮住的地方整张揭开、不打开，数字刷新后不再盖上；点别处照常打开。 */
    @Test fun veiledCardRevealsOnTapAndStillOpensElsewhere() {
        val kind = PrivacyKind("board-amounts")
        val veil = CardVeil(kind, "余额")
        val recent = CardVeil(kind, "最近消费")
        var opened = 0
        val face = CardFace(
            "a", SoftIcons.Add.outline, "校园卡", colors = CardColors.of(Color.Blue), onClick = { opened++ },
            stat = "¥32.10", statDetail = "最近 食堂 -8.50", lines = listOf(CardLine("超市 -4.00", veil = recent)),
            statVeil = veil, detailVeil = recent,
        )
        val amounts = listOf("¥32.10", "最近 食堂 -8.50", "超市 -4.00")
        val faces = mutableStateOf(mapOf("a" to face))
        val layout = BoardLayout(listOf(BoardGroup("g", tiles = listOf(BoardTile("a", "a", 0f, 0f, 2f, 2f)))))
        PrivacyVeilPrefs.setHides(kind, true)
        try {
            InputScene.run(InputProfile.Touch, {
                BoardScaffold(rememberBoard(layout, {}), faces.value, BoardLook())
            }) {
                advance(600)
                for (text in amounts) assertNull(find(text), text)
                // 语义并进了整张卡，按版式取大字和标题的位置
                val card = assertNotNull(findNode("余额，已隐藏")).boundsInRoot
                val stat = card.topLeft + Offset(24f, 54f)
                touchDown(stat); touchUp(stat); advance(800)
                for (text in amounts) assertNotNull(find(text), text)
                assertEquals(0, opened)

                faces.value = mapOf("a" to face.copy(stat = "¥30.10"))
                advance(600)
                assertNotNull(find("¥30.10"))

                val title = card.topLeft + Offset(24f, 22f)
                touchDown(title); touchUp(title); advance(100)
                assertEquals(1, opened)
            }
        } finally {
            PrivacyVeilPrefs.setHides(kind, false)
        }
    }

    /** 大字由普通文字换成金额：整段过渡里每一帧都找不到金额，六种用大字的形态都一样。卡片开头有没有要遮的明细都要成立。 */
    @Test fun amountNeverShowsWhileTheCardFadesToIt() {
        val kind = PrivacyKind("board-fading")
        val veil = CardVeil(kind, "余额")
        PrivacyVeilPrefs.setHides(kind, true)
        try {
            for ((w, h) in listOf(1f to 2f, 2f to 2f, 3f to 1f, 3f to 2f, 2f to 3f, 3f to 3f)) for (veiledLines in listOf(true, false)) {
                val waiting = CardFace(
                    "a", SoftIcons.Add.outline, "校园卡", colors = CardColors.of(Color.Blue), onClick = {}, stat = "查询中",
                    lines = if (veiledLines) listOf(CardLine("超市", veil = veil)) else emptyList(),
                )
                val face = mutableStateOf(waiting)
                InputScene.run(InputProfile.Touch, {
                    BoardCard(face.value, w, h, BoardLook(), modifier = Modifier.size((w * 110).dp, (h * 110).dp))
                }) {
                    advance(600)
                    assertNotNull(find("查询中"), "$w×$h")
                    face.value = waiting.copy(stat = "¥32.10", statVeil = veil)
                    repeat(30) {
                        frame()
                        assertNull(find("¥32.10"), "$w×$h 第 $it 帧")
                    }
                    assertNotNull(find("余额，已隐藏"), "$w×$h")
                }
            }
        } finally {
            PrivacyVeilPrefs.setHides(kind, false)
        }
    }

    /** 没有数据的卡片拿到余额时仍是淡入淡出：过渡中途，新旧两层都在。 */
    @Test fun gainingAVeiledStatStillCrossfades() {
        val veil = CardVeil(PrivacyKind("board-gained"), "余额")
        val empty = CardFace("a", SoftIcons.Add.outline, "校园卡", subtitle = "余额与账单", colors = CardColors.of(Color.Blue), onClick = {})
        val face = mutableStateOf(empty)
        InputScene.run(InputProfile.Touch, {
            BoardCard(face.value, 2f, 1f, BoardLook(), modifier = Modifier.size(220.dp, 110.dp))
        }) {
            advance(600)
            assertNotNull(find("余额与账单"))
            face.value = empty.copy(stat = "¥32.10", statVeil = veil)
            repeat(4) { frame() }
            assertNotNull(find("余额与账单"), "旧内容应当还在淡出")
            assertNotNull(find("¥32.10"))
            advance(600)
            assertNull(find("余额与账单"))
        }
    }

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

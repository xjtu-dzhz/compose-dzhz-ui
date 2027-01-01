package io.github.dzhz.ui.board

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.platform.BitmapLruCache
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class BoardMarkTest {
    @Test fun laterGroupsReuseOnlyMatchingMarksAndKeepSeparateTouchTargets() {
        val groups = List(3) { i ->
            BoardGroup("g$i", tiles = listOf(BoardTile("tile$i", "card$i", 0f, 0f, 2f, 2f)))
        }
        val faces = List(3) { i ->
            CardFace("card$i", SoftIcons.Add.outline, "card$i", colors = CardColors.of(if (i == 2) Color.Red else Color.Blue), onClick = {})
        }.associateBy { it.key }
        val layout = mutableStateOf(BoardLayout(groups.take(1)))
        val look = mutableStateOf(BoardLook(16.dp))
        val dark = mutableStateOf(false)
        val density = mutableFloatStateOf(1f)
        val removed = mutableListOf<String>()
        val grips = mutableMapOf<String, String>()
        lateinit var cache: BitmapLruCache
        lateinit var remove: String
        lateinit var board: BoardState
        InputScene.run(InputProfile.Touch, {
            DzhzTheme(dark = dark.value, inputProfile = InputProfile.Touch) {
                CompositionLocalProvider(LocalDensity provides Density(density.floatValue)) {
                    board = rememberBoard(layout.value, {})
                    BoardScaffold(
                        board, faces, look.value,
                        overlay = { face, radius, _, _ ->
                            val marks = checkNotNull(LocalBoardMarks.current)
                            val badge = removeMarkKey(LayerColors.card, DzhzTheme.colors.muted)
                            val grip = gripMarkKey(face.colors.label(LocalIsDarkTheme.current), radius)
                            SideEffect { cache = marks; remove = badge; grips[face.key] = grip }
                        },
                        onLastTile = { removed += it.key },
                    )
                }
            }
        }) {
            fun badge() = assertNotNull(cache[remove])
            fun grip(id: Int) = assertNotNull(cache[grips.getValue("card$id")])
            // 还没进编辑态，图已就绪。新组加入不替换已有的同款图。
            val firstBadge = badge()
            val firstGrip = grip(0)
            layout.value = BoardLayout(groups)
            advance(100)
            assertSame(firstBadge, badge())
            assertSame(firstGrip, grip(1))
            assertNotSame(firstGrip, grip(2))

            look.value = BoardLook(24.dp)
            advance(80)
            val roundGrip = grip(1)
            assertNotSame(firstGrip, roundGrip)
            assertSame(firstBadge, badge())
            dark.value = true
            advance(400)
            assertNotSame(firstBadge, badge())
            assertNotSame(roundGrip, grip(1))
            density.floatValue = 2f
            advance(80)
            assertEquals(firstBadge.width * 2, badge().width)
            assertEquals(firstGrip.width * 2, grip(0).width)
            density.floatValue = 1f
            advance(80)
            board.startEditing()
            advance(900)
            for (id in 0..1) {
                val at = assertNotNull(find("移除card$id"))
                touchDown(at)
                touchUp(at)
                advance(100)
            }
            assertEquals(listOf("card0", "card1"), removed)
        }
    }
}

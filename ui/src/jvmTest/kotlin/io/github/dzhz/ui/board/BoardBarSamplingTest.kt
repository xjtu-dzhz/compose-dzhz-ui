package io.github.dzhz.ui.board

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.glass.GlassBarBackdrop
import io.github.dzhz.ui.glass.GlassPageBackdrop
import io.github.dzhz.ui.glass.LocalGlassBarBackdrop
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardBarSamplingTest {
    @Test fun visibilityOnlySwitchesSamplingAndDraggingStillFallsBackUntilLanding() {
        val visible = mutableStateOf(true)
        val changes = mutableListOf<Boolean>()
        var recordings = 0
        val source = object : GlassPageBackdrop {
            override fun recordInto(modifier: Modifier): Modifier {
                recordings++
                return modifier
            }
        }
        val bar = object : GlassBarBackdrop {
            override fun recordInto(modifier: Modifier) = modifier
            override fun asPageBackdrop() = null
            override fun samplePage(page: GlassPageBackdrop) { if (page === source) changes += true }
            override fun stopSamplingPage(page: GlassPageBackdrop) { if (page === source) changes += false }
        }
        val tile = BoardTile("group/a", "a", 0f, 0f, 2f, 1f)
        val layout = BoardLayout(listOf(BoardGroup("group", tiles = listOf(tile))))
        val face = CardFace("a", SoftIcons.Add.outline, "A", colors = CardColors.of(Color.Blue), onClick = {})
        val signal = PageSignal { visible.value }
        lateinit var board: BoardState
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalPageVisible provides signal, LocalGlassBarBackdrop provides bar) {
                board = rememberBoard(layout, {})
                BoardScaffold(board, mapOf("a" to face), rememberBoardLook(false, false, false), page = source)
            }
        }) {
            val attached = recordings
            assertTrue(attached > 0)
            assertEquals(listOf(true), changes)
            visible.value = false
            advance(48)
            assertEquals(listOf(true, false), changes)
            visible.value = true
            advance(48)
            assertEquals(listOf(true, false, true), changes)
            assertEquals(attached, recordings, "切换可见性不应重新挂接整页正文采样源")

            changes.clear()
            board.session.beginTile(layout, listOf("group"), tile, "group", Offset.Zero, Offset.Zero)
            advance(48)
            assertEquals(listOf(false), changes)
            board.ghostSettling = true
            board.session.finish()
            advance(48)
            assertEquals(listOf(false), changes)
            board.ghostSettling = false
            advance(48)
            assertEquals(listOf(false, true), changes)
        }
        assertEquals(listOf(false, true, false), changes)
    }
}

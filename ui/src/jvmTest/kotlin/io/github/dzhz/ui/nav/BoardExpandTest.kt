package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.board.BoardGroup
import io.github.dzhz.ui.board.BoardLayout
import io.github.dzhz.ui.board.BoardLook
import io.github.dzhz.ui.board.BoardScaffold
import io.github.dzhz.ui.board.BoardTile
import io.github.dzhz.ui.board.CardColors
import io.github.dzhz.ui.board.CardFace
import io.github.dzhz.ui.board.rememberBoard
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

private val LeftTile = Offset(100f, 90f)
private val RightTile = Offset(300f, 90f)

class BoardExpandTest {
    private val stack = navBackStackOf(TestPage.Main)
    private var detailClicks = 0

    @AfterTest fun reset() = ExpandOrigins.clear()

    private fun board(w: Float, h: Float, test: InputScene.() -> Unit) {
        val page = TestPage.Library
        val tile = BoardTile("tile", page.id, 0f, 0f, w, h)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, "图书馆", colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook(),
                        // 红色只在原卡上，叠加层接手后就消失。
                        overlay = { _, _, _, _ -> Box(Modifier.fillMaxSize().background(Color.Red)) })
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green).clickable { detailClicks++ })
                }
            }
        }) { advance(900); test() }
    }

    private fun InputScene.tileHeight(): Int {
        val pixels = framePixels()
        return (0 until 800).count { y ->
            val i = (400 * y + 100) * 4
            (pixels[i + 2].toInt() and 255) > 160 && (pixels[i + 1].toInt() and 255) < 60
        }
    }

    @Test fun pressedTileDoesNotGrowBackBeforeHandoff() = board(2f, 2f) {
        val rest = tileHeight()
        val at = Offset(100f, 90f)
        touchDown(at)
        // touchDown、frame、height 内的 framePixels 分别推进 16 ms。
        frame()
        assertTrue(tileHeight() in 1 until rest, "按下后应尽早出现可见反馈")
        advance(192)
        val pressed = tileHeight()
        assertTrue(pressed in 1..rest - 3, "原高 $rest，按下 $pressed")
        touchUp(at)
        val heights = List(6) { tileHeight() }.takeWhile { it > 0 }
        assertTrue(heights.isNotEmpty() && heights.all { abs(it - pressed) <= 1 }, "松手 $pressed，交接 $heights")
        advance(900)
        stack.removeAt(stack.lastIndex)
        advance(1300)
        assertEquals(rest, tileHeight())
    }

    @Test fun backBeforeTheFirstOpeningFrameKeepsThePressedTile() = board(2f, 2f) {
        val at = Offset(100f, 90f)
        touchDown(at)
        advance(96)
        val pressed = tileHeight()
        assertTrue(pressed > 0)
        touchUp(at)
        frame() // 松手后两帧，已压栈，但还没上报展开。
        assertEquals(TestPage.Library, stack.last())
        assertEquals(null, ExpandOrigins.contentTransition.value)
        stack.removeAt(stack.lastIndex)

        // 红色只在原卡上。详情闪到全屏时高度为零，提前放开按压时则会先变回原高。
        val heights = List(4) { tileHeight() }
        assertTrue(heights.all { abs(it - pressed) <= 1 }, "按下 $pressed，立即返回 $heights")
        advance(900)
        assertEquals(null, ExpandOrigins.contentTransition.value)
        assertEquals(TestPage.Main, stack.last())
    }

    @Test fun smallTileOpensWithoutAJumpAndReturnsAtTheSamePace() = board(1f, 1f) {
        val at = Offset(50f, 50f)
        touchDown(at)
        advance(96)
        touchUp(at)

        fun measure(popping: Boolean): Int {
            var firstHeight = 0f
            var moved = false
            var reached = -1
            repeat(42) { frameIndex ->
                val t = ExpandOrigins.contentTransition.value
                if (t != null && t.overlayReady && !t.ending) {
                    assertEquals(popping, t.popping)
                    if (firstHeight == 0f) firstHeight = t.window.height
                    if (!popping && !moved && t.window.height > firstHeight) {
                        assertTrue(t.window.height <= firstHeight * 1.2f, "起步 $firstHeight → ${t.window.height}")
                        moved = true
                    }
                    val progress = if (popping) 1f - t.grown else t.grown
                    if (progress >= 0.95f && reached < 0) reached = frameIndex * 16
                }
                frame()
            }
            if (!popping) assertTrue(moved)
            assertTrue(reached in 200..336, "返回=$popping，95% 耗时 $reached ms")
            assertEquals(null, ExpandOrigins.contentTransition.value)
            return reached
        }

        val open = measure(false)
        stack.removeAt(stack.lastIndex)
        val close = measure(true)
        assertTrue(abs(open - close) <= 32, "打开 $open ms，返回 $close ms")
    }

    @Test fun visibleArrivalInputAndOverlayReleaseAreSeparateMilestones() = board(2f, 2f) {
        val source = Offset(100f, 90f)
        val center = Offset(200f, 400f)
        touchDown(source)
        advance(96)
        touchUp(source)
        var visible = -1
        var clickable = -1
        var cleared = -1
        var appeared = false
        for (sample in 0..21) {
            val t = ExpandOrigins.contentTransition.value
            val now = sample * 32
            if (t != null) {
                appeared = true
                if (visible < 0 && t.grown >= 0.95f) visible = now
            } else if (appeared && cleared < 0) cleared = now
            if (visible >= 0 && clickable < 0) {
                touchDown(center)
                touchUp(center)
                if (detailClicks > 0) clickable = now
            } else {
                frame()
                frame()
            }
        }
        println("卡片展开 95% $visible ms，首次可点击 $clickable ms，移除叠加层 $cleared ms")
        assertTrue(visible in 1..352)
        assertTrue(clickable in visible..576)
        assertTrue(cleared in visible..576)
        assertEquals(1, detailClicks)
        assertEquals(2, stack.size)
    }

    @Test fun slowFramesDoNotLeaveALargeJumpAtTheEndOfOpening() = board(1f, 1f) {
        val at = Offset(50f, 50f)
        touchDown(at)
        advance(96)
        touchUp(at)
        var lastHeight = 0f
        var lastStep = 0f
        repeat(20) {
            frame(64)
            val t = ExpandOrigins.contentTransition.value
            if (t != null && t.overlayReady && !t.ending && !t.endRequested) {
                lastStep = t.window.height - lastHeight
                lastHeight = t.window.height
            }
        }
        assertEquals(null, ExpandOrigins.contentTransition.value)
        // 64 ms 一帧时，最后一段不应比前一步还大，也不应突然补齐超过一成屏高。
        assertTrue(800f - lastHeight <= lastStep && lastHeight >= 800f * 0.90f, "切到全屏前最后一帧高度 $lastHeight")
    }

    @Test fun reversingAtQuarterHalfAndThreeQuartersReturnsToOneRoot() = board(2f, 2f) {
        val at = Offset(100f, 90f)
        for (progress in listOf(0.25f, 0.5f, 0.75f)) {
            touchDown(at)
            advance(96)
            touchUp(at)
            var frames = 0
            while ((ExpandOrigins.contentTransition.value?.grown ?: 0f) < progress && frames++ < 24) frame()
            val opening = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(opening.grown >= progress)
            assertEquals(2, stack.size)
            stack.removeAt(stack.lastIndex)
            var returning = false
            repeat(48) {
                frame()
                val current = ExpandOrigins.contentTransition.value
                if (current != null) {
                    assertTrue(current.motion === opening.motion)
                    if (current.popping) returning = true
                }
            }
            assertTrue(returning)
            assertEquals(1, stack.size)
            assertEquals(TestPage.Main, stack.last())
            assertEquals(null, ExpandOrigins.contentTransition.value)
        }
    }

    @Test fun reversingDoesNotRestartTheOverlayClock() = board(2f, 2f) {
        val at = Offset(100f, 90f)
        touchDown(at); advance(96); touchUp(at)
        repeat(8) { frame() }
        val opening = assertNotNull(ExpandOrigins.contentTransition.value)
        assertTrue(opening.overlayReady && !opening.popping)
        stack.removeAt(stack.lastIndex)
        var reversed = false
        var previous = opening.window
        repeat(8) {
            frame()
            val live = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(live.motion === opening.motion)
            assertTrue(live.window != previous, "换向后第 ${it + 1} 帧停在 $previous")
            if (live.popping) reversed = true
            previous = live.window
        }
        assertTrue(reversed)
    }

    /** 左右两张方卡，打开左边那张，等停稳后返回。 */
    private fun returningFromLeft(test: InputScene.(opens: List<TestPage>) -> Unit) {
        val opens = mutableListOf<TestPage>()
        fun face(page: TestPage) = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            opens += page
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        val pages = listOf(TestPage.Library, TestPage.Settings)
        val tiles = pages.mapIndexed { i, page -> BoardTile("tile$i", page.id, i * 2f, 0f, 2f, 2f) }
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = tiles)))
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    BoardScaffold(rememberBoard(layout, {}), pages.associate { it.id to face(it) }, BoardLook())
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green).clickable { detailClicks++ })
                }
                page<TestPage.Settings>(expand(TestPage.Settings::class)) { Box(Modifier.fillMaxSize().background(Color.Yellow)) }
            }
        }) {
            advance(900)
            tap(LeftTile)
            advance(1000)
            assertEquals(listOf<TestPage>(TestPage.Library), opens)
            stack.removeAt(stack.lastIndex)
            test(opens)
        }
    }

    private fun InputScene.tap(at: Offset) { touchDown(at); touchUp(at) }

    private fun InputScene.returnUntil(reached: (ExpandOrigins.ContentTransition) -> Boolean): ExpandOrigins.ContentTransition {
        repeat(40) {
            frame()
            val live = ExpandOrigins.contentTransition.value
            if (live != null && live.returningToCard && !live.ending && reached(live)) return live
        }
        error("返回途中没有走到要点的那一刻")
    }

    private fun InputScene.opensAndSettles(page: TestPage, opens: List<TestPage>) {
        assertEquals(listOf(TestPage.Library, page), opens)
        advance(1000)
        assertEquals(listOf<Any>(TestPage.Main, page), stack.toList())
        assertEquals(null, ExpandOrigins.contentTransition.value)
    }

    @Test fun neighbourOpensWhileTheReturningCardIsLanding() = returningFromLeft { opens ->
        val returning = returnUntil { it.away < 1f }
        touchDown(RightTile)
        assertTrue(ExpandOrigins.contentTransition.value === returning && !returning.ending, "应在上一张卡停稳之前点")
        touchUp(RightTile)
        opensAndSettles(TestPage.Settings, opens)
    }

    @Test fun theSameCardReopensWhileItIsLanding() = returningFromLeft { opens ->
        val returning = returnUntil { it.away < 1f && CardZoom.pageAlpha(it.grown, popping = true) == 0f }
        assertTrue(returning.progress > 0.05f, "应在导航时钟走完、退场页撤掉之前点，实际 ${returning.progress}")
        tap(LeftTile)
        opensAndSettles(TestPage.Library, opens)
        // 重新打开的页要能看见、能点
        val before = detailClicks
        tap(Offset(200f, 400f))
        assertEquals(before + 1, detailClicks)
    }

    @Test fun aTapEarlyInTheReturnDoesNotReachTheBoard() = returningFromLeft { opens ->
        val returning = returnUntil { it.window.right < 290f }
        assertTrue(returning.away >= 1f)
        tap(RightTile)
        advance(1000)
        assertEquals(listOf<TestPage>(TestPage.Library), opens)
        assertEquals(1, stack.size)
    }

    @Test fun wideTileCrossfadesOnReturnToTheLiveBoard() = board(4f, 1f) {
        val at = Offset(200f, 50f)
        touchDown(at); touchUp(at)
        advance(1000)
        assertEquals(2, stack.size)
        stack.removeAt(stack.lastIndex)
        var previous = 0f
        var blended = 0
        repeat(45) {
            frame()
            val t = ExpandOrigins.contentTransition.value ?: return@repeat
            if (!t.popping) return@repeat
            assertNotNull(t.origin.source)
            val alpha = CardZoom.veilAlpha(t.grown, popping = true)
            assertTrue(abs(alpha - previous) < 0.65f, "卡面突变 $previous → $alpha，窗口 ${t.window}")
            if (alpha in 0.01f..0.99f) blended++
            previous = alpha
        }
        assertTrue(blended >= 2)
        assertEquals(1f, previous)
    }
}

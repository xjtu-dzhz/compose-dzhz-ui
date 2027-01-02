package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    private fun board(w: Float, h: Float, detail: (@Composable () -> Unit)? = null, test: InputScene.() -> Unit) {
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
                    if (detail != null) detail()
                    else Box(Modifier.fillMaxSize().background(Color.Green).clickable { detailClicks++ })
                }
            }
        }) { advance(900); test() }
    }

    @Test fun titleApproachesItsFinalBaselineInFractionalPixels() = board(2f, 2f, detail = {
        Box(Modifier.fillMaxSize().background(Color.White)) {
            BasicText("Book", Modifier.padding(start = 24.dp, top = 40.dp), style = TextStyle(color = Color.Black, fontSize = 22.sp))
        }
    }) {
        // 读实际字形的墨色重心。只看窗口坐标会漏掉 Skia 独立取整每行字的情况。
        fun baseline(pixels: ByteArray): Float {
            var mass = 0L
            var moment = 0L
            for (y in 24..96) for (x in 12..180) {
                val ink = 255 - (pixels[(y * 400 + x) * 4].toInt() and 255)
                mass += ink
                moment += ink * y
            }
            assertTrue(mass > 0)
            return moment.toFloat() / mass
        }
        val source = Offset(100f, 90f)
        touchDown(source)
        advance(96)
        touchUp(source)
        val trace = mutableListOf<Float>()
        repeat(36) {
            val pixels = framePixels()
            val page = ExpandOrigins.contentTransition.value
            if (page != null && page.window.height >= 784f) trace += baseline(pixels)
        }
        val rest = baseline(framePixels())
        assertTrue(trace.any { it - rest in 0.02f..0.9f }, "没有亚像素位移 $trace → $rest")
        assertTrue(trace.zipWithNext().all { (a, b) -> b <= a + 0.01f }, "基线折返 $trace")
        assertEquals(rest, trace.last())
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

    @Test fun aPressAcrossLandingNeverReachesThePageButTheNextTapDoes() = board(2f, 2f) {
        val center = Offset(200f, 400f)
        repeat(2) { round ->
            touchDown(LeftTile)
            advance(96)
            touchUp(LeftTile)
            advance(240)
            val live = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(!live.openingAtRest)
            touchDown(center)
            advance(160)
            assertTrue(live.openingAtRest)
            touchUp(center)
            assertEquals(round, detailClicks, "跨过落定时刻的按压不能落到详情页")
            touchDown(center)
            touchUp(center)
            assertEquals(round + 1, detailClicks, "落定后的新点击应当生效")
            stack.removeAt(stack.lastIndex)
            advance(900)
        }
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

    /** 页面刚缩到看不见就点：导航时钟还没走完，退场页也还没撤。 */
    private fun InputScene.tapAsItLands(at: Offset) {
        val returning = returnUntil { it.landed }
        assertTrue(returning.progress > 0.1f, "导航时钟只剩 ${returning.progress}")
        tap(at)
    }

    private fun InputScene.opensAndSettles(page: TestPage, opens: List<TestPage>) {
        assertEquals(listOf(TestPage.Library, page), opens)
        advance(1000)
        assertEquals(listOf<Any>(TestPage.Main, page), stack.toList())
        assertEquals(null, ExpandOrigins.contentTransition.value)
    }

    @Test fun neighbourOpensWhileTheReturningCardIsLanding() = returningFromLeft { opens ->
        tapAsItLands(RightTile)
        opensAndSettles(TestPage.Settings, opens)
    }

    @Test fun theSameCardReopensWhileItIsLanding() = returningFromLeft { opens ->
        tapAsItLands(LeftTile)
        opensAndSettles(TestPage.Library, opens)
        // 重新打开的页要能看见、能点
        val before = detailClicks
        tap(Offset(200f, 400f))
        assertEquals(before + 1, detailClicks)
    }

    /** 两张卡打开同一类页面。收起到第几帧再点都一样：点得开就必须看得见，不能停在栈顶却是空屏。 */
    private fun reopeningOnEveryFrame(next: Offset, shown: Color) {
        val left = TestPage.Detail("left")
        val right = TestPage.Detail("right")
        fun face(page: TestPage) = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        val tiles = listOf(left, right).mapIndexed { i, page -> BoardTile("tile$i", page.id, i * 2f, 0f, 2f, 2f) }
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = tiles)))
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    BoardScaffold(rememberBoard(layout, {}), listOf(left, right).associate { it.id to face(it) }, BoardLook())
                }
                page<TestPage.Detail>(expand(TestPage.Detail::class)) {
                    Box(Modifier.fillMaxSize().background(if (it == left) Color.Green else Color.Red).clickable { detailClicks++ })
                }
            }
        }) {
            advance(900)
            var reopened = 0
            for (wait in 10..34) {
                tap(LeftTile)
                advance(900)
                assertEquals(2, stack.size)
                stack.removeAt(stack.lastIndex)
                repeat(wait) { frame() }
                tap(next)
                advance(900)
                // 太早，上一张还看得见，这一下本来就不接
                if (stack.size == 1) continue
                reopened++
                assertEquals(shown, centerColor(), "返回后第 $wait 帧重新打开，页面没有画出来")
                assertEquals(null, ExpandOrigins.contentTransition.value, "返回后第 $wait 帧重新打开，转场没有收尾")
                val before = detailClicks
                tap(Offset(200f, 400f))
                assertEquals(before + 1, detailClicks, "返回后第 $wait 帧重新打开，页面点不了")
                stack.removeAt(stack.lastIndex)
                advance(900)
            }
            assertTrue(reopened >= 10, "只重新打开了 $reopened 次")
        }
    }

    private fun InputScene.centerColor(): Color {
        val pixels = framePixels()
        val i = (400 * 400 + 200) * 4
        return Color(pixels[i + 2].toInt() and 255, pixels[i + 1].toInt() and 255, pixels[i].toInt() and 255)
    }

    @Test fun theSamePageReopensOnEveryFrameOfItsReturn() = reopeningOnEveryFrame(LeftTile, Color.Green)

    @Test fun anotherPageOfTheSameTypeOpensOnEveryFrameOfTheReturn() = reopeningOnEveryFrame(RightTile, Color.Red)

    /** 同一类页面叠着两层，上面那层从下面那层的卡片打开：返回后下面那层照样要画。 */
    @Test fun thePageBelowOfTheSameTypeIsShownAfterReturning() {
        val below = TestPage.Detail("below")
        val above = TestPage.Detail("above")
        lateinit var open: () -> Unit
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) { Box(Modifier.fillMaxSize()) }
                page<TestPage.Detail>(expand(TestPage.Detail::class)) {
                    Box(Modifier.fillMaxSize().background(if (it == below) Color.Green else Color.Red)) {
                        val card = rememberZoomOrigin(12.dp)
                        if (it == below) open = { card.open(above) { ExpandOrigins.onPush(above, aboveRoot = false); stack.add(above) } }
                        Box(Modifier.size(120.dp).then(card.modifier))
                    }
                }
            }
        }) {
            advance(200)
            ExpandOrigins.onPush(below, aboveRoot = true)
            stack.add(below)
            advance(1000)
            open()
            advance(1000)
            assertEquals(Color.Red, centerColor())
            stack.removeAt(stack.lastIndex)
            advance(1000)
            assertEquals(Color.Green, centerColor())
        }
    }

    /** 压栈时没登记到这个窗口（别的窗口还在前台），留下的是上一次的起点：照样要画出来。 */
    @Test fun aPagePushedWithoutRegisteringIsStillShown() = board(2f, 2f) {
        tap(LeftTile)
        advance(1000)
        stack.removeAt(stack.lastIndex)
        advance(1000)
        stack.add(TestPage.Library)
        advance(1000)
        assertEquals(Color.Green, centerColor())
    }

    @Test fun aTapEarlyInTheReturnDoesNotOpenAnotherCard() = returningFromLeft { opens ->
        val returning = returnUntil { it.window.right < 290f }
        assertTrue(!returning.landed)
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

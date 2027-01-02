package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
import io.github.dzhz.ui.motion.smooth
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
        val seeded = assertNotNull(ExpandOrigins.contentTransition.value)
        assertTrue(abs(seeded.window.height - pressed) <= 2f, "按下 $pressed，预种高度 ${seeded.window.height}")
        val heights = List(6) { tileHeight() }.takeWhile { it > 0 }
        assertTrue(heights.all { abs(it - pressed) <= 1 }, "松手 $pressed，交接 $heights")
        advance(900)
        stack.removeAt(stack.lastIndex)
        advance(1300)
        assertEquals(rest, tileHeight())
    }

    @Test fun backBeforeTheFirstOpeningFrameKeepsThePressedTile() = board(2f, 2f) {
        val rest = tileHeight()
        val at = Offset(100f, 90f)
        touchDown(at)
        advance(96)
        val pressed = tileHeight()
        assertTrue(pressed > 0)
        touchUp(at)
        assertEquals(TestPage.Library, stack.last())
        val seeded = assertNotNull(ExpandOrigins.contentTransition.value)
        assertEquals(false, seeded.overlayReady)
        stack.removeAt(stack.lastIndex)

        // 详情是纯绿，原卡是纯红：立即返回不得闪出详情或跳回原高。
        val samples = List(6) {
            val pixels = framePixels()
            val redH = (0 until 800).count { y ->
                val i = (400 * y + 100) * 4
                (pixels[i + 2].toInt() and 255) > 160 && (pixels[i + 1].toInt() and 255) < 60
            }
            val greenIdx = (400 * 400 + 200) * 4
            val greenFlash = (pixels[greenIdx + 1].toInt() and 255) > 160 && (pixels[greenIdx + 2].toInt() and 255) < 60
            redH to greenFlash
        }
        assertTrue(samples.none { it.second }, "立即返回不应闪现绿色详情: $samples")
        assertTrue(samples.all { it.first <= rest + 1 }, "按下 $pressed，原高 $rest，立即返回 $samples")
        advance(900)
        assertEquals(null, ExpandOrigins.contentTransition.value)
        assertEquals(TestPage.Main, stack.last())
        assertEquals(rest, tileHeight())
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
                    // 给半透明卡面提供固定的背景，像素读回才是最终合成颜色。
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        BoardScaffold(rememberBoard(layout, {}), pages.associate { it.id to face(it) }, BoardLook())
                    }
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

    @Test fun aTapEarlyInTheReturnDoesNotOpenAnotherCard() = returningFromLeft { opens ->
        val returning = returnUntil { it.window.right < 290f }
        assertTrue(!returning.landed)
        tap(RightTile)
        advance(1000)
        assertEquals(listOf<TestPage>(TestPage.Library), opens)
        assertEquals(1, stack.size)
    }

    @Test fun returningFaceDoesNotRevealTheDetailAgainOrLandUnderAScrim() = returningFromLeft {
        var handoffs = 0
        var lastBacking = -1
        var biggestChange = 0
        repeat(43) {
            val pixels = framePixels()
            val t = ExpandOrigins.contentTransition.value ?: return@repeat
            if (!t.returningToCard || !t.overlayReady || t.ending || t.away > 1.4f) return@repeat
            val rect = t.window
            if (t.away < 1f) {
                handoffs++
                assertEquals(0f, t.detailAlpha(CardZoom.pageAlpha(t.grown, true)))
                assertEquals(1f, t.faceAlignment)
                // 详情是纯绿，原卡是蓝色。用实际合成像素检查交接后是否又透出详情。
                for (row in 2..8) for (col in 2..8) {
                    val y = (rect.top + rect.height * row / 10).toInt()
                    val x = (rect.left + rect.width * col / 10).toInt()
                    val i = (y * 400 + x) * 4
                    val b = pixels[i].toInt() and 255
                    val g = pixels[i + 1].toInt() and 255
                    val r = pixels[i + 2].toInt() and 255
                    assertTrue(g <= maxOf(b, r) + 5, "详情在返回途中重新露出 ($r, $g, $b)")
                }
            }
            val x = (rect.left + rect.width * 0.67f).toInt()
            val y = (rect.top + rect.height * 0.47f).toInt()
            val blue = pixels[(y * 400 + x) * 4].toInt() and 255
            if (lastBacking >= 0) biggestChange = maxOf(biggestChange, abs(blue - lastBacking))
            lastBacking = blue
        }
        assertTrue(handoffs > 1)
        assertTrue(biggestChange < 16, "原卡交接时亮度突变 $biggestChange")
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

    @Test fun reversingMidOpenCarriesOpeningFaceAlphaWithoutJumping() {
        val page = TestPage.Library
        val tile = BoardTile("tile0", page.id, 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                    }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green))
                }
            }
        }) {
            advance(900)
            tap(LeftTile)
            var frames = 0
            while ((ExpandOrigins.contentTransition.value?.grown ?: 0f) < 0.19f && frames++ < 24) frame()
            val opening = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(opening.overlayReady && !opening.popping && opening.grown >= 0.19f)

            val coverBefore = CardZoom.veilAlpha(opening.grown, popping = false)
            val prePixels = framePixels()
            val preRect = opening.window
            val px = (preRect.left + preRect.width * 0.67f).toInt().coerceIn(0, 399)
            val py = (preRect.top + preRect.height * 0.47f).toInt().coerceIn(0, 799)
            val preG = prePixels[(py * 400 + px) * 4 + 1].toInt() and 255

            stack.removeAt(stack.lastIndex)
            // 以 8 ms (120 Hz) 步进，并直接核对换向时仍沿用展开曲线而非切到返回曲线。
            var sawCarry = false
            var sawCarryAboveOrdinary = false
            var reverseFrames = 0
            var lastCover = coverBefore
            var lastG = preG
            var maxGreenStep = 0
            repeat(64) {
                frame(8)
                val pixels = framePixels()
                val t = ExpandOrigins.contentTransition.value ?: return@repeat
                val r = t.window
                val x = (r.left + r.width * 0.67f).toInt().coerceIn(0, 399)
                val y = (r.top + r.height * 0.47f).toInt().coerceIn(0, 799)
                val g = pixels[(y * 400 + x) * 4 + 1].toInt() and 255
                val ordinary = CardZoom.veilAlpha(t.grown, popping = true)
                val cover = t.coverAlpha(CardZoom.veilAlpha(t.grown, popping = t.popping))
                if (!t.popping || !t.landingFace) {
                    lastCover = cover
                    lastG = g
                    return@repeat
                }
                reverseFrames++
                if (t.reversingFace) {
                    sawCarry = true
                    val expectedOpening = CardZoom.veilAlpha(t.grown, popping = false)
                    val expectedCarry = maxOf(expectedOpening, 1f - smooth((t.awayFrom(t.origin.fallbackBounds) - 1.4f) / 0.6f))
                    assertTrue(
                        abs(cover - expectedCarry) < 1e-4f,
                        "reversingFace=true 时 coverAlpha=$cover 应沿用展开曲线 expected=$expectedCarry (grown=${t.grown})",
                    )
                    if (expectedOpening > ordinary + 0.05f) sawCarryAboveOrdinary = true
                }
                if (reverseFrames <= 2 && t.standIn >= 0.99f) {
                    maxGreenStep = maxOf(maxGreenStep, abs(g - lastG))
                }
                lastCover = cover
                lastG = g
            }
            assertTrue(sawCarry, "展开未淡完就返回时应沿用 reversingFace")
            assertTrue(sawCarryAboveOrdinary, "反悔初段应保持高于返回曲线的展开卡面透明度")
            assertTrue(lastCover >= 0f)
            assertTrue(maxGreenStep < 32, "反悔首两帧合成像素突变 $maxGreenStep")
            assertEquals(1, stack.size)
            assertEquals(null, ExpandOrigins.contentTransition.value)
        }
    }

    @Test fun earlyReverseRightAfterOverlayReadyNeverDipsOrFlashes() {
        val page = TestPage.Library
        val tile = BoardTile("tile0", page.id, 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                    }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green))
                }
            }
        }) {
            advance(900)
            tap(LeftTile)
            var waits = 0
            while (ExpandOrigins.contentTransition.value?.let { !it.overlayReady || it.grown <= 0f } != false && waits++ < 12) frame(8)
            val ready = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(ready.overlayReady && !ready.popping)
            assertEquals(1f, ready.standIn)

            stack.removeAt(stack.lastIndex)
            val standIns = mutableListOf<Float>()
            var sawReturning = false
            var sawNearOrigin = false
            var fadingStarted = false
            var lastStandIn = 1f
            repeat(36) {
                frame(8)
                val t = ExpandOrigins.contentTransition.value ?: return@repeat
                if (!t.returningToCard || t.ending) return@repeat
                sawReturning = true
                if (t.reversingNearOrigin) sawNearOrigin = true
                val s = t.standIn
                standIns += s
                if (s < lastStandIn - 1e-4f) fadingStarted = true
                if (fadingStarted) {
                    assertTrue(s <= lastStandIn + 1e-4f, "standIn 淡出后又反弹: $standIns")
                } else {
                    assertTrue(abs(s - 1f) < 1e-4f, "尚未越过峰值前 standIn 不应骤降: $standIns")
                }
                lastStandIn = s
            }
            assertTrue(sawReturning)
            assertTrue(sawNearOrigin || standIns.all { it >= 0.99f })
            assertEquals(1, stack.size)
            advance(400)
            assertEquals(null, ExpandOrigins.contentTransition.value)
        }
    }

    @Test fun earlyReverseBelowStandInFloorStaysContinuous() {
        val anchor = Rect(16f, 316f, 196f, 496f)
        val full = Size(400f, 800f)
        lateinit var source: ZoomOrigin
        InputScene.run(InputProfile.Touch, {
            source = rememberZoomOrigin(corner = 28.dp, face = { Box(it.background(Color.Blue)) })
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Box(Modifier.offset(16.dp, 316.dp).size(180.dp).zoomOrigin(source).background(Color.Blue))
            }
        }) {
            source.ownFace = true
            val origin = ExpandOrigins.Origin(
                armedBounds = anchor,
                cornerPx = 28f,
                snapshot = { Box(Modifier.fillMaxSize().background(Color.Blue)) },
                source = source,
            )
            val dt = 8_333_333L
            var ns = 0L
            // 展开两帧后叠加层就绪，此时 spring 刚走 1 步（grown≈0.005，away≈0.157 < 0.3）。
            ExpandOrigins.report(origin, 0.036f, full, popping = false, running = true, held = false)
            val opening = assertNotNull(ExpandOrigins.contentTransition.value)
            opening.overlayReady = true
            opening.advance(ns, scale = 1f)
            ns += dt
            opening.advance(ns, scale = 1f)
            assertTrue(opening.grown > 0f && opening.grown < 0.01f)
            assertTrue(opening.awayFrom(anchor) < 0.3f, "前置条件：换向距离应小于 STAND_IN_GONE")

            ExpandOrigins.report(origin, 0.072f, full, popping = true, running = true, held = false)
            val returning = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(returning.reversingNearOrigin)
            assertEquals(1f, returning.standIn)

            val trace = mutableListOf(returning.standIn)
            var fading = false
            var prev = returning.standIn
            var peakAway = returning.away
            repeat(30) {
                ns += dt
                returning.advance(ns, scale = 1f)
                peakAway = maxOf(peakAway, returning.away)
                val s = returning.standIn
                trace += s
                if (s < prev - 1e-4f) fading = true
                if (fading) {
                    assertTrue(s <= prev + 1e-4f, "standIn 回弹: $trace")
                } else {
                    assertTrue(abs(s - 1f) < 1e-4f, "standIn 骤降: $trace")
                }
                prev = s
            }
            assertTrue(peakAway < 1f, "模拟 x120-5 未飞出交接区的场景，peakAway=$peakAway")
            assertTrue(fading, "折返后应平滑淡出: $trace")
            assertEquals(0f, trace.last())
        }
    }

    @Test fun openingPreSeedsTransitionAndMovesByThirdFrame() {
        val page = TestPage.Library
        val tile = BoardTile("tile0", page.id, 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        var pushed = false
        val face = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            pushed = true
            stack.add(page)
        })
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                    }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green))
                }
            }
        }) {
            advance(900)
            touchDown(LeftTile)
            frame()
            touchUp(LeftTile)
            assertTrue(pushed)
            val seeded = assertNotNull(ExpandOrigins.contentTransition.value, "onPush 应同步预种 ContentTransition")
            assertEquals(false, seeded.overlayReady, "预种阶段不得提前隐藏原卡")
            val startRect = seeded.window
            var firstMoveFrame = -1
            for (f in 1..6) {
                frame(8)
                val live = ExpandOrigins.contentTransition.value
                if (firstMoveFrame < 0 && live != null && live.window != startRect) {
                    firstMoveFrame = f
                }
            }
            assertTrue(firstMoveFrame in 1..3, "首帧几何位移应在第 3 帧以内出现，实际 F$firstMoveFrame")
        }
    }

    @Test fun immediateOneFramePopCancelsPreSeededTransitionCleanly() {
        val page = TestPage.Library
        val tile = BoardTile("tile0", page.id, 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                    }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green))
                }
            }
        }) {
            advance(900)
            tap(LeftTile)
            assertNotNull(ExpandOrigins.contentTransition.value)
            // 目标页尚未挂载（仅 1 帧后）就立即返回：预种转场必须同步撤销且不空跑。
            stack.removeAt(stack.lastIndex)
            frame(8)
            assertEquals(1, stack.size)
            assertEquals(null, ExpandOrigins.contentTransition.value)
            repeat(6) {
                frame(8)
                assertEquals(null, ExpandOrigins.contentTransition.value)
            }
        }
    }

    @Test fun transparentDetailKeepsUnderlyingHomeVisibleWhenSettled() {
        fun settledPixelAtHome(detailBehind: Color, detailContentColor: Color = Color.Unspecified): Pair<Int, Int> {
            var red = 0
            var blue = 0
            val page = TestPage.Library
            val tile = BoardTile("tile0", page.id, 0f, 0f, 2f, 2f)
            val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
            val face = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
                ExpandOrigins.onPush(page, aboveRoot = true)
                stack.add(page)
            })
            stack.clear()
            stack.add(TestPage.Main)
            InputScene.run(InputProfile.Touch, {
                PageHost(stack, {}) { expand ->
                    rootPage<TestPage.Main>(stack) {
                        Box(Modifier.fillMaxSize().background(Color(0xFFE91E63))) {
                            BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                        }
                    }
                    page<TestPage.Library>(expand(TestPage.Library::class), behind = { detailBehind }) {
                        val contentModifier = if (detailContentColor != Color.Unspecified) {
                            Modifier.fillMaxSize().background(detailContentColor)
                        } else {
                            Modifier.fillMaxSize()
                        }
                        Box(contentModifier)
                    }
                }
            }) {
                advance(900)
                tap(LeftTile)
                advance(700)
                val pixels = framePixels()
                // 采样底部中央（远离 2×2 卡片与顶部文字），检查 BGRA。
                val idx = (700 * 400 + 200) * 4
                blue = pixels[idx].toInt() and 255
                red = pixels[idx + 2].toInt() and 255
            }
            return red to blue
        }

        val (transparentR, transparentB) = settledPixelAtHome(Color.Transparent)
        assertTrue(
            transparentR > transparentB + 30,
            "透明详情落稳后应仍可见底页洋红背景，实得 R=$transparentR B=$transparentB",
        )
        // PageRecede 的 behind 仅在后退时绘制，空内容的不透明详情应照常裁掉底页。
        val (opaqueR, opaqueB) = settledPixelAtHome(Color.White)
        assertTrue(
            opaqueR == 0 && opaqueB == 0,
            "空不透明详情落稳后应裁掉底页，实得 R=$opaqueR B=$opaqueB",
        )
        val (filledR, filledB) = settledPixelAtHome(Color.White, Color.White)
        assertTrue(
            abs(filledR - filledB) <= 5 && filledR >= 240,
            "绘制白底的不透明详情落稳后应保持白色背景，实得 R=$filledR B=$filledB",
        )
    }

    @Test fun programmaticClosePreSeedsTransitionCleanly() {
        val page = TestPage.Library
        val tile = BoardTile("tile0", page.id, 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, page.id, colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, {}) { expand ->
                rootPage<TestPage.Main>(stack) {
                    Box(Modifier.fillMaxSize().background(Color(0xFFE91E63))) {
                        BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                    }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Green))
                }
            }
        }) {
            advance(900)
            tap(LeftTile)
            advance(900)
            assertEquals(null, ExpandOrigins.contentTransition.value)
            assertEquals(TestPage.Library, stack.last())

            stack.removeAt(stack.lastIndex)
            frame(8)
            val prePop = assertNotNull(ExpandOrigins.contentTransition.value, "编程出栈后应立即预种返回转场")
            assertTrue(prePop.popping)
            assertEquals(false, prePop.ending)
            var blackFrames = 0
            repeat(48) {
                val pixels = framePixels()
                val idx = (700 * 400 + 200) * 4
                val r = pixels[idx + 2].toInt() and 255
                val g = pixels[idx + 1].toInt() and 255
                val b = pixels[idx].toInt() and 255
                if (r < 5 && g < 5 && b < 5) blackFrames++
            }
            assertEquals(0, blackFrames, "预种返回期间底页不应出现黑帧")
            assertEquals(1, stack.size)
            assertEquals(TestPage.Main, stack.last())
            assertEquals(null, ExpandOrigins.contentTransition.value)
        }
    }
}

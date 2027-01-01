package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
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
import io.github.dzhz.ui.motion.LocalTransitionFrameRate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

/** 触摸事件穿过 PageHost 的 swipeBack，连同越过阈值和松手测速一起测。 */
class CardSwipeInteractionTest {
    private val stack = navBackStackOf(TestPage.Main)
    private var opens = 0
    private var backs = 0
    private var pageClicks = 0

    @AfterTest fun reset() = ExpandOrigins.clear()

    private fun scene(
        predictiveBack: DirectNavigationEventInput? = null,
        corner: Float = 0f,
        report: ((Any, Int) -> Unit)? = null,
        detail: @Composable () -> Unit = {},
        test: InputScene.() -> Unit,
    ) {
        val dispatcher = NavigationEventDispatcher()
        if (predictiveBack != null) dispatcher.addInput(predictiveBack)
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        val page = TestPage.Library
        val tile = BoardTile("tile", page.id, 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, "图书馆", colors = CardColors.of(Color.Blue), onClick = {
            opens++
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        try {
            InputScene.run(InputProfile.Touch, {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, LocalTransitionFrameRate provides report) {
                    PageHost(stack, onBack = {
                        backs++
                        if (stack.size > 1) stack.removeAt(stack.lastIndex)
                    }, screenCornerPx = corner) { expand ->
                        rootPage<TestPage.Main>(stack) {
                            BoardScaffold(rememberBoard(layout, {}), mapOf(page.id to face), BoardLook())
                        }
                        page<TestPage.Library>(expand(TestPage.Library::class)) {
                            Box(Modifier.fillMaxSize().background(Color.Green).clickable { pageClicks++ }, contentAlignment = Alignment.Center) {
                                detail()
                            }
                        }
                    }
                }
            }) {
                advance(900)
                test()
            }
        } finally {
            dispatcher.dispose()
        }
    }

    private fun InputScene.openCard(doubleTap: Boolean = false) {
        val before = opens
        val at = Offset(100f, 90f)
        repeat(if (doubleTap) 2 else 1) { touchDown(at); touchUp(at) }
        advance(1000)
        assertEquals(before + 1, opens)
        assertEquals(2, stack.size)
        assertEquals(TestPage.Library, stack.last())
        assertNull(ExpandOrigins.contentTransition.value)
    }

    @Test
    fun backWithoutTouchRequestsFramesBeforeOverlayHandoff() {
        val votes = mutableListOf<Pair<Boolean, Int>>()
        scene(report = { _, fps -> votes += (ExpandOrigins.contentTransition.value?.overlayReady == true) to fps }) {
            openCard()
            advance(3000)
            votes.clear()
            stack.removeAt(stack.lastIndex)
            repeat(26) { frame(33) }
            assertEquals(false to 120, votes.first())
            assertEquals(0, votes.last().second)
            assertEquals(1, votes.count { it.second == 0 })
            assertNull(ExpandOrigins.contentTransition.value)
        }
    }

    /** 返回抬手后第一帧的高度变化。每轮都从该轮最后的跟手位置开始算。 */
    private fun InputScene.swipe(end: Int, frameMs: Long, commit: Boolean, turnAt: Int = end): Float {
        val before = backs
        val taps = pageClicks
        val opening = ExpandOrigins.contentTransition.value?.takeUnless { it.popping }
        // 展开时左缘可能还在页面外。把整段手势右移，从页面内部按下，验证滑动确实穿过了防误触层。
        val shift = if (opening == null) 0f else 136f
        fun point(x: Int) = Offset(x + shift, 400f)
        touchDown(point(32))
        touchMove(point(64), frameMs) // 这一步跨过触摸阈值，后面从这一点算进度。
        for (x in 72 until turnAt step 8) touchMove(point(x), frameMs)
        if (turnAt > end) {
            for (x in turnAt downTo end + 8 step 8) touchMove(point(x), frameMs)
        }
        val held = assertNotNull(ExpandOrigins.contentTransition.value, "没有进入手势返回")
        assertTrue(held.popping && held.held && held.window.width < 400f, "滑动未接管页面，popping=${held.popping} held=${held.held} window=${held.window}")
        if (opening != null) assertTrue(held.motion === opening.motion, "打开途中接管换了一根弹簧")
        assertEquals(before, backs)
        val height = held.window.height
        touchUp(point(end)) // 发送抬手并推进 16 ms
        val contraction = height - held.window.height
        var landed = false
        repeat(64) {
            val live = ExpandOrigins.contentTransition.value
            if (live != null && !live.ending && live.returningToCard) {
                assertTrue(commit, "反悔时不应飞向卡片")
                assertTrue(live.motion === held.motion, "松手后换了一根弹簧")
                if (live.away < 1f) landed = true
            }
            frame()
        }
        assertNull(ExpandOrigins.contentTransition.value)
        assertEquals(taps, pageClicks, "滑动不应触发页面点击")
        assertEquals(before + (if (commit) 1 else 0), backs)
        if (commit) {
            assertTrue(landed, "返回时未进入原卡片接手的范围")
            assertEquals(1, stack.size)
            assertEquals(TestPage.Main, stack.last())
        } else {
            assertEquals(2, stack.size)
            assertEquals(TestPage.Library, stack.last())
            val center = Offset(200f, 400f)
            touchDown(center); touchUp(center)
            assertEquals(taps + 1, pageClicks, "反悔后页面应能继续操作")
        }
        return contraction
    }

    @Test fun shortSwipeNeedsAFlingAndDoubleTapOpensOnlyOnce() = scene {
        openCard(doubleTap = true)
        // 同样滑过 96 px，分别以 250、1000 px/s 松手。
        swipe(end = 160, frameMs = 32, commit = false)
        swipe(end = 160, frameMs = 8, commit = true)
    }

    /** 用红色文字的重心核对实际输出。单看窗口坐标会漏掉绘制落后一帧和文字各自取整。 */
    @Test fun textFollowsTheCurrentFrameOnOpeningClosingAndReversal() {
        val input = DirectNavigationEventInput()
        scene(input, detail = { BasicText("H", style = TextStyle(color = Color.Red, fontSize = 24.sp)) }) {
            fun centerY(pixels: ByteArray, x: Int, y: Int): Float {
                var weight = 0
                var sum = 0L
                for (row in y - 30..y + 30) for (column in x - 24..x + 24) {
                    val red = pixels[(row * 400 + column) * 4 + 2].toInt() and 255
                    weight += red
                    sum += row * red
                }
                assertTrue(weight > 0)
                return sum.toFloat() / weight + 0.5f
            }

            openCard()
            val baseline = centerY(framePixels(), 200, 400)
            fun checkFrame(): Boolean {
                val pixels = framePixels()
                val live = ExpandOrigins.contentTransition.value ?: return false
                if (!live.overlayReady || live.ending || live.grown !in 0.86f..0.99999f) return false
                val window = live.window
                val scale = CardZoom.pageScale(window, live.full)
                val expected = window.top + scale * baseline
                val actual = centerY(pixels, (window.left + scale * 200f).toInt(), expected.toInt())
                assertEquals(expected, actual, 0.25f, "文字没有随当前窗口移动，返回=${live.popping}，窗口=$window")
                return true
            }

            fun backAt(progress: Float) = NavigationEvent(
                swipeEdge = NavigationEvent.EDGE_LEFT, progress = progress, touchX = 400f * progress, touchY = 400f,
            )
            input.backStarted(backAt(0f))
            input.backProgressed(backAt(0.4f))
            repeat(16) { frame() }
            // 同一帧先向右再折回，弹簧和文字都应接着最后一个触点走。
            val held = assertNotNull(ExpandOrigins.contentTransition.value)
            val width = held.window.width
            input.backProgressed(backAt(0.8f))
            input.backProgressed(backAt(0.2f))
            assertTrue(checkFrame())
            assertTrue(held.window.width > width)
            input.backCancelled()
            advance(900)
            assertEquals(Rect(0f, 0f, 400f, 800f), held.window, "反悔完成前窗口必须精确回到全屏")
            stack.removeAt(stack.lastIndex)
            assertTrue((1..24).count { checkFrame() } >= 2)
            advance(900)
            val at = Offset(100f, 90f)
            touchDown(at); touchUp(at)
            assertTrue((1..32).count { checkFrame() } >= 5)
        }
    }

    @Test fun immediateCancellationKeepsThePageInteractiveUntilTheLastEdgeLands() {
        val input = DirectNavigationEventInput()
        scene(input) {
            openCard()
            fun event(f: Float) = NavigationEvent(
                swipeEdge = NavigationEvent.EDGE_LEFT, progress = f, touchX = 400f * f, touchY = 400f,
            )
            input.backStarted(event(0f))
            input.backProgressed(event(0.5f))
            repeat(8) { frame() }
            input.backProgressed(event(0.001f))
            repeat(10) { frame() }
            val held = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(held.window.height < 800f)
            input.backCancelled()
            frame()
            assertTrue(!ExpandOrigins.busy)
            val at = Offset(200f, 400f)
            touchDown(at); touchUp(at)
            assertEquals(1, pageClicks, "收尾期间不应拦住当前页面的点击")
            advance(500)
            assertEquals(Rect(0f, 0f, 400f, 800f), held.window)
            assertNull(ExpandOrigins.contentTransition.value)
            assertEquals(0, backs)
        }
    }

    @Test fun returningCardHandsOffAgainstOneTargetPerFrame() = scene {
        openCard()
        stack.removeAt(stack.lastIndex)
        var sampled = 0
        repeat(64) {
            frame(8)
            val live = ExpandOrigins.contentTransition.value ?: return@repeat
            val target = live.origin.landing ?: return@repeat
            val source = assertNotNull(live.origin.source)
            val distance = live.awayFrom(target)
            // 底页缩放会在弹簧取完目标之后更新原卡坐标，验证交接阶段确实遇到过这两份位置。
            if (distance !in 0.3f..1.2f || target == source.liveBounds()) return@repeat
            assertEquals(distance, live.away, "同一帧的交接距离不能随图层执行顺序变化")
            assertEquals(distance >= 1f, ExpandOrigins.isHidden(source))
            assertEquals(distance < 1f, ExpandOrigins.follow(source) != null)
            assertEquals(1f - live.standIn, ExpandOrigins.presence(source))
            sampled++
        }
        assertTrue(sampled > 0, "未覆盖原卡接手阶段")
    }

    /** 对齐导航进度，避免用固定延迟猜卡片展开到了哪一帧。 */
    private fun InputScene.openUntil(fraction: Float): ExpandOrigins.ContentTransition {
        val at = Offset(100f, 90f)
        touchDown(at); touchUp(at)
        for (i in 1..32) {
            val live = ExpandOrigins.contentTransition.value
            if (live != null && live.overlayReady && live.progress >= fraction) {
                assertTrue(!live.popping && live.progress <= fraction + 0.05f)
                return live
            }
            frame()
        }
        error("未观察到卡片展开到 $fraction")
    }

    private fun InputScene.interruptOpening(commit: Boolean) {
        for (fraction in listOf(0.25f, 0.5f, 0.75f)) {
            val before = opens
            openUntil(fraction)
            swipe(end = 144, frameMs = if (commit) 8 else 32, commit = commit)
            if (!commit) swipe(end = 240, frameMs = 32, commit = true)
            assertEquals(before + 1, opens)
        }
    }

    @Test fun openingCanBeCancelledAndStillRespondToTheNextBack() = scene { interruptOpening(commit = false) }

    @Test fun openingCanBeReversedByAFling() = scene { interruptOpening(commit = true) }

    private fun InputScene.awaitHandoff(opening: ExpandOrigins.ContentTransition) {
        repeat(24) {
            if (opening.openingAtRest) {
                frame() // 等防误触层跟随这次落位撤下
                assertTrue(ExpandOrigins.contentTransition.value === opening && !opening.endRequested)
                return
            }
            frame()
        }
        error("未能在导航收尾前交还页面")
    }

    @Test fun settledCardTakesCornersAndTileBeforeTheClockEnds() = scene(corner = 28f) {
        for (point in listOf(Offset(1f, 1f), Offset(399f, 1f), Offset(1f, 799f), Offset(399f, 799f), Offset(100f, 90f))) {
            val before = pageClicks
            val opening = openUntil(0.5f)
            awaitHandoff(opening)
            touchDown(point); touchUp(point)
            assertEquals(before + 1, pageClicks, "点击 $point 应由详情页接收")
            assertTrue(!opening.endRequested && !opening.ending, "应在导航时钟结束前可点")
            assertEquals(2, stack.size)
            advance(900)
            swipe(end = 240, frameMs = 32, commit = true)
        }
        assertEquals(5, opens)
    }

    @Test fun aPressBeginningBehindTheGuardDoesNotClickAfterHandoff() = scene {
        val opening = openUntil(0.65f)
        val at = Offset(100f, 90f)
        assertTrue(!opening.openingAtRest)
        touchDown(at)
        awaitHandoff(opening)
        touchUp(at)
        assertEquals(0, pageClicks)
        assertEquals(1, opens)
        advance(900)
        touchDown(at); touchUp(at)
        assertEquals(1, pageClicks)
    }

    @Test fun backCanStillCancelOrCommitImmediatelyAfterHandoff() = scene {
        awaitHandoff(openUntil(0.5f))
        swipe(end = 144, frameMs = 32, commit = false)
        swipe(end = 240, frameMs = 32, commit = true)
        awaitHandoff(openUntil(0.5f))
        swipe(end = 144, frameMs = 8, commit = true)
    }

    @Test fun tapsDuringOpeningNeitherReopenTheCardNorClickThePage() = scene {
        openUntil(0.25f)
        val center = Offset(200f, 400f)
        val tile = Offset(100f, 90f)
        touchDown(center); touchUp(center)
        touchDown(tile); touchUp(tile)
        advance(1000)
        assertEquals(1, opens)
        assertEquals(2, stack.size)
        assertEquals(0, pageClicks)
        touchDown(center); touchUp(center)
        assertEquals(1, pageClicks)
    }

    @Test fun predictiveCancellationDuringOpeningLeavesInPageSwipeAvailable() {
        val input = DirectNavigationEventInput()
        scene(input) {
            val opening = openUntil(0.5f)
            // 直接走系统返回使用的分发器，不经过页内的触摸识别和松手判定。
            fun event(i: Int) = NavigationEvent(
                swipeEdge = NavigationEvent.EDGE_RIGHT, progress = i / 16f,
                touchX = 400f - 25f * i, touchY = 400f, frameTimeMillis = 1000L + 16L * i,
            )
            input.backStarted(event(0))
            for (i in 1..6) { input.backProgressed(event(i)); frame() }
            val held = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(held.held && held.motion === opening.motion)
            input.backCancelled()
            advance(1000)
            assertNull(ExpandOrigins.contentTransition.value)
            assertEquals(2, stack.size)
            assertEquals(0, backs)
            swipe(end = 240, frameMs = 32, commit = true)
            assertEquals(1, opens)
        }
    }

    @Test fun reversingAFarSwipeCancelsAndBothReleaseSpeedsCanLand() = scene {
        openCard()
        // 松手时都已越过屏宽的 35%，只有往回甩的那次应取消。
        swipe(end = 240, frameMs = 8, commit = false, turnAt = 352)
        val slow = swipe(end = 240, frameMs = 32, commit = true)
        openCard()
        val fast = swipe(end = 240, frameMs = 8, commit = true)
        assertTrue(slow > 0f && fast > slow, "同一位置松手，首帧收拢量为慢放 $slow、快甩 $fast")
    }
}

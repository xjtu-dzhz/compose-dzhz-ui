package io.github.dzhz.ui.nav

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dzhz.ui.background.LocalPageWallpaper
import io.github.dzhz.ui.background.PageWallpaper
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
import io.github.dzhz.ui.motion.LocalReducedEffects
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalOpeningCardScrollApi::class)
class OpeningCardScrollTest {
    private val stack = pageStackOf(TestPage.Main)
    private lateinit var list: LazyListState
    private var edge: OverscrollEffect? = null
    private var downs = 0
    private var clicks = 0
    private var allowed: (Int) -> Boolean = { true }
    private var enabled by mutableStateOf(true)
    private var transparent by mutableStateOf(false)
    private var inset by mutableIntStateOf(0)
    private val start = Offset(160f, 550f)
    private val offset get() = list.firstVisibleItemIndex * 100 + list.firstVisibleItemScrollOffset

    @AfterTest fun clear() = ExpandOrigins.clear()

    private fun scene(count: Int = 64, reduced: Boolean = false, test: InputScene.() -> Unit) {
        val dispatcher = NavigationEventDispatcher()
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        val page = TestPage.Library
        val tile = BoardTile("tile", page.id, 0f, 0f, 2f, 2f)
        val board = BoardLayout(listOf(BoardGroup("main", tiles = listOf(tile))))
        val face = CardFace(page.id, SoftIcons.Add.outline, "图书馆", colors = CardColors.of(Color.Blue), onClick = {
            ExpandOrigins.onPush(page, aboveRoot = true)
            stack.add(page)
        })
        try {
            InputScene.run(InputProfile.Touch, {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, LocalReducedEffects provides reduced) {
                    PageHost(stack, { if (stack.size > 1) stack.removeAt(stack.lastIndex) }) { expand ->
                        rootPage<TestPage.Main>(stack) {
                            BoardScaffold(rememberBoard(board, {}), mapOf(page.id to face), BoardLook())
                        }
                        page<TestPage.Library>(expand(TestPage.Library::class)) {
                            CompositionLocalProvider(LocalPageWallpaper provides if (transparent) PageWallpaper("", 0) else null) {
                                val state = rememberLazyListState()
                                val effect = rememberOverscrollEffect()
                                val fling = ScrollableDefaults.flingBehavior()
                                SideEffect { list = state; edge = effect }
                                val body = Modifier.padding(top = inset.dp).fillMaxSize().background(Color.White)
                                val scroll = if (enabled) body.openingCardScroll(it, state, effect, fling, allowed) else body
                                LazyColumn(scroll.pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            downs += event.changes.count { c -> c.pressed && !c.previousPressed }
                                        }
                                    }
                                }, state = state, overscrollEffect = effect, flingBehavior = fling) {
                                    items(count) {
                                        Box(Modifier.fillMaxWidth().height(100.dp).clickable { clicks++ })
                                    }
                                }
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

    private fun InputScene.open(early: Boolean = true) {
        val tile = Offset(100f, 90f)
        touchDown(tile)
        touchUp(tile)
        repeat(130) {
            val live = ExpandOrigins.contentTransition.value
            if (live != null && live.overlayReady && !live.openingAtRest && !live.popping) {
                val r = live.window
                if (maxOf(abs(r.left), abs(r.top), abs(r.right - 400f), abs(r.bottom - 800f)) < .45f) {
                    if (!early) advance(700)
                    return
                }
            }
            frame(if (live != null && live.grown > .9f) 4 else 16)
        }
        error("未观察到临近落稳的卡片")
    }

    private fun InputScene.close() {
        advance(600)
        assertEquals(2, stack.size)
        stack.removeAt(stack.lastIndex)
        advance(900)
        assertNull(ExpandOrigins.contentTransition.value)
    }

    private fun InputScene.slide(release: Boolean = true) {
        touchDown(start)
        repeat(8) { i -> touchMove(start - Offset(0f, 24f * (i + 1))) }
        if (release) touchUp(start - Offset(0f, 192f))
    }

    @Test fun guardedDragMatchesOrdinaryDragAndCanBeCaught() = scene {
        fun trajectory(early: Boolean): List<Int> {
            open(early)
            slide()
            val positions = List(8) { frame(); offset }
            assertTrue(positions.last() > positions.first() + 50, "松手后缺少惯性 $positions")
            touchDown(start)
            val stopped = offset
            advance(96)
            assertEquals(stopped, offset, "未能按停惯性")
            touchMove(start + Offset(0f, 90f))
            touchUp(start + Offset(0f, 90f))
            assertTrue(offset < stopped)
            assertEquals(0, clicks)
            close()
            return positions
        }
        val guarded = trajectory(true)
        assertEquals(1, downs, "挡层下的初次按压不应交给内容")
        val normal = trajectory(false)
        assertEquals(normal, guarded)
    }

    @Test fun crossingLandingDoesNotLeakTapsAndNextCardGetsFreshInput() = scene {
        open()
        touchDown(start)
        advance(620)
        touchUp(start)
        assertEquals(0, clicks)
        assertEquals(0, downs)
        touchDown(start)
        touchUp(start)
        assertEquals(1, clicks)
        close()
        enabled = false
        open()
        slide()
        assertEquals(0, offset)
        close()
        enabled = true
        open()
        slide()
        assertTrue(offset > 0)
        assertEquals(1, clicks)
        close()
    }

    @Test fun extraFingerAndRouteChangeCancelWithoutFling() = scene {
        open()
        val up = start - Offset(0f, 96f)
        val other = start + Offset(32f, 16f)
        fingers(PointerEventType.Press, start to true)
        fingers(PointerEventType.Move, up to true)
        assertTrue(offset > 0)
        val stopped = offset
        fingers(PointerEventType.Press, up to true, other to true)
        fingers(PointerEventType.Move, (up - Offset(0f, 80f)) to true, other to true)
        fingers(PointerEventType.Release, up to false, other to false)
        advance(200)
        assertEquals(stopped, offset)
        assertFalse(list.isScrollInProgress)
        assertEquals(0, downs)
        close()
        open()
        slide(false)
        stack.removeAt(stack.lastIndex)
        frame()
        touchMove(start - Offset(0f, 230f))
        touchUp(start - Offset(0f, 230f))
        advance(900)
        assertEquals(1, stack.size)
        assertEquals(0, clicks)
        assertFalse(list.isScrollInProgress)
    }

    @Test fun protectiveLayerLeavesBackToHostAndRejectsHorizontalStart() = scene {
        open()
        touchDown(start)
        touchMove(start - Offset(70f, 0f))
        touchMove(start - Offset(70f, 200f))
        touchUp(start - Offset(70f, 200f))
        assertEquals(0, offset)
        close()
        open()
        touchDown(start)
        for (dx in 32..208 step 16) touchMove(start + Offset(dx.toFloat(), 0f))
        assertTrue(ExpandOrigins.contentTransition.value?.held == true)
        touchUp(start + Offset(208f, 0f))
        advance(900)
        assertEquals(1, stack.size)
        assertEquals(0, clicks)
    }

    @Test fun movedOrUnregisteredListCannotKeepReceivingDeltas() = scene {
        for (remove in listOf(false, true)) {
            enabled = true
            inset = 0
            open()
            touchDown(start)
            touchMove(start - Offset(0f, 80f))
            val stopped = offset
            assertTrue(stopped > 0)
            if (remove) enabled = false else inset = 120
            frame()
            touchMove(start - Offset(0f, 160f))
            touchUp(start - Offset(0f, 160f))
            advance(200)
            assertEquals(stopped, offset)
            assertFalse(list.isScrollInProgress)
            close()
        }
        transparent = true
        open()
        slide()
        assertEquals(0, offset)
        assertEquals(0, clicks)
    }

    @Test fun reducedEffectsUseNormalInputWithoutACardGuard() = scene(reduced = true) {
        val tile = Offset(100f, 90f)
        touchDown(tile)
        touchUp(tile)
        repeat(40) {
            frame()
            assertNull(ExpandOrigins.contentTransition.value)
        }
        assertEquals(2, stack.size)
        slide(false)
        assertTrue(offset > 0)
        assertEquals(1, downs)
        touchUp(start - Offset(0f, 192f))
        assertEquals(0, clicks)
        close()
    }

    @Test fun longPressAndEdgeStartDoNotOpenAScrollPath() = scene {
        for (at in listOf(start, Offset(6f, start.y))) {
            open()
            touchDown(at)
            if (at == start) advance(750)
            touchMove(at - Offset(0f, 140f))
            touchUp(at - Offset(0f, 140f))
            assertEquals(0, offset)
            assertEquals(0, downs)
            assertEquals(0, clicks)
            close()
        }
    }

    @Test fun mouseAndShortTouchCannotClickThroughTheGuard() = scene {
        open()
        click(start)
        assertEquals(0, clicks)
        close()
        open()
        touchDown(start)
        touchMove(start - Offset(0f, 6f))
        touchUp(start - Offset(0f, 6f))
        assertEquals(0, clicks)
        assertEquals(0, offset)
        assertEquals(0, downs)
        close()
    }

    @Test fun burstWithinAFramePreservesDistanceAndCanReverse() = scene {
        open()
        touchDown(start)
        touchBurst((1..48).map { start - Offset(0f, it * 4f) })
        assertEquals(174, offset)
        touchMove(start - Offset(0f, 92f))
        assertEquals(74, offset)
        touchUp(start - Offset(0f, 92f))
        assertEquals(0, clicks)
        close()
    }

    @Test fun secondFingerAlsoCancelsOverstretchedEdge() = scene(count = 9) {
        open()
        val up = start - Offset(0f, 190f)
        val other = start + Offset(32f, 16f)
        fingers(PointerEventType.Press, start to true)
        fingers(PointerEventType.Move, up to true)
        assertTrue(edge?.isInProgress == true)
        fingers(PointerEventType.Press, up to true, other to true)
        fingers(PointerEventType.Release, up to false, other to false)
        advance(1400)
        assertFalse(edge?.isInProgress == true)
        assertFalse(list.isScrollInProgress)
        assertEquals(0, clicks)
        close()
    }

    @Test fun listEdgeReboundsAfterRelease() = scene(count = 9) {
        open()
        slide(false)
        assertEquals(100, offset)
        assertTrue(edge?.isInProgress == true)
        advance(150)
        touchUp(start - Offset(0f, 192f))
        advance(1400)
        assertFalse(edge?.isInProgress == true)
        assertEquals(100, offset)
        assertEquals(0, clicks)
        close()
    }

    @Test fun onlyTheChosenItemCanStartADrag() = scene {
        allowed = { it == 3 }
        for (at in listOf(start, Offset(150f, 350f))) {
            open()
            touchDown(at)
            touchMove(at - Offset(0f, 110f))
            assertEquals(if (at == start) 0 else 92, offset)
            touchUp(at - Offset(0f, 110f))
            assertEquals(0, clicks)
            assertEquals(0, downs)
            close()
        }
    }

    @Test fun noRangeNoDrag() = scene(count = 2) {
        open()
        slide(false)
        assertFalse(list.isScrollInProgress)
        assertFalse(edge?.isInProgress == true)
        touchUp(start - Offset(0f, 192f))
        assertEquals(0, clicks)
    }
}

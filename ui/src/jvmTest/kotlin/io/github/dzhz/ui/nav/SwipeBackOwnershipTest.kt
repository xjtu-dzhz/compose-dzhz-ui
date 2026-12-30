package io.github.dzhz.ui.nav

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.schedule.WeekDay
import io.github.dzhz.ui.schedule.WeekGrid
import io.github.dzhz.ui.schedule.WeekRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SwipeBackOwnershipTest {
    private var backs = 0

    private fun scene(content: @Composable () -> Unit = {}, outer: Modifier = Modifier, test: InputScene.() -> Unit) {
        val dispatcher = NavigationEventDispatcher(onBackCompletedFallback = { backs++ })
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        try {
            InputScene.run(InputProfile.Touch, {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                    Box(outer.fillMaxSize().swipeBack { true }) { content() }
                }
            }, test)
        } finally {
            dispatcher.dispose()
        }
    }

    @Test fun diagonalWeekScrollDoesNotNavigate() {
        val scroll = ScrollState(0)
        scene({
            WeekGrid(
                List(5) { WeekDay("$it") }, List(22) { WeekRow("$it", it * 60, it * 60 + 50) },
                emptyList(), {}, scrollState = scroll,
            )
        }) {
            drag(Offset(50f, 600f), Offset(350f, 170f), PointerType.Touch)
            assertTrue(scroll.value > 0)
            assertEquals(0, backs)
        }
    }

    @Test fun horizontalWeekChangeDoesNotAlsoNavigateBack() {
        lateinit var pager: PagerState
        scene({
            pager = rememberPagerState(initialPage = 1) { 3 }
            HorizontalPager(pager, Modifier.fillMaxSize()) {
                WeekGrid(
                    List(5) { WeekDay("$it") }, List(22) { WeekRow("$it", it * 60, it * 60 + 50) },
                    emptyList(), {},
                )
            }
        }) {
            drag(Offset(50f, 400f), Offset(350f, 420f), PointerType.Touch)
            assertEquals(0, pager.settledPage)
            assertEquals(0, backs)
        }
    }

    @Test fun changingDirectionDoesNotTurnTheSameDragIntoBack() = scene {
        for (first in listOf(Offset(100f, 330f), Offset(35f, 400f))) {
            touchDown(Offset(70f, 400f))
            touchMove(first)
            touchMove(Offset(140f, 400f))
            touchMove(Offset(370f, 400f))
            touchUp(Offset(370f, 400f))
            assertEquals(0, backs)
        }
        drag(Offset(70f, 400f), Offset(370f, 400f), PointerType.Touch)
        assertEquals(1, backs)
    }

    @Test fun consumedReleaseAfterCrossingCommitDistanceDoesNotPop() {
        val intercept = Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val first = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                    if (first.previousPressed && !first.pressed) {
                        first.consume()
                        break
                    }
                }
            }
        }
        scene(outer = intercept) {
            repeat(2) {
                drag(Offset(50f, 400f), Offset(350f, 400f), PointerType.Touch)
                assertEquals(it, backs)
            }
        }
    }

    @Test fun secondFingerCancelsEvenAfterCrossingCommitDistance() = scene {
        val end = Offset(350f, 400f)
        val extra = Offset(180f, 200f)
        fingers(PointerEventType.Press, Offset(40f, 400f) to true)
        fingers(PointerEventType.Move, Offset(100f, 400f) to true)
        fingers(PointerEventType.Move, end to true)
        fingers(PointerEventType.Press, end to true, extra to true)
        fingers(PointerEventType.Release, end to true, extra to false)
        fingers(PointerEventType.Release, end to false)
        assertEquals(0, backs)
    }
}

package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.DesktopGraphics
import io.github.dzhz.ui.feedback.rememberRefreshState
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardTopBarTest {
    @AfterTest fun reset() { DesktopGraphics.accelerated = false }

    @Test fun fullyCollapsedScrollDoesNotRedrawSolidBar() = checkCollapsedBar(glass = false)
    @Test fun fullyCollapsedScrollDoesNotRedrawGlassBar() = checkCollapsedBar(glass = true)

    @Test fun refreshRingFadesWithoutRecomposingTheAvatarOnEachFrame() {
        val busy = mutableStateOf(false)
        var avatars = 0
        InputScene.run(InputProfile.Touch, {
            val refresh = rememberRefreshState(busy.value) {}
            BoardTopBar(
                progress = { 0f }, topInset = 0.dp, pageBackdrop = null,
                onTapCollapsed = {}, actions = null, refresh = refresh,
                avatar = {
                    SideEffect { avatars++ }
                    Spacer(it.background(Color.Red))
                },
            )
        }) {
            val idle = framePixels()
            busy.value = true
            advance(80)
            val rising = framePixels()
            val before = avatars
            advance(100)
            assertTrue(!rising.contentEquals(framePixels()))
            assertEquals(before, avatars)
            advance(180)
            busy.value = false
            advance(100)
            val fading = avatars
            advance(150)
            assertEquals(fading, avatars)
            advance(200)
            assertTrue(idle.contentEquals(framePixels()))
        }
    }

    private fun checkCollapsedBar(glass: Boolean) {
        DesktopGraphics.accelerated = glass
        val scroll = ScrollState(96)
        var reads = 0
        var draws = 0
        InputScene.run(InputProfile.Touch, {
            val page = rememberGlassPageBackdrop()
            check(glass == (page != null))
            Box(page?.recordInto(Modifier) ?: Modifier) {
                Spacer(Modifier.fillMaxWidth().verticalScroll(scroll).height(2400.dp).background(Color.Blue))
            }
            // 隔开正文的重绘，只数顶栏这一层。
            Box(Modifier.graphicsLayer().drawBehind { draws++ }) {
                BoardTopBar(
                    progress = { reads++; (scroll.value / 72f).coerceIn(0f, 1f) },
                    topInset = 0.dp, pageBackdrop = page, onTapCollapsed = {}, actions = null,
                )
            }
        }) {
            advance(300)
            reads = 0
            draws = 0
            repeat(34) {
                scroll.dispatchRawDelta(4f)
                frame()
            }
            assertEquals(232, scroll.value)
            assertEquals(0, draws)
            assertTrue(reads in 1..34, "34 帧读取进度 $reads 次")

            scroll.dispatchRawDelta(-232f)
            frame()
            assertTrue(draws > 0, "回顶时应立即撤掉底色")
        }
    }

    @Test fun greetingAndAvatarTradePlacesOnTheWayBack() {
        val offset = mutableIntStateOf(0)
        InputScene.run(InputProfile.Touch, {
            BoardTopBar(
                progress = { offset.intValue / 72f }, topInset = 0.dp, pageBackdrop = null,
                onTapCollapsed = {}, actions = null,
                greeting = { Spacer(Modifier.size(28.dp).background(Color.Green)) },
                avatar = { Spacer(it.background(Color.Red)) },
            )
        }) {
            assertEquals(Color.Green.luminance(), luminance(34, 18), 0.01f)
            offset.intValue = 72
            advance(48)
            assertEquals(Color.Red.luminance(), luminance(34, 18), 0.01f)
            offset.intValue = 0
            advance(48)
            assertEquals(Color.Green.luminance(), luminance(34, 18), 0.01f)
        }
    }

    @Test fun updatedFoldDistanceMovesActionsAndChangesTheTapThreshold() {
        val distance = mutableIntStateOf(72)
        val offset = mutableIntStateOf(72)
        var taps = 0
        InputScene.run(InputProfile.Touch, {
            val fold = distance.intValue.toFloat()
            BoardTopBar(
                progress = { (offset.intValue / fold).coerceIn(0f, 1f) },
                topInset = 0.dp, pageBackdrop = null, onTapCollapsed = { taps++ },
                actions = { Spacer(Modifier.size(10.dp).semantics { contentDescription = "按钮" }) },
            )
        }) {
            val at = Offset(200f, 24f)
            val down = checkNotNull(find("按钮")).y
            click(at)
            assertEquals(1, taps)

            // 刊头量完换了折叠区间，滚动位置不变，恰好过半时还不能点空白处回顶。
            distance.intValue = 144
            advance(48)
            assertTrue(checkNotNull(find("按钮")).y < down)
            click(at)
            assertEquals(1, taps)
            offset.intValue++
            advance(48)
            click(at)
            assertEquals(2, taps)
        }
    }

    @Test fun fogSurvivesSearchFadeInAndReturnsOnReverseScroll() {
        val offset = mutableIntStateOf(72)
        val searching = mutableStateOf(false)
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                BoardTopBar(
                    progress = { offset.intValue / 72f }, topInset = 0.dp, pageBackdrop = null,
                    onTapCollapsed = {}, actions = null, searching = searching.value,
                )
            }
        }) {
            val full = luminance(200, 24)
            assertTrue(full > 0.5f)
            searching.value = true
            advance(80)
            assertEquals(full, luminance(200, 24))
            advance(200)
            assertEquals(0f, luminance(200, 24))
            searching.value = false
            advance(64)
            assertEquals(full, luminance(200, 24))

            offset.intValue = 10
            val partial = luminance(200, 24)
            assertTrue(partial > 0f && partial < full)
            offset.intValue = 0
            assertEquals(0f, luminance(200, 24))
            offset.intValue = 10
            assertEquals(partial, luminance(200, 24))
        }
    }
}

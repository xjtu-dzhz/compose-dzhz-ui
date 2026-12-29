@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package io.github.dzhz.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class DockSheetInsetsTest {
    private class Insets : PlatformInsets {
        override var bottom by mutableIntStateOf(0)
        override var right by mutableIntStateOf(0)
        override var left by mutableIntStateOf(0)
        override val top = 0
    }

    private val insets = object : PlatformWindowInsets {
        override val navigationBars = Insets()
        override val systemBars = navigationBars
        override val ime = Insets()
        override val displayCutout = Insets()
    }
    private var bounds = Rect.Zero

    private fun scene(floor: DockDetent, check: InputScene.() -> Unit) {
        val state = DockSheetState()
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalPlatformWindowInsets provides insets) {
                DockSheet(state, true, {}, null, { 60f }, floor = floor) {
                    // 输入框自身也会让开系统栏，面板已消费的部分不能再扣一次。
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        Box(Modifier.fillMaxSize().onGloballyPositioned { bounds = it.boundsInRoot() })
                    }
                }
            }
        }) {
            advance(1200)
            check()
        }
    }

    @Test fun expandedContentTracksLateNavigationBarAndKeyboard() {
        for (floor in listOf(DockDetent.Half, DockDetent.Full)) scene(floor) {
            assertEquals(800f, bounds.bottom)
            insets.navigationBars.bottom = 48
            advance(64)
            assertEquals(752f, bounds.bottom)
            insets.ime.bottom = 260
            advance(64)
            assertEquals(540f, bounds.bottom)
            insets.ime.bottom = 0
            advance(64)
            assertEquals(752f, bounds.bottom)
            insets.navigationBars.bottom = 0
            advance(64)
            assertEquals(800f, bounds.bottom)
        }
    }

    @Test fun cappedBarUsesWindowCoordinatesInsideANarrowHost() {
        val state = DockSheetState()
        var width by mutableIntStateOf(800)
        insets.navigationBars.right = 24 // 密度 0.5，右侧导航栏占 48dp
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalPlatformWindowInsets provides insets, LocalDensity provides Density(0.5f)) {
                Box(Modifier.fillMaxSize()) {
                    DockSheet(state, true, {}, null, { 30f }, Modifier.width(width.dp)) {
                        Box(Modifier.fillMaxSize().onGloballyPositioned { bounds = it.boundsInRoot() })
                    }
                }
            }
        }) {
            advance(1200)
            assertEquals(360f, bounds.right)
            width = 680
            advance(64)
            // 宿主只占窗口左侧 340px，悬浮条右边 330px，还没碰到系统栏。
            assertEquals(330f, bounds.right)
            insets.navigationBars.right = 80
            advance(64)
            assertEquals(320f, bounds.right)
        }
    }

    @Test fun sidesOnlyReserveThePartInsideTheSheet() {
        for (floor in DockDetent.entries) {
            insets.navigationBars.right = 48
            insets.displayCutout.left = 32
            scene(floor) {
                assertEquals(32f, bounds.left)
                assertEquals(352f, bounds.right)
                insets.navigationBars.right = 0
                insets.displayCutout.left = 0
                advance(64)
                val margin = if (floor == DockDetent.Bar) 12f else 0f
                assertEquals(margin, bounds.left)
                assertEquals(400f - margin, bounds.right)
            }
        }
    }
}

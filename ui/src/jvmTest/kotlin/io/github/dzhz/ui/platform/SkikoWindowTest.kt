package io.github.dzhz.ui.platform

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.HapticFeel
import io.github.dzhz.ui.glass.live.displayRefreshRate
import io.github.dzhz.ui.glass.live.rememberDisplayShortSideDp
import io.github.dzhz.ui.glass.menu.rememberTouchExploration
import io.github.dzhz.ui.theme.PlatformSystemBars
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

class SkikoWindowTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun glassUsesHostDisplayAndAnOpenMenuReadsLiveTouchExploration() {
        val changed = mutableStateOf(false)
        lateinit var display: Pair<Float, Float>
        lateinit var touch: () -> Boolean
        val scene = ImageComposeScene(1, 1) {
            assertEquals(60f, displayRefreshRate())
            assertEquals(412f, rememberDisplayShortSideDp().value)
            assertFalse(rememberTouchExploration()())
            CompositionLocalProvider(
                LocalDisplayRefreshRate provides if (changed.value) 90f else 120f,
                LocalDisplayShortSideDp provides if (changed.value) 640f else 377f,
                LocalTouchExploration provides changed.value,
            ) {
                display = displayRefreshRate() to rememberDisplayShortSideDp().value
                touch = rememberTouchExploration()
            }
        }
        try {
            scene.render(0L).close()
            val openMenu = touch
            assertEquals(120f to 377f, display)
            assertFalse(openMenu())
            changed.value = true
            Snapshot.sendApplyNotifications()
            scene.render(16_000_000L).close()
            assertEquals(90f to 640f, display)
            assertTrue(openMenu())
            changed.value = false
            Snapshot.sendApplyNotifications()
            scene.render(32_000_000L).close()
            assertFalse(openMenu())
        } finally {
            scene.close()
        }
    }

    @Test fun rotationOnlyChangesTheWidthOfResizableWindows() {
        for (size in listOf(IntSize(800, 390), IntSize(390, 800))) {
            assertEquals(390, size.layoutWidth(true))
            assertEquals(size.width, size.layoutWidth(false))
        }
        assertEquals(0, IntSize.Zero.layoutWidth(true))
        assertEquals(650, IntSize(900, 650).layoutWidth(true))
    }

    private class Window : SkikoWindow {
        override val useShortEdge = true
        override fun haptic(feel: HapticFeel) = Unit
        val themes = mutableListOf<Boolean>()
        val leases = mutableSetOf<Int>()
        var count = 0
        override fun setSystemBars(darkTheme: Boolean) { themes.add(darkTheme) }
        override fun acquireScreenOn(): () -> Unit {
            val id = ++count
            leases.add(id)
            return { assertTrue(leases.remove(id)) }
        }
    }

    private class EmptyTree : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) {}
        override fun insertBottomUp(index: Int, instance: Unit) {}
        override fun remove(index: Int, count: Int) {}
        override fun move(from: Int, to: Int, count: Int) {}
        override fun onClear() {}
    }

    @Test fun independentOwnersReleaseOnDisableWindowReplacementAndDisposal() = runBlocking {
        val recomposer = Recomposer(coroutineContext)
        val composition = Composition(EmptyTree(), recomposer)
        val a = Window()
        val b = Window()
        suspend fun render(window: Window?, first: Boolean, dark: Boolean) {
            composition.setContent {
                CompositionLocalProvider(LocalSkikoWindow provides window) {
                    PlatformSystemBars(dark)
                    KeepScreenOn(first)
                    KeepScreenOn(true)
                }
            }
            yield()
        }
        try {
            render(null, true, true)
            render(a, true, false)
            render(a, true, false)
            assertEquals(setOf(1, 2), a.leases)
            assertEquals(listOf(false), a.themes)
            render(a, false, true)
            assertEquals(setOf(2), a.leases)
            assertEquals(listOf(false, true), a.themes)
            render(b, false, true)
            assertTrue(a.leases.isEmpty())
            assertEquals(setOf(1), b.leases)
            assertEquals(listOf(true), b.themes)
        } finally {
            composition.dispose()
            recomposer.cancel()
        }
        assertTrue(b.leases.isEmpty())
    }
}

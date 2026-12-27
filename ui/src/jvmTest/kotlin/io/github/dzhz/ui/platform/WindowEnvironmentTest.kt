package io.github.dzhz.ui.platform

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import io.github.dzhz.ui.glass.live.glassSystemFontWeight
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.LocalInputProfile
import io.github.dzhz.ui.input.LocalPlatformInputProfile
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalSystemSeed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class WindowEnvironmentTest {
    @Test fun onlyRestorePrivacyWeEnabledAfterTheLastOwnerLeaves() {
        val changes = mutableListOf<Boolean>()
        val window = WindowPrivacy({ false }) { changes.add(it) }
        val first = window.acquire()
        val second = window.acquire()
        first()
        first()
        assertTrue(window.requested)
        assertEquals(listOf(true), changes)
        second()
        assertFalse(window.requested)
        assertEquals(listOf(true, false), changes)
        for (prior in listOf(null, true)) {
            WindowPrivacy({ prior }) { error("Cannot change a protected or unknown window") }.acquire()()
        }
    }

    @Test fun deniedPrivacyStillSuppressesSnapshotsAndDoesNotRestore() {
        val calls = mutableListOf<Boolean>()
        val denied = WindowPrivacy({ false }) { calls.add(it); false }
        val release = denied.acquire()
        assertTrue(denied.requested)
        release()
        assertFalse(denied.requested)
        assertEquals(listOf(true), calls)
    }

    @Test fun pressureShrinksAnExistingCacheButRespectsExplicitBudgets() {
        val cache = BitmapLruCache()
        val explicit = BitmapLruCache(1)
        val bitmap = ImageBitmap(1024, 1024)
        try {
            skiaLowMemory = false
            for (key in listOf("a", "b", "c")) cache[key] = bitmap
            assertSame(bitmap, cache["a"])
            skiaLowMemory = true
            assertNull(cache["b"])
            assertSame(bitmap, cache["c"])
            assertSame(bitmap, cache["a"])
            explicit["only"] = bitmap
            assertSame(bitmap, explicit["only"])
        } finally {
            skiaLowMemory = false
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun themeFollowsWindowUnlessOverridden() {
        val changed = mutableStateOf(false)
        var accent = Color.Unspecified
        var override = Color.Unspecified
        var weight = 0
        var input = InputProfile.Touch
        val scene = ImageComposeScene(16, 16) {
            val next = changed.value
            CompositionLocalProvider(
                LocalSystemSeed provides if (next) Color.Red else Color.Blue,
                LocalPlatformInputProfile provides if (next) InputProfile.Pointer else InputProfile.Touch,
                LocalSystemFontWeightScale provides if (next) 1.4f else Float.NaN,
            ) {
                DzhzTheme(dark = false, dynamicColor = true) {
                    accent = DzhzTheme.colors.accent
                    input = LocalInputProfile.current
                    weight = glassSystemFontWeight(500)
                }
                DzhzTheme(dark = false, dynamicColor = true, seed = Color.Green, inputProfile = InputProfile.Touch) {
                    override = DzhzTheme.colors.accent
                    assertEquals(InputProfile.Touch, LocalInputProfile.current)
                }
            }
        }
        try {
            scene.render(0).close()
            val before = accent
            assertEquals(InputProfile.Touch, input)
            assertEquals(500, weight)
            changed.value = true
            Snapshot.sendApplyNotifications()
            scene.render(16_000_000L).close()
            assertNotEquals(before, accent)
            assertEquals(Color.Green, override)
            assertEquals(InputProfile.Pointer, input)
            assertEquals(700, weight)
        } finally {
            scene.close()
        }
    }
}

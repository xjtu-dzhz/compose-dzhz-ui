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

    @Test fun hostRequestOutlivesTheLastSensitiveContent() {
        var host: Boolean? = false
        val changes = mutableListOf<Boolean>()
        var mode = false
        val window = WindowPrivacy({ mode }, { host }) { mode = it; changes.add(it) }
        val release = window.acquire()
        assertEquals(true, window.protectionConfirmed)
        host = true
        window.sync()
        release()
        assertTrue(window.requested)
        assertEquals(listOf(true), changes)
        host = false
        window.sync()
        assertFalse(window.requested)
        assertEquals(listOf(true, false), changes)
    }

    @Test fun hostOwnedPrivacyIsNeverWrittenEvenOnHandoff() {
        var host: Boolean? = null
        val changes = mutableListOf<Boolean>()
        val window = WindowPrivacy({ false }, { host }) { changes.add(it) }
        val release = window.acquire()
        assertTrue(window.requested)
        assertTrue(changes.isEmpty())
        host = false
        window.sync()
        host = null
        release()
        assertEquals(listOf(true), changes)
    }

    @Test fun aQueuedCaptureCannotReadPixelsAfterAnyPrivacyRequest() {
        var host = false
        val window = WindowPrivacy({ null }, { host }) { error("No privacy permission") }
        val initial = checkNotNull(window.capturePermit)
        assertEquals(1, window.capture(initial) { 1 })
        val release = window.acquire()
        assertNull(window.capture(initial) { error("Sensitive content") })
        release()
        assertNull(window.capture(initial) { error("Stale permit") })
        val next = checkNotNull(window.capturePermit)
        host = true
        assertNull(window.capture(next) { error("Host already requested protection") })
        window.sync()
        assertNull(window.capturePermit)
        host = false
        window.sync()
        assertNull(window.capture(next) { error("Stale host permit") })
        assertEquals(2, window.capture(checkNotNull(window.capturePermit)) { 2 })
    }

    @Test fun requestedWindowWaitsForConfirmationAndRecoversAfterAReadFailure() {
        var host = true
        var mode: Boolean? = null
        val writes = mutableListOf<Boolean>()
        val window = WindowPrivacy({ mode }, { host }) {
            writes.add(it)
            mode = it
            true
        }
        assertFalse(window.canShowWindow)
        window.sync()
        assertEquals(false, window.protectionConfirmed)
        assertFalse(window.canShowWindow)
        assertTrue(writes.isEmpty())
        mode = false
        window.sync()
        assertEquals(true, window.protectionConfirmed)
        assertTrue(window.canShowWindow)
        assertTrue(window.canDrawSensitive)
        host = false
        window.sync()
        assertEquals(listOf(true, false), writes)
        assertNull(window.protectionConfirmed)
        assertTrue(window.canShowWindow)
    }

    @Test fun failedSetterCannotBeConfirmedByAStaleLocalFlag() {
        var mode = false
        var success = false
        val window = WindowPrivacy({ mode }) { mode = it; success }
        val release = window.acquire()
        assertTrue(mode)
        window.sync()
        assertFalse(window.canDrawSensitive)
        assertTrue(window.canShowWindow)
        assertNull(window.capturePermit)
        assertEquals(false, window.protectionConfirmed)
        assertTrue(mode)
        success = true
        window.sync()
        assertTrue(window.canDrawSensitive)
        release()
        assertFalse(mode)
    }

    @Test fun failedReleaseKeepsTheWindowPrivateUntilTheRetryIsConfirmed() {
        var mode = false
        var allowRelease = false
        var attempts = 0
        val window = WindowPrivacy({ mode }) {
            if (!it) attempts++
            mode = it
            it || allowRelease
        }
        val release = window.acquire()
        release()
        assertTrue(window.releasePending)
        assertNull(window.capturePermit)
        assertNull(window.protectionConfirmed)
        allowRelease = true
        window.sync()
        assertEquals(2, attempts)
        assertFalse(window.releasePending)
        assertTrue(window.capturePermit != null)
    }

    @Test fun windowStillOwnsProtectionWhenTheContentIsRecreated() {
        var host = true
        var mode = false
        val writes = mutableListOf<Boolean>()
        val window = WindowPrivacy({ mode }, { host }) {
            writes.add(it)
            mode = it
            true
        }
        window.sync()
        val dispose = window.acquire()
        dispose()
        window.sync()
        assertTrue(window.canShowWindow)
        assertTrue(mode)
        host = false
        window.sync()
        assertFalse(mode)
        assertEquals(listOf(true, false), writes)
    }

    @Test fun manualSyncCanReleaseAfterAllDelayedRetriesFail() {
        var mode = false
        var available = true
        val window = WindowPrivacy({ mode }) {
            if (available) mode = it
            available
        }
        val release = window.acquire()
        available = false
        release()
        repeat(3) { window.sync() }
        assertTrue(window.releasePending)
        assertNull(window.capturePermit)
        available = true
        window.sync()
        assertFalse(mode)
        assertFalse(window.releasePending)
        assertTrue(window.capturePermit != null)
    }

    @Test fun pendingReleaseIsCancelledByANewRequest() {
        val writes = mutableListOf<Boolean>()
        var mode = false
        val window = WindowPrivacy({ mode }) {
            writes.add(it)
            if (it) mode = true
            it
        }
        window.acquire()()
        assertTrue(window.releasePending)
        val release = window.acquire()
        assertFalse(window.releasePending)
        assertTrue(window.canDrawSensitive)
        assertEquals(listOf(true, false, true), writes)
        release()
    }

    @Test fun successfulSetterStillNeedsReadbackAndRestoresOnRelease() {
        val writes = mutableListOf<Boolean>()
        val window = WindowPrivacy({ false }) { writes.add(it) }
        val release = window.acquire()
        assertEquals(false, window.protectionConfirmed)
        assertFalse(window.canDrawSensitive)
        release()
        assertEquals(listOf(true, false), writes)
    }

    @Test fun hostExclusiveWindowNeverCapturesOrReusesOldFrames() {
        var host: Boolean? = false
        val window = WindowPrivacy({ error("Host owns the switch") }, { host }) { error("Unexpected write") }
        val first = checkNotNull(window.capturePermit)
        host = null
        assertNull(window.capturePermit)
        assertNull(window.capture(first) { error("Window handed off") })
        window.sync()
        val release = window.acquire()
        assertTrue(window.canDrawSensitive)
        assertNull(window.protectionConfirmed)
        release()
        assertNull(window.capturePermit)
        host = false
        window.sync()
        assertNull(window.capture(first) { error("Old permit") })
        assertEquals(1, window.capture(checkNotNull(window.capturePermit)) { 1 })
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

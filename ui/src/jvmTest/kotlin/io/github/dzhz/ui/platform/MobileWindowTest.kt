package io.github.dzhz.ui.platform

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.github.dzhz.ui.HapticFeel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MobileWindowTest {
    private class Host : HapticFeedback {
        val haptics = mutableListOf<HapticFeedbackType>()
        val icons = mutableListOf<Boolean>()
        val screen = mutableListOf<Boolean>()
        var awake: Boolean? = false
        var allowChange = true
        val window = MobileWindow(this, { icons.add(it) }, { awake }) {
            screen.add(it)
            if (allowChange) awake = it
            allowChange
        }

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            haptics.add(hapticFeedbackType)
        }
    }

    @Test fun overlappingPagesRestoreTheLatestTheme() {
        val host = Host()
        with(host.window) {
            setVisible(true)
            setSystemBars(false)
            val a = acquireLightStatusBarIcons()
            val b = acquireLightStatusBarIcons()
            a()
            a()
            assertEquals(listOf(false, true), host.icons)
            setSystemBars(true)
            b()
            assertTrue(host.icons.last())
            setSystemBars(false)
            assertEquals(false, host.icons.last())
        }
    }

    @Test fun respectHostManagedBarsAndReapplyOnReturn() {
        val host = Host()
        with(host.window) {
            setVisible(true)
            acquireLightStatusBarIcons().invoke()
            assertTrue(host.icons.isEmpty())
            setSystemBars(false)
            setVisible(false)
            setSystemBars(true)
            assertEquals(listOf(false), host.icons)
            setVisible(true)
            setSystemBars(true)
            assertEquals(listOf(false, true), host.icons)
        }
    }

    @Test fun backgroundSuspendsOnlyLiveRequests() {
        val host = Host()
        with(host.window) {
            val first = acquireScreenOn()
            assertTrue(host.screen.isEmpty())
            setVisible(true)
            val second = acquireScreenOn()
            first()
            first()
            assertEquals(listOf(true), host.screen)
            setVisible(false)
            setVisible(true)
            setVisible(false)
            second()
            setVisible(true)
            assertEquals(listOf(true, false, true, false), host.screen)
        }
    }

    @Test fun neverDisableAnExistingUnknownOrFailedScreenOnRequest() {
        val host = Host()
        host.window.setVisible(true)
        for (value in listOf(true, null)) {
            host.awake = value
            host.window.acquireScreenOn().invoke()
        }
        assertTrue(host.screen.isEmpty())
        host.awake = false
        host.allowChange = false
        host.window.acquireScreenOn().invoke()
        assertEquals(listOf(true), host.screen)
    }

    @Test fun feedbackUsesTheCurrentWindowOnlyWhileVisible() {
        val host = Host()
        host.window.haptic(HapticFeel.CLICK)
        host.window.setVisible(true)
        for (feel in HapticFeel.entries) host.window.haptic(feel)
        host.window.setVisible(false)
        host.window.haptic(HapticFeel.SUCCESS)
        assertEquals(listOf(
            HapticFeedbackType.SegmentTick, HapticFeedbackType.ContextClick,
            HapticFeedbackType.SegmentFrequentTick, HapticFeedbackType.Confirm, HapticFeedbackType.Reject,
        ), host.haptics)
    }
}

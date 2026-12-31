package io.github.dzhz.ui.input

import androidx.compose.runtime.DisposableEffect
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class InputSceneTest {
    @Test fun failureReachesTheCallerAfterDisposalOnTheEventThread() {
        val failure = AssertionError("input failed")
        var disposedOnEdt = false
        val thrown = assertFailsWith<AssertionError> {
            InputScene.run(InputProfile.Touch, {
                DisposableEffect(Unit) {
                    assertTrue(SwingUtilities.isEventDispatchThread())
                    onDispose { disposedOnEdt = SwingUtilities.isEventDispatchThread() }
                }
            }) {
                assertTrue(SwingUtilities.isEventDispatchThread())
                throw failure
            }
        }
        assertSame(failure, thrown)
        assertTrue(disposedOnEdt)
    }

    @Test fun alreadyOnTheEventThreadRunsInline() {
        SwingUtilities.invokeAndWait {
            val caller = Thread.currentThread()
            InputScene.run(InputProfile.Touch, {}) {
                assertSame(caller, Thread.currentThread())
            }
        }
    }
}

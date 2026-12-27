package io.github.dzhz.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.platform.WindowPrivacy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OverlayPrivacyTest {
    @Test fun siblingOverlayWaitsForProtection() = dialog(ownWindow = false)

    @Test fun separateDialogWaitsForProtection() = dialog(ownWindow = true)

    private fun dialog(ownWindow: Boolean) {
        var active = false
        var allowed = false
        var draws = 0
        val privacy = WindowPrivacy({ active }) {
            if (allowed) active = it
            allowed
        }
        val release = privacy.acquire()
        val visible = mutableStateOf(true)
        InputScene.run(InputProfile.Touch, {
            val body: @androidx.compose.runtime.Composable () -> Unit = {
                CompositionLocalProvider(LocalOverlayPrivacy provides privacy) {
                    RoundDialog(visible.value, {}, "敏感弹层") {
                        Box(Modifier.size(42.dp).drawWithContent { draws++; drawContent() })
                    }
                }
            }
            if (ownWindow) body() else OverlayHost { body() }
        }) {
            advance(900)
            framePixels()
            assertEquals(0, draws)
            allowed = true
            privacy.sync()
            advance(300)
            framePixels()
            assertTrue(draws > 0)
            active = false
            allowed = false
            privacy.sync()
            draws = 0
            advance(100)
            framePixels()
            assertEquals(0, draws)
            visible.value = false
            advance(900)
        }
        release()
    }
}

package io.github.dzhz.ui.controls

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class LikeButtonTest {
    @Test fun feedbackRequiresAnAcceptedToggleAndDoesNotLeakIntoRefreshes() {
        var liked by mutableStateOf(false)
        var accept = false
        var attempts = 0
        val ticks = mutableListOf<HapticFeedbackType>()
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) { ticks += hapticFeedbackType }
        }
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                LikeButton(liked, 3, { attempts++; if (accept) liked = !liked }, vertical = true)
            }
        }) {
            val at = Offset(22f, 24f)
            touchDown(at); touchUp(at); advance(100)
            assertEquals(1, attempts)
            assertEquals(emptyList(), ticks)
            liked = true
            advance(400)
            assertEquals(emptyList(), ticks)
            accept = true
            repeat(2) { touchDown(at); touchUp(at); advance(100) }
            assertEquals(listOf(HapticFeedbackType.ToggleOff, HapticFeedbackType.ToggleOn), ticks)
            touchDown(at); touchMove(Offset(180f, 190f)); touchUp(at)
            advance(300)
            assertEquals(3, attempts)
            assertEquals(2, ticks.size)
        }
    }
}

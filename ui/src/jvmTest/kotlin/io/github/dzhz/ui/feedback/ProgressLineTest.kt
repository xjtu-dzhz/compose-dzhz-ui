package io.github.dzhz.ui.feedback

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals

class ProgressLineTest {
    /** 走满以后折成对勾；要收起的连高度一起收掉，又开始时再长回来。 */
    @Test fun progressFinishesAndRestarts() {
        var progress by mutableStateOf<Float?>(null)
        var paused by mutableStateOf(false)
        val tall = IntArray(2)
        InputScene.run(InputProfile.Touch, {
            Column {
                ProgressLine(progress, Modifier.onSizeChanged { tall[0] = it.height }, flowing = true, paused = paused, whenDone = LineEnd.Leave)
                ProgressLine(progress, Modifier.onSizeChanged { tall[1] = it.height }, whenDone = LineEnd.Tick)
            }
        }) {
            advance(600)
            for (step in listOf<Float?>(0.1f, 0.6f, null, 0.8f, 1f)) { progress = step; advance(500) }
            assertEquals(6, tall[0])
            advance(4000)
            assertEquals(listOf(0, 20), tall.toList())
            progress = 0.2f; paused = true; advance(1500)
            assertEquals(listOf(6, 6), tall.toList())
        }
    }
}

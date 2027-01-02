package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class CodePictureTest {
    /** 格子宽不是整像素（200 / 31）时，连成一片的黑格中间没有浅色的缝。 */
    @Test fun neighbouringDotsLeaveNoSeam() = InputScene.run(InputProfile.Touch, {
        CodePicture(CodeDots(29, 29) { _, _ -> true }, Modifier.size(200.dp))
    }) {
        val pixels = framePixels()
        val pale = (10 until 190).sumOf { y -> (10 until 190).count { x -> pixels[(y * 400 + x) * 4].toInt() != 0 } }
        assertEquals(0, pale)
    }
}

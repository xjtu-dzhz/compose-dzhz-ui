package io.github.dzhz.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScanFrameTest {
    /** 画出来的亮框和 [scanFrameRect] 算的是同一块：识别按这个矩形裁，对不上就会扫到框外的码。 */
    @Test fun litAreaMatchesTheRect() {
        val frame = scanFrameRect(Size(400f, 300f), 0.5f)
        assertEquals(Rect(125f, 75f, 275f, 225f), frame)
        InputScene.run(InputProfile.Touch, { Box(Modifier.size(400.dp, 300.dp).background(Color.White)) { ScanFrame(share = 0.5f) } }) {
            val y = frame.center.y.toInt()
            assertTrue(luminance(frame.left.toInt() + 6, y) > 0.95f)
            assertTrue(luminance(frame.right.toInt() - 6, y) > 0.95f)
            assertTrue(luminance(frame.left.toInt() - 6, y) < 0.4f)
            assertTrue(luminance(frame.right.toInt() + 6, y) < 0.4f)
        }
    }
}

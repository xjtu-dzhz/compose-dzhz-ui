package io.github.dzhz.ui.theme

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toArgb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DominantColorTest {
    private fun picture(width: Int, height: Int, vararg parts: Pair<Rect, Color>) = ImageBitmap(width, height).also {
        val canvas = Canvas(it)
        for ((area, color) in parts) canvas.drawRect(area, Paint().apply { this.color = color })
    }

    /** 灰底占大半、鲜艳的只有一小块，取鲜艳的那块；大图隔着点取也一样。 */
    @Test fun vividPartWinsOverLargerGray() {
        val orange = Color(0xFFFF8A1F)
        for (side in listOf(60, 1200)) {
            val s = side.toFloat()
            val image = picture(side, side, Rect(0f, 0f, s, s) to Color(0xFF808080), Rect(0f, 0f, s * 0.35f, s) to orange)
            assertEquals(orange.toArgb(), image.dominantColor()?.toArgb(), "$side")
        }
    }

    @Test fun transparentPartsDoNotCount() {
        assertNull(ImageBitmap(20, 20).dominantColor())
        val green = Color(0xFF34B862)
        assertEquals(green.toArgb(), picture(20, 20, Rect(0f, 0f, 3f, 3f) to green).dominantColor()?.toArgb())
    }
}

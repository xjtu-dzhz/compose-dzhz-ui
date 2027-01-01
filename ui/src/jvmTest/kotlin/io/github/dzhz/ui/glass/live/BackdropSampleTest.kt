package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap

@OptIn(ExperimentalComposeUiApi::class)
class BackdropSampleTest {
    @Test fun childRepaintsWithoutRerecordingButMovingAndReplacingTheSourceRefreshesTheSample() {
        var color by mutableStateOf(Color.Red)
        var x by mutableIntStateOf(0)
        var generation by mutableIntStateOf(1)
        var tick by mutableIntStateOf(0)
        var target by mutableStateOf<LayoutCoordinates?>(null)
        val sample = BackdropSample()
        var recorded = -1L
        var recordings = 0
        val scene = ImageComposeScene(80, 80, Density(1f)) {
            val backdrop = rememberGlassBackdrop(sampleOnly = true)
            backdrop.base = Color.Black
            val result = rememberGraphicsLayer()
            Box(Modifier.fillMaxSize()) {
                if (generation != 0) key(generation) {
                    val page = rememberGlassBackdrop(sampleOnly = true)
                    DisposableEffect(page) {
                        backdrop.addSubstitute(page)
                        onDispose { backdrop.removeSubstitute(page) }
                    }
                    Canvas(Modifier.fillMaxSize().offset { IntOffset(x, 0) }.glassBackdrop(page)) {
                        drawRect(color)
                    }
                }
                Canvas(Modifier.fillMaxSize().onGloballyPositioned { target = it }) {
                    tick // 模拟改变光照，要求每帧都重新检查采样源。
                    val coordinates = target ?: return@Canvas
                    sample.update(backdrop, coordinates)
                    if (recorded != sample.revision) {
                        result.record { sample.draw(this) }
                        recorded = sample.revision
                        recordings++
                    }
                    drawLayer(result)
                }
            }
        }
        try {
            fun check(left: Color, center: Color) {
                repeat(2) { scene.render(++tick * 16_000_000L).close() }
                scene.render(++tick * 16_000_000L).use { image ->
                    Bitmap.makeFromImage(image).use { bitmap ->
                        assertEquals(left.toArgb(), bitmap.getColor(5, 40))
                        assertEquals(center.toArgb(), bitmap.getColor(40, 40))
                    }
                }
            }
            check(Color.Red, Color.Red)
            val first = recordings
            color = Color.Blue
            check(Color.Blue, Color.Blue)
            assertEquals(first, recordings)
            x = 12
            check(Color.Black, Color.Blue)
            x = 0
            check(Color.Blue, Color.Blue)
            assertTrue(recordings >= first + 2)
            generation = 0
            check(Color.Black, Color.Black)
            generation = 2
            color = Color.Green
            check(Color.Green, Color.Green)
            generation = 3
            color = Color.Red
            check(Color.Red, Color.Red)
        } finally {
            scene.close()
        }
    }
}

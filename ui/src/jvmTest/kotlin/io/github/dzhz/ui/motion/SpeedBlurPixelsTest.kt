package io.github.dzhz.ui.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.skia.Bitmap
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertTrue

class SpeedBlurPixelsTest {
    /** 甩着的每一帧里内容都在：糊归糊，不能变空。 */
    @Test fun contentStaysVisibleWhileFlying() {
        val list = LazyListState()
        val scene = ImageComposeScene(200, 400, Density(1f), coroutineContext = kotlinx.coroutines.Dispatchers.Unconfined) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                LazyColumn(Modifier.fillMaxSize().speedBlur(list), list) {
                    items(400) { Box(Modifier.fillMaxWidth().height(40.dp).background(if (it % 2 == 0) Color.White else Color.Red)) }
                }
            }
        }
        try {
            val seen = mutableListOf<Float>()
            var time = 0L
            scene.render(time).close()
            val job = CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch { list.scroll { repeat(30) { scrollBy(90f); kotlinx.coroutines.yield(); hold.receive() } } }
            repeat(30) {
                time += 16_000_000
                val image = scene.render(time)
                val pixels = Bitmap.makeFromImage(image).asComposeImageBitmap().toPixelMap()
                seen += (0 until 400 step 7).count { y -> pixels[100, y].red > 0.4f } / 58f
                image.close()
                hold.trySend(Unit)
            }
            job.cancel()
            assertTrue(seen.min() > 0.9f, "每帧看得见的比例 $seen")
        } finally { scene.close() }
    }

    private val hold = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.UNLIMITED)
}

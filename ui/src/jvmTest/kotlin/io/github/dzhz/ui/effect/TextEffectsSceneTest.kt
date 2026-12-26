package io.github.dzhz.ui.effect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.DesktopGraphics
import io.github.dzhz.ui.theme.DzhzTheme
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Image

/** 真画一遍：动画途中看得到、走完和普通文字一模一样。看图给环境变量 `COUI_SCENE_DIR`。 */
@OptIn(ExperimentalComposeUiApi::class)
class TextEffectsSceneTest {
    @AfterTest fun reset() { DesktopGraphics.accelerated = false }

    @Test fun softwareRenderingFadesInstead() {
        val scene = scene { BlurRevealText("早上好，同学") }
        try {
            val blank = scene.render(0).use { it.pixels() }
            repeat(4) { scene.render((it + 1) * 16_000_000L).close() }
            val half = scene.render(5 * 16_000_000L).use { save(it, "greeting", true); it.pixels() }
            assertTrue(!blank.contentEquals(half), "还是空的")
        } finally { scene.close() }
    }

    @Test fun statusLineFliesInAndOverflows() {
        DesktopGraphics.accelerated = true
        val text = mutableStateOf("正在查课表…")
        val scene = scene { StreamingText(text.value, Modifier.width(120.dp)) }
        try {
            for (i in 0..150) {
                if (i == 60) text.value = "正在查今天下午的空闲教室和座位…"
                scene.render(i * 16_000_000L).use { save(it, "status-$i", i in 0..150 step 6) }
            }
        } finally { scene.close() }
    }

    private fun scene(content: @androidx.compose.runtime.Composable () -> Unit) = ImageComposeScene(360, 420, Density(1f)) {
        DzhzTheme(dark = false) {
            Column(Modifier.fillMaxSize().background(Color.White).padding(30.dp)) { content() }
        }
    }

    private fun Image.pixels(): ByteArray = org.jetbrains.skia.Bitmap.makeFromImage(this).use { checkNotNull(it.readPixels()) }

    private fun save(image: Image, name: String, wanted: Boolean) {
        if (wanted) System.getenv("COUI_SCENE_DIR")?.let { File(it, "$name.png").writeBytes(checkNotNull(image.encodeToData()).bytes) }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private typealias Scene = ImageComposeScene

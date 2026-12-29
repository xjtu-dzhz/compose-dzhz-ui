package io.github.dzhz.ui.markdown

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
class StreamedMarkdownTest {
    @AfterTest fun reset() { DesktopGraphics.accelerated = false }

    private val answer = "今天第一节是**高等数学**，在主楼 A-203。\n\n- 带上作业\n- 课后去图书馆还书\n\n`Ctrl+R` 可以刷新课表，这一段故意写长一点，看看换行以后新来的字是不是还从原来的位置冒出来。"

    @Test fun streamedAnswerEndsUpLikeAPlainOne() {
        DesktopGraphics.accelerated = true
        val text = mutableStateOf("")
        val streamed = scene { MarkdownText(text.value, DzhzTheme.colors.ink, reveal = true) }
        val plain = scene { MarkdownText(answer, DzhzTheme.colors.ink) }
        try {
            var now = 0L
            fun Scene.frame(): Image { now += 16; return render(now * 1_000_000) }
            for (end in 3..answer.length step 3) { text.value = answer.take(end); streamed.frame().use { save(it, "answer-$end", end % 30 == 0) } }
            text.value = answer
            repeat(60) { streamed.frame().close() }
            plain.frame().close()
            streamed.frame().use { a -> plain.frame().use { b -> assertContentEquals(b.pixels(), a.pixels()) } }
        } finally { streamed.close(); plain.close() }
    }

    @Test fun replacedDocumentNeverShowsAnUnrelatedBackgroundResult() {
        val text = mutableStateOf("开头")
        var shown: List<MdBlock>? = null
        val page = scene {
            val blocks = rememberMarkdownBlocks(text.value, true)
            androidx.compose.runtime.SideEffect { shown = blocks }
        }
        try {
            page.render(0L).close()
            val first = "开头" + "旧".repeat(5000)
            text.value = first
            page.render(16_000_000L).close()
            val replacement = "新文档".repeat(2000)
            text.value = replacement
            val expected = parseBlocks(replacement)
            for (frame in 2..250) {
                page.render(frame * 16_000_000L).close()
                if (shown == expected) return
                kotlin.test.assertNull(shown)
                Thread.sleep(4)
            }
            kotlin.test.fail("未收到最新文档")
        } finally { page.close() }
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

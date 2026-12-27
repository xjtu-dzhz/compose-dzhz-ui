package io.github.dzhz.ui.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.LocalPageWallpaper
import io.github.dzhz.ui.background.PageWallpaper
import io.github.dzhz.ui.skin.AppSkin
import io.github.dzhz.ui.skin.SkinWallpaper
import io.github.dzhz.ui.skin.TestSkin
import io.github.dzhz.ui.theme.DzhzTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.jetbrains.skia.Image

/** 四种状态都接上了主题的图。离屏渲染，不开窗口；想看图时给环境变量 `COUI_SCENE_DIR` 指一个目录。 */
@OptIn(ExperimentalComposeUiApi::class)
class PageStateRenderTest {
    @Test fun everyStateFollowsTheTheme() {
        val states = mapOf<String, @Composable () -> Unit>(
            "loading" to { LoadingState("正在加载…") },
            "empty" to { EmptyState("今天一节课都没有", "好好休息") },
            "error" to { ErrorState("无法连接到服务器，请检查网络", onRetry = {}) },
            "closed" to { ClosedState("未到预约时间", onRefresh = {}) },
        )
        for ((name, content) in states) {
            val plain = render("state-$name", dark = false, content)
            val themed = render("state-$name-cat", dark = false, content, TestSkin)
            render("state-$name-cat-dark", dark = true, content, TestSkin)
            assertFalse(plain.contentEquals(themed), "$name 没跟着主题变")
        }
    }

    @Test fun compactStates() {
        render("state-compact-cat", dark = false, skin = TestSkin, content = {
            Column {
                ErrorState("提交记录没拉到", onRetry = {}, compact = true)
                EmptyState("这个榜还是空的", "打一局就是第一名", compact = true)
            }
        })
    }

    /** 整页的提示直接写在壁纸上，字要换成深的；卡片里的紧凑提示和主题自带的背景不变。 */
    @Test fun onlyFullPageTextChangesOnUserWallpaper() {
        val own = PageWallpaper("test", 0)
        val system = PageWallpaper("", 0, system = true)
        val skin = PageWallpaper("", 0, skin = SkinWallpaper(listOf(Color.White, Color.Black)))
        fun draw(wallpaper: PageWallpaper?, compact: Boolean = false) = render("state-wallpaper", dark = true, {
            CompositionLocalProvider(LocalPageWallpaper provides wallpaper) { EmptyState("没有找到结果", "换个关键词再试试", compact = compact) }
        })
        val plain = draw(null)
        assertTrue(plain.contentEquals(draw(skin)))
        assertFalse(plain.contentEquals(draw(system)))
        assertTrue(draw(system).contentEquals(draw(own)))
        assertTrue(draw(null, compact = true).contentEquals(draw(system, compact = true)))
    }

    @Test fun artKeepsStatesTheSameSize() {
        assertEquals(118.dp, artWidth(aspect = 2f, compact = false))
        assertEquals(84.dp, artWidth(aspect = 1f, compact = false))
        assertTrue(artWidth(1f, compact = true) < artWidth(1f, compact = false))
    }

    private fun render(name: String, dark: Boolean, content: @Composable () -> Unit, skin: AppSkin? = null): ByteArray {
        val scene = ImageComposeScene(780, 640, Density(2f)) {
            DzhzTheme(dark = dark, skin = skin) {
                Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page)) { content() }
            }
        }
        try {
            // 加载态等 150ms 才淡入，多走几帧
            var image: Image = scene.render(0)
            for (i in 1..40) image = scene.render(i * 16_000_000L)
            Thread.sleep(200)
            for (i in 41..80) image = scene.render(i * 16_000_000L)
            val png = image.encodeToData()!!.bytes
            System.getenv("COUI_SCENE_DIR")?.let { File(it, "$name.png").writeBytes(png) }
            return png
        } finally {
            scene.close()
        }
    }
}

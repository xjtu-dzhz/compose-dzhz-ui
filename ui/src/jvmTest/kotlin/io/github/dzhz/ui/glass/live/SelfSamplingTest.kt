package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.FadingBarSurface
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.base.recordGlass
import io.github.dzhz.ui.glass.base.rememberGlassLayer
import io.github.dzhz.ui.glass.softGlass
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * 控件画在自己采样的那一层里面时，图层会无限地画自己。
 * 出问题时不是断言失败，而是测试进程栈溢出、直接退出。
 */
@OptIn(ExperimentalComposeUiApi::class)
class SelfSamplingTest {
    @AfterTest fun reset() {
        DesktopGraphics.accelerated = false
    }

    /** 桌面和网页的首页进编辑态时，顶栏没有页面采样源。 */
    @Test fun topBarWithoutPageSourceDrawsItsButtons() = draw {
        FadingBarSurface(pageBackdrop = null) { GlassToolbarActionButton(onClick = {}) {} }
    }

    @Test fun glassControlInsideItsOwnSource() = draw {
        val source = rememberGlassBackdrop()
        Box(Modifier.fillMaxSize().glassBackdrop(source).background(Color.Gray)) {
            CompositionLocalProvider(LocalGlassToolbarBackdrop provides source) { GlassToolbarActionButton(onClick = {}) {} }
        }
    }

    @Test fun wallpaperGlassInsideItsOwnSource() = draw {
        val source = rememberGlassLayer()
        Box(Modifier.fillMaxSize().recordGlass(source).background(Color.Gray)) {
            Box(Modifier.size(40.dp).softGlass(source, 8.dp, Color.White, SolidColor(Color.White), dark = false))
        }
    }

    private fun draw(content: @Composable () -> Unit) {
        DesktopGraphics.accelerated = true
        val scene = ImageComposeScene(200, 200, Density(1f)) { DzhzTheme(dark = false) { content() } }
        try {
            repeat(8) { scene.render(it * 16_000_000L).close() }
        } finally {
            scene.close()
        }
    }
}

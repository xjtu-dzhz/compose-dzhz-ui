@file:OptIn(ExperimentalComposeUiApi::class)

package io.github.dzhz.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.OriginContentOverlay
import io.github.dzhz.ui.nav.TestPage
import io.github.dzhz.ui.nav.expandFromOrigin
import io.github.dzhz.ui.nav.rememberZoomOrigin
import io.github.dzhz.ui.overlay.LocalElementAnchor
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import io.github.dzhz.ui.nav.pageStackOf

/** 顶栏圆钮长成页面再收回来：按钮那块底一帧都不能丢。桌面用处理器画，走的是不采样的简化玻璃。 */
class ButtonMorphTest {
    @AfterTest fun reset() = ExpandOrigins.clear()

    // 导航的生命周期只能在界面线程上走
    @Test fun theButtonKeepsItsSurfaceOnEveryFrame() = javax.swing.SwingUtilities.invokeAndWait { play() }

    private fun play() {
        ExpandOrigins.clear()
        val stack = pageStackOf(TestPage.Main)
        var open: (() -> Unit)? = null
        val scene = ImageComposeScene(400, 800, Density(1f)) {
            DzhzTheme(dark = true) {
                NavDisplay(backStack = stack, onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) }) {
                    entry<TestPage.Main> {
                        Box(Modifier.fillMaxSize().background(Color.Black)) {
                            val origin = rememberZoomOrigin(CircleShape, round = true)
                            open = { origin.open(TestPage.Library) { ExpandOrigins.onPush(TestPage.Library, true); stack.add(TestPage.Library) } }
                            FadingBarSurface(null, backgroundAlpha = { 0f }) {
                                Box(Modifier.offset(330.dp, 40.dp).then(origin.modifier)) {
                                    CompositionLocalProvider(LocalElementAnchor provides origin.anchor) { GlassToolbarActionButton(onClick = {}) {} }
                                }
                            }
                        }
                    }
                    entry<TestPage.Library>(transition = expandFromOrigin(TestPage.Library::class, 40f)) { Box(Modifier.fillMaxSize().background(Color.Black)) }
                }
                // 面板的底色和页面一样黑：丢了按钮那块底，就只剩一片黑
                OriginContentOverlay(40f, Color.Black)
            }
        }
        var now = 0L
        val lost = mutableListOf<String>()
        var seen = 0
        fun frames(count: Int, phase: String, covered: Boolean = false) {
            var moved = !covered
            repeat(count) { i ->
                now += 8_333_333L
                val picture = scene.render(now).toComposeImageBitmap()
                val t = ExpandOrigins.contentTransition.value
                val grown = t?.grown ?: 0f
                if (t != null) moved = true
                // 整页还盖着：打开演完了，或返回还没开始
                if (grown > 0.12f || t == null && (stack.size > 1 || !moved)) return@repeat
                seen++
                // 圆钮里偏左的一点，避开图标的位置
                val at = t?.window ?: androidx.compose.ui.geometry.Rect(334f, 44f, 374f, 84f)
                val dot = picture.toPixelMap()[(at.center.x - at.width * 0.3f).toInt().coerceIn(0, 399), at.center.y.toInt().coerceIn(0, 799)]
                if (dot.luminance() < 0.01f) lost += "$phase 第 $i 帧（长到 $grown）"
            }
        }
        try {
            frames(5, "静止")
            assertNotNull(open)()
            frames(70, "打开")
            stack.removeAt(stack.lastIndex)
            frames(90, "收回", covered = true)
            assertTrue(seen > 20)
            assertEquals(emptyList(), lost, "按钮的底丢了")
        } finally {
            scene.close()
        }
    }
}

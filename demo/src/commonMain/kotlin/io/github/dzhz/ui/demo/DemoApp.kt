package io.github.dzhz.ui.demo

import io.github.dzhz.ui.demo.app.ShowApp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.nav.page
import io.github.dzhz.ui.theme.DzhzTheme

/** 嵌在官网里的样子：只有这一个控件。找不到 [id] 时给整个展示应用。 */
@Composable
fun DemoEmbed(id: String?, english: Boolean, dark: Boolean) {
    val demo = AllDemos.firstOrNull { it.id == id } ?: return ShowApp(english, dark)
    DzhzTheme(dark = dark, applySystemBars = false) {
        DemoLocale(english) {
            GlassWindow(glassEffectsSupported) { Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page)) { DemoStage(demo) } }
        }
    }
}

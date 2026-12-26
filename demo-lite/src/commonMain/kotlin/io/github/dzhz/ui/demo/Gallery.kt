package io.github.dzhz.ui.demo

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.TextSizes

/** 一页铺开；[only] 给了就只看那几个，用逗号隔开。 */
@Composable
internal fun Gallery(only: String?, english: Boolean, dark: Boolean) = DzhzTheme(dark = dark, applySystemBars = false) {
    DemoLocale(english) {
        GlassWindow(glassEffectsSupported) {
            Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page)) {
                val ids = only?.split(",")
                val shown = (PartDemos + LastDemos + NewDemos).withIndex().filter { ids == null || it.value.id in ids || ("last" in ids && it.value in LastDemos) || ("new" in ids && it.value in NewDemos) }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp), Arrangement.spacedBy(18.dp)) {
                        shown.forEach { (i, demo) ->
                            if (i != shown.first().index) Spacer(Modifier.height(34.dp))
                            Text("${i + 1}  ${tr(demo.zh, demo.en)}", fontSize = TextSizes.Title, fontWeight = FontWeight.Medium)
                            if (demo.full) Box(Modifier.fillMaxWidth().height(620.dp)) { demo.content() } else demo.content()
                        }
                        Spacer(Modifier.height(120.dp))
                    }
                }
            }
        }
    }
}

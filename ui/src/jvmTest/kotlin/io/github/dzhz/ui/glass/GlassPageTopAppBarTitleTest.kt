package io.github.dzhz.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.BackButton
import io.github.dzhz.ui.glass.live.ProvideGlassBackdrop
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class GlassPageTopAppBarTitleTest {
    private fun collectDescriptions(node: SemanticsNode, out: MutableList<String>) {
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.let(out::addAll)
        node.config.getOrNull(SemanticsProperties.Text)?.forEach { out.add(it.text) }
        node.children.forEach { collectDescriptions(it, out) }
    }

    @Test fun longCjkExpandedTitlesExposeFullContentDescription() {
        val titles = listOf("用户协议与免责声明", "WebDAV 云端备份")
        for (title in titles) {
            val scene = ImageComposeScene(366, 180, Density(1f)) {
                DzhzTheme(dark = false, applySystemBars = false) {
                    val backdrop = rememberGlassBackdrop()
                    ProvideGlassBackdrop(backdrop) {
                        Box(Modifier.width(366.dp)) {
                            GlassPageTopAppBar(
                                title = title,
                                largeTitle = title,
                                subtitle = null,
                                scrollBehavior = rememberGlassTopAppBarScrollBehavior(),
                                pageBackdrop = null,
                                pinned = false,
                                navigationIcon = { BackButton(onClick = {}) },
                            )
                        }
                    }
                }
            }
            try {
                scene.render(0L).close()
                val descriptions = mutableListOf<String>()
                scene.semanticsOwners.forEach { collectDescriptions(it.unmergedRootSemanticsNode, descriptions) }
                assertTrue(
                    title in descriptions,
                    "Expected full title '$title' in semantics, got: $descriptions",
                )
            } finally {
                scene.close()
            }
        }
    }
}

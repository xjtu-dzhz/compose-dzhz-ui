package io.github.dzhz.ui.markdown

import androidx.compose.foundation.layout.width
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class WideTableTest {
    /** 360 宽放 8 列：每列留够宽度，横着滑能看到最后一列。 */
    @Test fun manyColumnsScrollSideways() = table(8) { nodes ->
        val axis = assertNotNull(nodes.firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) })
        assertEquals(72f * 8 - 360f, axis.maxValue(), 1f)
        val cells = (1..8).map { nodes.cell("列$it") }
        assertTrue(cells.zipWithNext { a, b -> b.positionInRoot.x - a.positionInRoot.x }.all { it >= 70f })
    }

    @Test fun fewColumnsStillShareTheWidth() = table(4) { nodes ->
        assertNull(nodes.firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) })
        val cells = (1..4).map { nodes.cell("列$it") }
        assertEquals(87f, cells[1].positionInRoot.x - cells[0].positionInRoot.x, 1f)
        assertTrue(cells.last().let { it.positionInRoot.x + it.size.width } <= 360f)
    }

    private fun List<SemanticsNode>.cell(label: String) =
        first { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label } }

    private fun table(columns: Int, test: (List<SemanticsNode>) -> Unit) {
        fun row(cell: (Int) -> String) = (1..columns).joinToString("|", "|", "|", transform = cell)
        val text = listOf(row { "列$it" }, row { "---" }, row { "$it" }).joinToString("\n")
        val scene = ImageComposeScene(360, 300, Density(1f)) {
            DzhzTheme(dark = false) { MarkdownText(text, DzhzTheme.colors.ink, Modifier.width(360.dp)) }
        }
        try {
            repeat(5) { scene.render(it * 16_000_000L).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            test(scene.semanticsOwners.flatMap { all(it.unmergedRootSemanticsNode) })
        } finally {
            scene.close()
        }
    }
}

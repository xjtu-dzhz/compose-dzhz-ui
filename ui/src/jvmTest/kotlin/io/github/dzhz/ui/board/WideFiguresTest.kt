package io.github.dzhz.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.skin.SkinArt
import io.github.dzhz.ui.skin.SkinScene
import io.github.dzhz.ui.theme.Editorial
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WideFiguresTest {
    private val face = CardFace("a", SoftIcons.Home.duo, "Total", colors = CardColors.of(Color.Blue), onClick = {})

    @Test fun figureFitFollowsWidthScaleAndTextChanges() {
        val theme = SkinScene(Color.White, Color.White, SkinArt(Rect(0f, 0f, 10f, 10f), emptyList()))
        val current = mutableStateOf(face.copy(stat = "12345678", scene = theme))
        val narrow = mutableStateOf(false)
        val scale = mutableStateOf(1f)
        InputScene.run(InputProfile.Touch, {
            // 由当前平台的字体量出恰好放下 17sp 的卡宽，加上内容两侧留白和试排余量。
            val limit = rememberTextMeasurer().measure("12345678", Editorial.figure.copy(fontSize = 17.sp)).size.width + 28
            CompositionLocalProvider(LocalDensity provides Density(1f, scale.value)) {
                Box(Modifier.size(if (narrow.value) limit.dp else 280.dp, 128.dp)) {
                    val input = TileFaceInput(current.value.stat, emptyList(), null, true, Color.Red, Color.Black, Color.Gray, Color.Blue)
                    with(input) { FaceOfShape(CardShape.Wide, current.value, 2f) }
                }
            }
        }) {
            fun checkSize(expected: Float) {
                frame()
                val node = assertNotNull(findNode(assertNotNull(current.value.stat)))
                val read = assertNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(read(layouts))
                assertEquals(expected.sp, layouts.single().layoutInput.style.fontSize)
            }
            checkSize(19f)
            narrow.value = true
            checkSize(17f)
            current.value = current.value.copy(scene = null)
            checkSize(12.5f)
            current.value = current.value.copy(scene = theme)
            scale.value = 1.5f
            checkSize(12.5f)
            current.value = current.value.copy(stat = "2")
            checkSize(19f)
        }
    }

    /** 3×2 的左半边放不下大号数字时缩小，不截成省略号。 */
    @Test fun panoramaFigureShrinksInsteadOfTruncating() {
        val lines = listOf(CardLine("One", detail = "1"))
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.size(250.dp, 160.dp)) {
                val input = TileFaceInput("¥1284.50", lines, null, true, Color.Red, Color.Black, Color.Gray, Color.Blue)
                with(input) { FaceOfShape(CardShape.Panorama, face.copy(stat = "¥1284.50", lines = lines), 3f) }
            }
        }) {
            val read = assertNotNull(assertNotNull(findNode("¥1284.50")).config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(read(layouts))
            assertTrue(!layouts.single().isLineEllipsized(0))
        }
    }

    @Test fun anIncompleteLastRowKeepsItsColumnAndUsesCurrentLinks() {
        val entries = mutableStateOf(listOf("One", "Two", "Three"))
        val clicked = mutableListOf<String>()
        InputScene.run(InputProfile.Touch, {
            val lines = entries.value.map { CardLine(it, link = it) }
            val input = TileFaceInput(null, lines, { clicked += it }, false, Color.Red, Color.Black, Color.Gray, Color.Blue)
            Box(Modifier.size(360.dp)) {
                with(input) { FaceOfShape(CardShape.Board, face, 4f) }
            }
        }) {
            val first = assertNotNull(findNode("One")).boundsInRoot
            assertEquals(first.left, assertNotNull(findNode("Three")).boundsInRoot.left, 0.01f)
            assertEquals(first.width, assertNotNull(findNode("Three")).boundsInRoot.width, 0.01f)
            entries.value = listOf("Two", "Three", "Four")
            frame()
            assertNull(find("One"))
            click(assertNotNull(find("Four")))
            assertEquals(listOf("Four"), clicked)
        }
    }
}

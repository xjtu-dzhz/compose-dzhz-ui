package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.glass.live.GlassTextKind
import io.github.dzhz.ui.glass.live.Text as GlassText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 验证 [LocalTextDecorator] 覆盖 [Text] 三个重载与 [GlassText]，且不破坏原回调与字色传递。 */
class TextDecoratorTest {

    @Test
    fun stringOverloadAppliesDecorationAndChainsOnTextLayout() {
        var callerLayout: TextLayoutResult? = null
        var overlayLayout: TextLayoutResult? = null
        var overlayColor: Color? = null

        val decorator = object : TextDecorator {
            override fun decorate(text: String): DecoratedText? {
                if (!text.endsWith(" (?)")) return null
                return DecoratedText(
                    text = AnnotatedString(text.removeSuffix(" (?)")),
                    drawOverlay = { layout, color ->
                        overlayLayout = layout
                        overlayColor = color
                    },
                )
            }
        }

        render {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                Text(
                    text = "Xiaodai (?)",
                    color = Color.Red,
                    onTextLayout = { callerLayout = it },
                )
            }
        }

        assertEquals("Xiaodai", callerLayout?.layoutInput?.text?.text)
        assertNotNull(overlayLayout)
        assertEquals("Xiaodai", overlayLayout?.layoutInput?.text?.text)
        assertEquals(Color.Red, overlayColor)
    }

    @Test
    fun colorProducerOverloadReadsLiveColorInOverlay() {
        var overlayColor: Color? = null
        val producedColor = mutableStateOf(Color.Blue)

        val decorator = object : TextDecorator {
            override fun decorate(text: String) = DecoratedText(
                text = AnnotatedString(text.removeSuffix(" (?)")),
                drawOverlay = { _, color -> overlayColor = color },
            )
        }

        val scene = ImageComposeScene(width = 400, height = 200, density = Density(2f)) {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                Text(
                    text = "Live (?)",
                    color = ColorProducer { producedColor.value },
                )
            }
        }
        try {
            scene.render().close()
            assertEquals(Color.Blue, overlayColor)
            producedColor.value = Color.Magenta
            scene.render().close()
            assertEquals(Color.Magenta, overlayColor)
        } finally {
            scene.close()
        }
    }

    @Test
    fun annotatedStringOverloadMergesInlineContentAndPreservesFallback() {
        var callerLayout: TextLayoutResult? = null
        var overlayCalled = false

        val decorator = object : TextDecorator {
            override fun decorate(text: String): DecoratedText? = null
            override fun decorate(text: AnnotatedString): DecoratedText? {
                if (!text.text.contains("TBD")) return null
                val replaced = buildAnnotatedString {
                    append(text)
                    appendInlineContent("badge", "?")
                }
                return DecoratedText(
                    text = replaced,
                    inlineContent = mapOf(
                        "badge" to InlineTextContent(
                            Placeholder(8.sp, 8.sp, PlaceholderVerticalAlign.TextTop),
                        ) { Box(androidx.compose.ui.Modifier.size(8.dp)) },
                    ),
                    drawOverlay = { _, _ -> overlayCalled = true },
                )
            }
        }

        render {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                Text(
                    text = buildAnnotatedString {
                        appendInlineContent("lead", "*")
                        append(" TBD")
                    },
                    inlineContent = mapOf(
                        "lead" to InlineTextContent(
                            Placeholder(8.sp, 8.sp, PlaceholderVerticalAlign.TextCenter),
                        ) { Box(androidx.compose.ui.Modifier.size(8.dp)) },
                    ),
                    onTextLayout = { callerLayout = it },
                )
            }
        }

        assertTrue(overlayCalled)
        assertNotNull(callerLayout)
        assertTrue(callerLayout!!.layoutInput.text.text.contains("TBD"))
    }

    @Test
    fun nullReturnFallsBackToOriginalTextWithoutOverlay() {
        var callerLayout: TextLayoutResult? = null
        var overlayCalled = false

        val decorator = object : TextDecorator {
            override fun decorate(text: String): DecoratedText? = null
        }

        render {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                Text(text = "Plain", onTextLayout = { callerLayout = it })
            }
        }

        assertEquals("Plain", callerLayout?.layoutInput?.text?.text)
        assertTrue(!overlayCalled)
    }

    @Test
    fun glassTextAppliesDecorationAndPreservesOnLineCount() {
        var reportedLines = 0
        var overlayLayout: TextLayoutResult? = null
        var overlayColor: Color? = null

        val decorator = object : TextDecorator {
            override fun decorate(text: String): DecoratedText? {
                if (!text.endsWith(" (?)")) return null
                return DecoratedText(
                    text = AnnotatedString(text.removeSuffix(" (?)")),
                    drawOverlay = { layout, color ->
                        overlayLayout = layout
                        overlayColor = color
                    },
                )
            }
        }

        render {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                GlassText(
                    text = "Glass Item (?)",
                    kind = GlassTextKind.ItemTitle,
                    color = Color.Green,
                    onLineCount = { reportedLines = it },
                )
            }
        }

        assertTrue(reportedLines >= 1)
        assertEquals("Glass Item", overlayLayout?.layoutInput?.text?.text)
        assertEquals(Color.Green, overlayColor)
    }

    @Test
    fun defaultLocalTextDecoratorIsNull() {
        var current: TextDecorator? = object : TextDecorator {
            override fun decorate(text: String): DecoratedText? = null
        }
        render { current = LocalTextDecorator.current }
        assertNull(current)
    }

    private fun render(content: @androidx.compose.runtime.Composable () -> Unit) {
        val scene = ImageComposeScene(width = 400, height = 200, density = Density(2f)) {
            content()
        }
        try {
            scene.render().close()
        } finally {
            scene.close()
        }
    }
}

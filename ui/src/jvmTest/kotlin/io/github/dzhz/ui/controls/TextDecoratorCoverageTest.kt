package io.github.dzhz.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.fields.SearchField
import io.github.dzhz.ui.glass.GlassPageTopAppBar
import io.github.dzhz.ui.glass.live.GlassText
import io.github.dzhz.ui.glass.live.SegmentedControl
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.page.DockedPageTabs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 去掉末尾的 `(?)`，换成一段长文字和一个占位的角标；[drawn] 记下附加绘制收到的排版。 */
internal class PendingDecorator : TextDecorator {
    val drawn = mutableMapOf<String, TextLayoutResult>()

    override fun decorate(text: String): DecoratedText? {
        if (!text.endsWith("(?)")) return null
        val name = text.removeSuffix("(?)")
        return DecoratedText(
            text = buildAnnotatedString {
                append("$name pending review")
                appendInlineContent("badge", "\u2060")
            },
            inlineContent = mapOf("badge" to InlineTextContent(Placeholder(40.sp, 8.sp, PlaceholderVerticalAlign.TextTop)) {}),
            drawOverlay = { layout, _ -> drawn[name] = layout },
        )
    }
}

/** 不经过公共 [Text] 的控件也要接上 [LocalTextDecorator]，并按装饰后的文字留宽度。 */
class TextDecoratorCoverageTest {
    private val decorator = PendingDecorator()

    @Test fun dockedTabsDrawDecoration() = scene({
        DockedPageTabs(listOf("Records", "Check-ins(?)"), selectedTabIndex = 0, onTabSelected = {})
    }) {
        assertEquals(setOf("Check-ins"), decorator.drawn.keys)
    }

    @Test fun segmentWidthIncludesDecorationAndInlineContent() = scene({
        Box { SegmentedControl(labels = listOf("A", "Check-ins(?)"), selectedIndex = 0, onSelected = {}) }
    }) { assertFits("Check-ins") }

    @Test fun titleShrinksToFitDecorationAndHidesMarkerFromDescription() = scene({
        Box(Modifier.width(366.dp)) {
            GlassPageTopAppBar(title = "协议(?)", scrollBehavior = rememberGlassTopAppBarScrollBehavior())
        }
    }) {
        assertFits("协议")
        val shown = decorator.decorate("协议(?)")!!.text.text
        val node = assertNotNull(findNode(shown))
        assertEquals(listOf(shown), node.config.getOrNull(SemanticsProperties.ContentDescription))
    }

    @Test fun searchPlaceholderAndGlassTextDrawDecoration() = scene({
        SearchField(query = "", onQueryChange = {}, label = "Course(?)")
        GlassText(text = "Menu item(?)")
    }) {
        assertEquals(setOf("Course", "Menu item"), decorator.drawn.keys)
    }

    @Test fun overlayIsClippedTogetherWithOverflowingText() {
        // 文字框宽 40，装饰画到 200：在框外 x = 120 处看有没有墨
        assertTrue(luminanceOutside(TextOverflow.Clip) > 0.9f, "装饰画到了裁切范围外")
        assertTrue(luminanceOutside(TextOverflow.Visible) < 0.1f, "允许溢出时装饰不该被裁")
    }

    private fun luminanceOutside(overflow: TextOverflow): Float {
        val wide = object : TextDecorator {
            override fun decorate(text: String) = DecoratedText(AnnotatedString(text), drawOverlay = { _, _ ->
                drawRect(Color.Black, size = Size(200f, size.height))
            })
        }
        var outside = 0f
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalTextDecorator provides wide) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    Text("An unbroken line", Modifier.width(40.dp), overflow = overflow, softWrap = false, maxLines = 1)
                }
            }
        }) { outside = luminance(120, 8) }
        return outside
    }

    private fun assertFits(name: String) {
        val layout = assertNotNull(decorator.drawn[name], "$name 没有画出装饰")
        assertFalse(layout.isLineEllipsized(0), "$name 被截断")
    }

    private fun scene(content: @Composable () -> Unit, check: InputScene.() -> Unit) =
        InputScene.run(InputProfile.Touch, { CompositionLocalProvider(LocalTextDecorator provides decorator, content = content) }, check)
}

package io.github.dzhz.ui.demo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.LocalTextDecorator
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.controls.TextDecorator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TextDecoratorDemoTest {
    @Test fun plainAndIncompleteMarkersUseOriginalText() {
        for (source in listOf("Station", "Meet at [?Old Town", "[??]")) {
            assertNull(DraftTerms.decorate(source))
            val annotated = AnnotatedString(source, SpanStyle(fontWeight = FontWeight.Bold))
            assertNull(DraftTerms.decorate(annotated))
        }
    }

    @Test fun multipleTermsKeepStylesAndClickableLinkWithoutSpeakingMarkers() {
        var clicks = 0
        val source = buildAnnotatedString {
            append("Visit [?")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Park") }
            append("?] and [?Lake?]. ")
            withLink(LinkAnnotation.Clickable("more") { clicks++ }) { append("More") }
        }
        lateinit var layout: TextLayoutResult
        val scene = ImageComposeScene(430, 100, Density(1f)) {
            CompositionLocalProvider(LocalTextDecorator provides DraftTerms) {
                Text(source, onTextLayout = { layout = it })
            }
        }
        try {
            scene.render().close()
            val text = layout.layoutInput.text
            val bold = text.spanStyles.first { it.item.fontWeight == FontWeight.Bold }
            assertEquals("Park", text.text.substring(bold.start, bold.end))
            assertEquals(2, layout.placeholderRects.count { it != null })
            fun SemanticsNode.label(): String? =
                config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text ?: children.firstNotNullOfOrNull { it.label() }
            val spoken = assertNotNull(scene.semanticsOwners.first().rootSemanticsNode.label())
            assertEquals("Visit Park and Lake. More", spoken.replace("\u2060", ""))
            val link = text.getLinkAnnotations(0, text.length).single()
            assertEquals("More", text.text.substring(link.start, link.end))
            val at = layout.getBoundingBox(link.start + 1).center
            scene.sendPointerEvent(PointerEventType.Press, at, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, at, type = PointerType.Touch)
            scene.render().close()
            assertEquals(1, clicks)
        } finally {
            scene.close()
        }
    }

    @Test fun dotsStayInsideTheTermAcrossLinesAndDirections() {
        for (word in listOf("Old Town Market", "שוק העיר העתיקה")) {
            val source = "Go [?$word?] now"
            val (layout, ink) = render(source)
            val plain = render(source, dots = false).second
            val start = layout.layoutInput.text.text.indexOf(word)
            val boxes = (start until start + word.length).map { layout.getBoundingBox(it) }
            val markedLines = mutableSetOf<Int>()
            for (y in 0 until ink.height) for (x in 0 until ink.width) {
                if (ink[x, y] == plain[x, y]) continue
                assertTrue(boxes.any { x + 1 > it.left && x < it.right && y + 1 > it.top && y < it.bottom })
                markedLines += layout.getLineForVerticalPosition(y.toFloat())
            }
            assertTrue(markedLines.size >= 2, "Expected a wrapped term in $word")
        }
    }

    @Test fun ellipsisHidesBothBadgeAndUnderlineOfOmittedTerm() {
        val source = "Walk to the station before [?Old Town?]"
        val (layout, ink) = render(source, lines = 1)
        val plain = render(source, lines = 1, dots = false).second
        assertTrue(layout.isLineEllipsized(0))
        assertTrue(layout.placeholderRects.all { it == null })
        for (y in 0 until ink.height) for (x in 0 until ink.width) assertEquals(plain[x, y], ink[x, y])
    }

    @Test fun bothEndDotsKeepTheirRoundCaps() {
        // 放大至 4 倍密度，1.25 dp 的笔画至少应覆盖 5 列像素。
        for (word in listOf("Old", "Old Town Market")) {
            val (_, columns) = dottedColumns("[?$word?]", width = 320, density = 4f)
            assertTrue(columns.dropWhile { !it }.takeWhile { it }.size >= 5)
            assertTrue(columns.dropLastWhile { !it }.takeLastWhile { it }.size >= 5)
        }
    }

    @Test fun truncatedWordAndMissingBadgeKeepDotsOffTheEllipsis() {
        for ((word, prefix) in listOf("OldTownMarket" to "OldTown", "Park" to "Park")) {
            val source = "[?$word?] today is a wonderful day"
            // 按当前字体量出只容得下半个词或整个词、容不下角标的宽度。
            val width = render("$prefix…", width = 480).first.getLineRight(0).toInt() + 3
            val (layout, columns) = dottedColumns(source, width)
            val end = layout.getLineEnd(0, visibleEnd = true)
            assertTrue(layout.isLineEllipsized(0))
            assertNull(layout.placeholderRects.single())
            assertEquals(prefix.length, end)
            // 同一行不省略时，可见词段的末尾不含省略号。
            val full = render(source, width = 480).first
            val right = full.getPathForRange(0, end).getBounds().right
            val last = columns.indexOfLast { it }
            assertTrue(last.toFloat() in (right - 6f)..right, "$word ends at $right but the last dot is at $last")
        }
    }

    @Test fun ellipsisLeavesTheFirstTermIntactWhenTheSecondDisappears() {
        val (layout, columns) = dottedColumns("[?Park?] before our next walk to [?Lake?]")
        assertTrue(layout.isLineEllipsized(0))
        val badge = assertNotNull(layout.placeholderRects.first())
        assertNull(layout.placeholderRects[1])
        assertTrue(layout.getLineEnd(0, visibleEnd = true) <= layout.layoutInput.text.text.indexOf("Lake"))
        assertTrue(columns.indexOfLast { it }.toFloat() in 0f..badge.left)
    }

    private fun dottedColumns(source: String, width: Int = 130, density: Float = 1f): Pair<TextLayoutResult, List<Boolean>> {
        val (layout, ink) = render(source, lines = 1, width = width, density = density)
        val plain = render(source, lines = 1, dots = false, width = width, density = density).second
        return layout to List(ink.width) { x -> (0 until ink.height).any { y -> ink[x, y] != plain[x, y] } }
    }

    // 只去掉 drawOverlay，对照相同文字、相同角标、相同换行下的实际像素。
    private fun render(
        source: String,
        lines: Int = Int.MAX_VALUE,
        dots: Boolean = true,
        width: Int = 130,
        density: Float = 1f,
    ): Pair<TextLayoutResult, PixelMap> {
        val decorator = if (dots) DraftTerms else object : TextDecorator {
            override fun decorate(text: String) = DraftTerms.decorate(text)?.copy(drawOverlay = null)
        }
        lateinit var layout: TextLayoutResult
        val scene = ImageComposeScene((width * density).toInt(), 240, Density(density)) {
            CompositionLocalProvider(LocalTextDecorator provides decorator) {
                Text(source, fontSize = 24.sp, lineHeight = 36.sp, maxLines = lines,
                    overflow = TextOverflow.Ellipsis, onTextLayout = { layout = it })
            }
        }
        try {
            val pixels = scene.render().use { it.toComposeImageBitmap().toPixelMap() }
            return layout to pixels
        } finally {
            scene.close()
        }
    }
}

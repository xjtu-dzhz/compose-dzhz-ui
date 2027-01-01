package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CardLandingTest {
    private fun opening(card: Rect, full: Size, round: Boolean = false): ExpandOrigins.ContentTransition {
        val origin = ExpandOrigins.Origin(card, 24f, snapshot = {}, round = round)
        return ExpandOrigins.ContentTransition(origin, 0f, full, false, CardMotion(card)).apply {
            overlayReady = true
        }
    }

    @Test fun allEdgesReachFullscreenWithoutReversingBeforeInputReturns() {
        for (size in listOf(Size(1080f, 2400f), Size(390f, 844f), Size(768f, 884f), Size(1280f, 800f))) {
            val full = Rect(Offset.Zero, size)
            val cards = listOf(
                Rect(16f, 80f, 152f, 216f),
                Rect(16f, 170f, size.width - 16f, 242f),
                Rect(size.width - 152f, size.height - 216f, size.width - 16f, size.height - 80f),
            )
            for (card in cards) for (hz in listOf(60, 90, 120, 144)) {
                val page = opening(card, size)
                var previous = card
                var count = 0
                for (i in 0..hz / 2) {
                    page.advance(i * 1_000_000_000L / hz, scale = 1f)
                    val at = page.window
                    if (previous.width >= size.width * 0.98f && previous.height >= size.height * 0.98f) {
                        assertTrue(at.left in 0f..previous.left && at.top in 0f..previous.top &&
                            at.right in previous.right..full.right && at.bottom in previous.bottom..full.bottom,
                            "$card → $size $hz Hz #$i $previous → $at")
                        count++
                    }
                    if (page.openingAtRest) assertEquals(full, at)
                    previous = at
                }
                assertTrue(count > 0 && page.openingAtRest)
                assertEquals(full, page.window)
            }
        }
    }

    private val card = Rect(136f, 364f, 530f, 758f)
    private val size = Size(1080f, 2400f)

    @Test fun reversingInTheLastFramesKeepsTheDisplayedPositionAndVelocity() {
        val page = opening(card, size)
        var nanos = 0L
        while (page.window.top > 4f && nanos < 460_000_000L) {
            nanos += 1_000_000L
            page.advance(nanos, scale = 1f)
        }
        val before = page.window
        nanos += 1_000_000L
        page.advance(nanos, scale = 1f)
        val now = page.window
        assertTrue(now.top > 0f && now.top < before.top)
        page.motion.advance(nanos, card, CardMotion.Mode.Pop, 1f)
        assertEquals(now.top, page.window.top, 0.001f)
        page.motion.advance(nanos + 10_000L, card, CardMotion.Mode.Pop, 1f)
        assertTrue(abs((page.window.top - now.top) * 100f - (now.top - before.top)) < 0.05f)
    }

    @Test fun resizingOrDisablingMotionDiscardsTheOldEndpoint() {
        val page = opening(card, size)
        for (i in 0..36) page.advance(i * 8_333_333L, scale = 1f)
        val before = page.window
        assertTrue(before.top > 0f && before.height > size.height * 0.98f)
        page.full = Size(810f, 1900f)
        page.advance(36 * 8_333_333L, scale = 1f)
        assertEquals(before.width, page.window.width, 0.001f)
        assertFalse(page.openingAtRest)
        for (i in 37..112) page.advance(i * 8_333_333L, scale = 1f)
        assertEquals(Rect(Offset.Zero, page.full), page.window)
        page.full = size
        page.advance(113 * 8_333_333L, scale = 0f)
        assertEquals(Rect(Offset.Zero, size), page.window)
        assertTrue(page.openingAtRest)
    }

    @Test fun roundButtonsKeepTheirOriginalSpring() {
        val button = opening(card, size, round = true)
        val spring = CardMotion(card)
        for (i in 0..60) {
            val nanos = i * 8_333_333L
            button.advance(nanos, scale = 1f)
            spring.advance(nanos, Rect(Offset.Zero, size), CardMotion.Mode.Open, 1f)
            assertEquals(spring.rect, button.window)
        }
    }
}

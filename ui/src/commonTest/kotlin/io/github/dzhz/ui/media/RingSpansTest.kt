package io.github.dzhz.ui.media

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RingSpansTest {
    /** 一段接一段不重叠，不超过一圈，非零的都留得出看得见的一截。 */
    @Test fun smallPartsStayVisibleWithoutOverlapping() {
        val cases = listOf(
            listOf(42f, 30f, 20f, 4f, 2f, 1f, 1f) to 100f,
            listOf(99.5f, 0.1f, 0.1f, 0f, 0.1f, 0.2f) to 100f,
            listOf(0.2f, 99.8f) to 100f,
            listOf(1f, 1f, 1f) to 1000f,
            listOf(30f, 0.1f) to 100f,
            List(200) { 1f } to 200f,
        )
        for ((values, whole) in cases) {
            val spans = ringSpans(values, whole)
            spans.zipWithNext { a, b -> assertEquals(a.second, b.first) }
            assertTrue(spans.last().second <= 360.05f, "$values 超过了一圈")
            for ((value, span) in values zip spans) {
                val slot = span.second - span.first
                if (value == 0f) assertEquals(0f, slot) else assertTrue(slot - ringGap(slot) > 0.6f, "$values 里的 $value 只有 $slot 度")
            }
        }
    }

    @Test fun partsThatFitKeepTheirShare() =
        assertEquals(listOf(0f to 180f, 180f to 288f, 288f to 360f), ringSpans(listOf(50f, 30f, 20f), 100f))

    /** 底环还空着时小段往空处长，不动别的段。 */
    @Test fun spareTrackIsUsedFirst() = assertEquals(108f, ringSpans(listOf(30f, 0.1f), 100f).first().second, 0.01f)
}

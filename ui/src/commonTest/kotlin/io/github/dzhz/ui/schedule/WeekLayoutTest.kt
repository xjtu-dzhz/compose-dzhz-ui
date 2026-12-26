package io.github.dzhz.ui.schedule

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class WeekLayoutTest {
    private val rows = listOf(WeekRow("1", 480, 530), WeekRow("2", 540, 590), WeekRow("3", 840, 890), WeekRow("4", 900, 950, optional = true))
    private fun item(key: String, from: Int, to: Int, day: Int = 0, ghost: Boolean = false) = WeekItem(key, day, from, to, key, Color.Red, ghost = ghost)
    private fun lay(vararg items: WeekItem, shift: WeekShift? = null) = layoutWeek(7, rows, items.toList(), shift, "早", "晚")

    @Test
    fun optionalRowsAppearOnlyWhenUsed() {
        assertEquals(listOf("1", "2", "", "3"), lay(item("a", 480, 590)).bands.map { it.label })
        assertEquals(listOf("1", "2", "", "3", "4"), lay(item("a", 900, 950)).bands.map { it.label })
    }

    @Test
    fun itemsOutsideTheRowsOpenABand() {
        assertEquals(listOf("早", "1", "2", "", "3", "晚"), lay(item("a", 400, 430), item("b", 850, 895)).bands.map { it.label })
    }

    @Test
    fun anItemCoversExactlyItsRows() {
        val placed = lay(item("a", 480, 590)).items.single()
        assertEquals(0f, placed.start)
        assertEquals(2f, placed.end)
    }

    @Test
    fun daysOnTheOtherTimetableStillLineUp() {
        val shift = WeekShift(listOf(WeekRow("1", 480, 530), WeekRow("2", 540, 590), WeekRow("3", 870, 920), WeekRow("4", 930, 980, true)), setOf(1))
        val items = lay(item("a", 840, 890), item("b", 870, 920, day = 1), shift = shift).items
        assertEquals(items[0].start, items[1].start)
        assertEquals(items[0].end, items[1].end)
    }

    @Test
    fun overlapsChainIntoOneClusterAndGhostsStayOut() {
        val layout = lay(item("a", 480, 530), item("b", 500, 590), item("c", 580, 600), item("d", 840, 890), item("g", 480, 890, ghost = true))
        assertEquals(listOf(listOf("a", "b", "c"), listOf("d")), layout.clusters().map { c -> c.items.map { it.item.key } })
    }

    @Test
    fun veryShortItemsKeepAMinimumLengthEvenAtMidnight() {
        val placed = lay(item("a", 1435, 1440)).bands.last()
        assertEquals(1440, placed.main.second)
        assertEquals(1, lay(item("a", 1435, 1440), item("b", 1422, 1424)).clusters().size)
    }

    @Test
    fun bandPiecesMergeOverlapsAndCoverTheWholeBand() {
        val layout = lay(item("a", 620, 680), item("b", 660, 700))
        val pieces = layout.pieces(2)
        assertEquals(listOf(false, true, false), pieces.map { it.taken })
        assertEquals(0f, pieces.first().from)
        assertEquals(1f, pieces.last().to)
    }

    @Test
    fun allDaySpansShareALaneWhenTheyDoNotOverlap() {
        val spans = listOf(WeekSpan("a", 0, 2, Color.Red), WeekSpan("b", 1, 1, Color.Red), WeekSpan("c", 3, 4, Color.Red))
        assertEquals(mapOf("a" to 0, "b" to 1, "c" to 0), laneSpans(spans).associate { it.first.title to it.second })
    }

    // 一所学校两套作息：夏天下午晚半小时开始
    private fun sheet(vararg starts: Int) = starts.mapIndexed { i, from -> WeekRow("${i + 1}", from, from + 50, optional = i == 10) }
    private val winter = sheet(480, 540, 610, 670, 840, 900, 970, 1030, 1150, 1210, 1270)
    private val summer = sheet(480, 540, 610, 670, 870, 930, 1000, 1060, 1180, 1240, 1300)
    private fun school(vararg items: WeekItem, shift: WeekShift? = null) = layoutWeek(7, summer, items.toList(), shift, "早间", "夜间")
    private fun lesson(key: String, day: Int, first: Int, last: Int, rows: List<WeekRow> = summer) = item(key, rows[first - 1].from, rows[last - 1].to, day)
    private fun WeekLayout.row(n: Int) = bands.indexOfFirst { it.row == n - 1 }
    private fun WeekLayout.find(key: String) = items.single { it.item.key == key }

    @Test
    fun twoIdenticalRecordsGetDifferentKeys() {
        val layout = school(lesson("a", 0, 1, 2), lesson("a", 0, 1, 2), lesson("a", 0, 1, 2).copy(ghost = true))
        assertEquals(3, layout.items.map { it.key }.toSet().size)
        assertEquals("a", layout.items[0].key)
        assertEquals(listOf(2), layout.clusters().map { it.items.size })
    }

    @Test
    fun keysFollowTheItemWhenTheOrderChanges() {
        val a = lesson("a", 0, 1, 2)
        val b = lesson("b", 0, 3, 4)
        assertEquals(school(a, b).items.associate { it.item.title to it.key }, school(b, a).items.associate { it.item.title to it.key })
    }

    @Test
    fun aPlainWeekHasTenRowsAndTwoSilentGaps() =
        assertEquals(listOf("1", "2", "3", "4", "", "5", "6", "7", "8", "", "9", "10"), school(lesson("a", 0, 1, 2)).bands.map { it.label })

    @Test
    fun lessonsEndAtTheGapInsteadOfCoveringIt() {
        val layout = school(lesson("a", 0, 3, 4), lesson("b", 0, 5, 6))
        assertEquals(layout.row(4) + 1f, layout.find("a").end)
        assertEquals(layout.row(5).toFloat(), layout.find("b").start)
        assertEquals(2, layout.clusters().size)
    }

    @Test
    fun theEleventhLessonGetsItsOwnRow() {
        val layout = school(lesson("a", 2, 9, 10), lesson("b", 2, 11, 11))
        assertEquals("11", layout.bands.last().label)
        assertEquals(2, layout.clusters().size)
    }

    @Test
    fun inTheWeekTheTimetableChangesEveryDayFollowsItsOwn() {
        val layout = school(
            lesson("a", 2, 5, 6), lesson("b", 3, 3, 4, winter), lesson("c", 3, 5, 6, winter), lesson("d", 3, 7, 8, winter),
            shift = WeekShift(winter, setOf(3, 4, 5, 6)),
        )
        for ((key, first) in listOf("a" to 5, "c" to 5, "d" to 7)) {
            assertEquals(layout.row(first).toFloat(), layout.find(key).start, key)
            assertEquals(layout.row(first + 1) + 1f, layout.find(key).end, key)
        }
        assertEquals(870 to 920, layout.bands[layout.row(5)].main)
        assertEquals(840 to 890, layout.bands[layout.row(5)].shifted)
        assertEquals(4, layout.clusters().size)
    }

    @Test
    fun aShortItemInABreakClashesWithTheLessonItIsDrawnOver() {
        val layout = school(item("a", 530, 540), lesson("b", 0, 2, 2))
        assertEquals(layout.row(2).toFloat(), layout.find("a").start, 1e-4f)
        assertEquals(layout.row(2) + 0.2f, layout.find("a").end, 1e-4f)
        assertEquals(1, layout.clusters().size)
    }

    @Test
    fun daysOutsideTheWeekAreDropped() = assertEquals(listOf("ok"), school(lesson("x", -1, 1, 2), lesson("y", 7, 1, 2), lesson("ok", 0, 1, 2)).items.map { it.item.key })

    @Test
    fun theNowLineSitsInsideTheDinnerGap() {
        val layout = school()
        val dinner = layout.row(8) + 1
        assertEquals(true, layout.position(18 * 60 + 33, false).let { it > dinner && it < dinner + 1 })
    }
}

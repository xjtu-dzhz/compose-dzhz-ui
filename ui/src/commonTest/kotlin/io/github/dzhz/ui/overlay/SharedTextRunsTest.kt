package io.github.dzhz.ui.overlay

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedTextRunsTest {
    private fun words(from: String, to: String) = sharedRuns(from, to).map { run ->
        from.substring(run.from, run.from + run.length).also { assertEquals(it, to.substring(run.to, run.to + run.length)) }
    }

    @Test
    fun shortTitleIsFoundInsideTheFullOne() {
        assertEquals(listOf("数学分析、高等数学串讲安排"), words("数学分析、高等数学串讲安排", "关于公布2026-2027学年第一学期数学分析、高等数学串讲安排的通知"))
    }

    @Test
    fun whatWasCutFromTheMiddleSplitsTheRuns() {
        assertEquals(listOf("钱学森学院", "新生选拔录取名单"), words("钱学森学院新生选拔录取名单", "钱学森学院关于公布2026年新生选拔录取名单的通知"))
    }

    @Test
    fun runsNeverCross() {
        val runs = sharedRuns("下学期本科生选课", "关于2026-2027学年第二学期本科生选课的通知")
        assertTrue(runs.isNotEmpty())
        runs.zipWithNext { a, b -> assertTrue(a.from + a.length <= b.from && a.to + a.length <= b.to) }
    }

    @Test
    fun unrelatedSentencesAreLeftAlone() {
        assertTrue(sharedRuns("低电通知", "您当前的电费余额不足，请及时缴费").isEmpty())
        assertTrue(sharedRuns("", "随便什么").isEmpty())
    }

    @Test
    fun anEmojiIsNeverCutInHalf() {
        // 两个表情的前半个代理字符相同
        assertEquals(listOf("周末看海"), words("周末看海😀", "周末看海😁"))
    }
}

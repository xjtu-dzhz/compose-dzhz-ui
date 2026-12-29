package io.github.dzhz.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** 边收边解析，要和收完一次解析的一样。 */
class GrowingBlocksTest {
    private val text = """
        # 标题

        第一段，**粗**的。
        紧跟的一行

        - 一
        - 二

        ```kotlin
        val a = 1

        val b = 2
        ```

        | 列 | 值 |
        | --- | --- |
        | 甲 | 1 |

        $$
        x^2
        $$

        1. 收尾
        > 引用
        >
        > 第二段
    """.trimIndent()

    @Test fun growingMatchesParsingAtOnce() {
        for (step in listOf(1, 3, 7, 40)) {
            val parser = GrowingBlocks(parseMath = true)
            var shown = 0
            while (shown < text.length) {
                shown = minOf(shown + step, text.length)
                val part = text.substring(0, shown)
                assertEquals(parseBlocks(part), parser.parse(part), "每次 $step 个字，到第 $shown 个")
            }
        }
    }

    @Test fun replacedTextStartsOver() {
        val parser = GrowingBlocks(parseMath = false)
        parser.parse("一\n\n二\n\n三")
        assertEquals(parseBlocks("换了\n\n新的", false), parser.parse("换了\n\n新的"))
    }

    @Test fun keepsTableCellsHeadingsAndCodeLanguage() {
        val sample = "# 标题\r\n\r\n| 项目 | 花费 |\r\n| --- | --- |\r\n| 营位 | 180 |\r\n\r\n" +
            "```kotlin\nval x = 42\n\nprintln(x)\n```"
        assertEquals(
            listOf(
                MdBlock.Heading(1, "标题"),
                MdBlock.Table(listOf("项目", "花费"), listOf(listOf("营位", "180"))),
                MdBlock.Code("val x = 42\n\nprintln(x)", "kotlin"),
            ),
            parseBlocks(sample),
        )
    }

    @Test fun aShorterOrAnnotatedFenceIsCodeUntilTheMatchingClose() {
        val samples = listOf(
            "````\n```\n````\n\n正文\n```",
            "~~~~kotlin\n~~~\n~~~~text\n\n正文\n~~~~~  \n\n末尾",
            "```kotlin\n```text\n\n正文\n````\n",
        )
        assertEquals(MdBlock.Code("```", ""), parseBlocks(samples.first()).first())
        for (sample in samples) {
            val parser = GrowingBlocks(parseMath = true)
            for (end in 1..sample.length) {
                val prefix = sample.take(end)
                assertEquals(parseBlocks(prefix), parser.parse(prefix), prefix)
            }
        }
    }

    @Test fun blankLineInLongFenceDoesNotCommitPartialCode() {
        for (fence in listOf("~~~", "````")) {
            val parser = GrowingBlocks(parseMath = true)
            val sample = "$fence\n```\n\n# 代码里的标题\n```\n$fence\n\n正文"
            for (end in 1..sample.length) {
                val prefix = sample.take(end)
                assertEquals(parseBlocks(prefix), parser.parse(prefix))
            }
        }
    }

    @Test fun separatorAfterTextStaysARuleOnEveryPlatform() {
        val text = "说明\n---\n正文"
        val expected = listOf(MdBlock.Para("说明"), MdBlock.Rule, MdBlock.Para("正文"))
        for (math in listOf(true, false)) {
            assertEquals(expected, parseBlocks(text, math))
            val parser = GrowingBlocks(parseMath = math)
            for (end in 1..text.length) {
                val prefix = text.take(end)
                assertEquals(parseBlocks(prefix, math), parser.parse(prefix))
            }
        }
    }

    @Test fun listTasksAndFormulaKeepTheirBoundaries() {
        val sample = "- [x] 上车\n- [ ] 下车\n\n> 终点\n\n\\[x^2\\]"
        assertEquals(
            listOf(
                MdBlock.Task(true, "上车", 0), MdBlock.Task(false, "下车", 0),
                MdBlock.Quote("终点"), MdBlock.Math("x^2", "\\[x^2\\]"),
            ),
            parseBlocks(sample),
        )
    }

    @Test fun incrementalBoundariesMatchFullParseAcrossEdits() {
        val fragments = listOf(
            "普通行", "1. 序号", "- [x] 任务", "> 引用", ">", "| A | B |", "| --- | --- |",
            "| 1 | 2 |", "", "  ", "\\[x", "y\\]", "# 标题", "~~~kt", "~~~~", "~~~text",
            "## 二级", "😀", "\$\$z", "w\$\$", "---", "![图](https://example.org/a)",
        )
        val random = kotlin.random.Random(123)
        for (math in listOf(false, true)) {
            val parser = GrowingBlocks(math)
            repeat(40) {
                val text = List(12) { fragments.random(random) }.joinToString(if (it % 2 == 0) "\r\n" else "\n")
                for (end in 0..text.length step 3) {
                    val part = text.take(end)
                    assertEquals(parseBlocks(part, math), parser.parse(part), part)
                }
                assertEquals(parseBlocks(text, math), parser.parse(text))
                assertEquals(emptyList(), parser.parse(""))
            }
        }
    }

    @Test fun completedListItemsAreReusedWithoutChangingPreviousResults() {
        val parser = GrowingBlocks(true)
        val first = parser.parse("- A\n- B")
        val second = parser.parse("- A\n- BC\n- D")
        kotlin.test.assertSame(first.first(), second.first())
        assertEquals(parseBlocks("- A\n- B"), first)
        assertEquals(parseBlocks("- A\n- BC\n- D"), second)
    }
}

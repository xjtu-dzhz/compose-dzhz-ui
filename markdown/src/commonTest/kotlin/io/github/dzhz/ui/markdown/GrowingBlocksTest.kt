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
}

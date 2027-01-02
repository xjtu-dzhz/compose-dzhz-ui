package io.github.dzhz.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 循环里画了内容再提前返回，Compose Runtime 1.13 会数错子节点，重组时崩溃（b/569219194）。
 * 1.14 起修复，各端都升上去之后删掉。
 */
class EarlyReturnGuardTest {
    private val comment = Regex("""//[^\n]*|/\*[\s\S]*?\*/""")
    private val earlyReturn = Regex("""\breturn@((?:fastF|f)orEach\w*|onEach\w*|repeat)\b""")
    private val function = Regex("""\bfun\b""")

    /** 一句话开头就是大写的调用，按约定是画界面的可组合函数。 */
    private val emits = Regex("""(?m)(?:^|[{;)]|\belse|->)[ \t]*[A-Z]\w*[ \t]*[({]""")

    /** `return@repeat Spacer(…)` 这样返回时顺手画的。 */
    private val emitsOnReturn = Regex("""[ \t]+[A-Z]\w*[ \t]*[({]""")

    private fun violations(source: String): List<String> {
        val code = source.replace(comment, "")
        val functions = function.findAll(code).map { it.range.first }.toList()
        return earlyReturn.findAll(code).filter { match ->
            val declaration = functions.lastOrNull { it < match.range.first } ?: return@filter false
            // 注解写在上一个声明结束之后、fun 之前
            val annotations = code.substring(0, declaration).substringAfterLast('}').substringAfterLast(';')
            val body = loopBody(code, match.range.first, match.groupValues[1])
            "@Composable" in annotations && body != null &&
                (emits.containsMatchIn(body) || emitsOnReturn.matchesAt(code, match.range.last + 1))
        }.map { code.substring(0, it.range.last + 1).substringAfterLast('\n').trim() }.toList()
    }

    /** 从 [label] 那层循环的 `{` 到 [end] 之间的代码。 */
    private fun loopBody(code: String, end: Int, label: String): String? {
        val call = Regex("""\b$label\b[^{}\n]*$""")
        var depth = 0
        for (at in end - 1 downTo 0) when (code[at]) {
            '}' -> depth++
            '{' -> if (depth > 0) depth-- else if (call.containsMatchIn(code.substring(maxOf(0, at - 200), at))) return code.substring(at + 1, end)
        }
        return null
    }

    @Test
    fun `循环里画了内容就不提前返回`() {
        val files = File("src").walkTopDown()
            .filter { it.extension == "kt" && it.relativeTo(File("src")).invariantSeparatorsPath.substringBefore('/').endsWith("Main") }
            .toList()
        assertTrue(files.size > 100, "只扫到 ${files.size} 个文件，目录认错了：${File("src").absolutePath}")
        val found = files.flatMap { file -> violations(file.readText()).map { "${file.path}  $it" } }
        assertTrue(found.isEmpty(), "循环里画了内容再 return@forEach / return@repeat，重组时会崩。改成 if / else：\n" + found.joinToString("\n"))
    }

    @Test
    fun `认得出会崩的写法`() {
        fun count(body: String) = violations("@Composable\nprivate fun Week(days: List<Int>) {\n    Column {\n$body\n    }\n}").size
        assertEquals(1, count("days.forEach { if (it == 0) { Box(Modifier) { Text(name) }; return@forEach }\n Column { Text(name) } }"))
        assertEquals(1, count("repeat(7) { day ->\n if (day == 0) return@repeat Spacer(Modifier)\n Cell(day) }"))
        assertEquals(0, count("days.forEach { if (it == 0) return@forEach\n Text(name) }"))
        assertEquals(0, count("days.forEach { val at = Offset(0f, 0f)\n if (it == 0) return@forEach\n Text(name) }"))
    }
}

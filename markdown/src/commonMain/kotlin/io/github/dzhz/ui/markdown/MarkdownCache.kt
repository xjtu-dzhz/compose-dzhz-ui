package io.github.dzhz.ui.markdown

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.TextUnit
import dev.snipme.highlights.model.SyntaxLanguage

/** 只在组合线程使用。每个文档独立，超长输入不留副本。 */
internal class MarkdownLru<K, V : Any>(private val limit: Int) {
    init { require(limit > 0) }

    private val entries = LinkedHashMap<K, V>()

    fun getOrCompute(key: K, compute: () -> V?): V? {
        val value = entries.remove(key) ?: compute() ?: return null
        entries[key] = value
        if (entries.size > limit) entries.remove(entries.keys.first())
        return value
    }
}

internal data class CodeKey(val source: String, val language: SyntaxLanguage, val dark: Boolean)
internal data class FormulaKey(val tex: String, val color: Color, val size: TextUnit, val dark: Boolean)

internal class MarkdownCache {
    val code = MarkdownLru<CodeKey, AnnotatedString>(8)
    val inline = MarkdownLru<FormulaKey, InlineTextContent>(32)
    val displays = MarkdownLru<FormulaKey, Boolean>(16)
}

internal val LocalMarkdownCache = staticCompositionLocalOf<MarkdownCache?> { null }

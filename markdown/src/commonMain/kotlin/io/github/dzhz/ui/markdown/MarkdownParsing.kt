package io.github.dzhz.ui.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

private const val BackgroundThreshold = 4096

private class Parsed(val source: String, val blocks: List<MdBlock>)

/** 短回复首帧直接显示。长文在单个协程中依次处理，跳过积压的中间版本。 */
@Composable
internal fun rememberMarkdownBlocks(
    text: String,
    math: Boolean,
    dispatcher: CoroutineDispatcher? = if (backgroundMarkdown) Dispatchers.Default else null,
): List<MdBlock>? {
    var parsed by remember(math) { mutableStateOf<Parsed?>(null) }
    if (dispatcher == null || text.length < BackgroundThreshold) {
        val parser = remember(math) { GrowingBlocks(math) }
        val result = remember(parser, text) { Parsed(text, parser.parse(text)) }
        // 从同步切换到后台解析时保留已显示的前缀。
        if (dispatcher != null) SideEffect { parsed = result }
        return result.blocks
    }
    val latest by rememberUpdatedState(text)
    LaunchedEffect(math, dispatcher) {
        val parser = GrowingBlocks(math)
        snapshotFlow { latest }.conflate().collect { source ->
            val result = withContext(dispatcher) { parser.parse(source) }
            // 追加中先展示已经完成的部分，替换文档后不能显示旧内容。
            if (latest.startsWith(source)) parsed = Parsed(source, result)
        }
    }
    return parsed?.takeIf { text.startsWith(it.source) }?.blocks
}

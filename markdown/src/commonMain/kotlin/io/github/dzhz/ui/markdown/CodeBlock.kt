package io.github.dzhz.ui.markdown

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 一块代码：长行不折，整块左右滑。
 *
 * @param language 语言名（`kotlin`、`py`、`ts`……），认得就按它上色，不认得照常显示
 */
@Composable
fun CodeBlock(
    code: String,
    modifier: Modifier = Modifier,
    language: String = "",
    background: Color = DzhzTheme.colors.fill,
    color: Color = DzhzTheme.colors.ink,
    style: TextStyle = DzhzTheme.type.note.copy(fontFamily = FontFamily.Monospace),
) = Column(modifier.fillMaxWidth()) {
    val dark = LocalIsDarkTheme.current
    val cache = LocalMarkdownCache.current
    val painted = remember(code, language, dark) {
        val syntax = fenceLanguage(language)
        if (syntax == null || cache == null || code.length > 4096) {
            highlightCode(code, syntax, codeTheme(dark))
        } else {
            checkNotNull(cache.code.getOrCompute(CodeKey(code, syntax, dark)) {
                highlightCode(code, syntax, codeTheme(dark))
            })
        }
    }
    val scroll = rememberScrollState()
    Box(
        Modifier.fillMaxWidth()
            .background(background, ContinuousRoundedShape(Corners.Block))
            .ownsHorizontalDrag().horizontalScroll(scroll)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) { BasicText(painted, style = style.merge(color = color), softWrap = false) }
    HorizontalScrollHint(scroll, color)
}

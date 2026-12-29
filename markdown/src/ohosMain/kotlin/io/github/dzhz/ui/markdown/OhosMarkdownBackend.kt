package io.github.dzhz.ui.markdown

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.Density
import com.hrm.latex.renderer.Latex
import com.hrm.latex.renderer.measure.LatexMeasurerState
import com.hrm.latex.renderer.model.LatexConfig

internal const val backgroundMarkdown = true
internal const val cacheInlineFormula = true

/** CPF LaTeX 1.4 提供测量和排版，行内占位由 Compose 按当前窗口密度计算。 */
internal fun LatexMeasurerState.inlineFormula(
    tex: String, config: LatexConfig, dark: Boolean, density: Density,
): InlineTextContent? {
    val size = measure(tex, config, dark) ?: return null
    if (size.widthPx <= 0f || size.heightPx <= 0f || !size.widthPx.isFinite() || !size.heightPx.isFinite()) return null
    val box = with(density) {
        Placeholder(size.widthPx.toSp(), size.heightPx.toSp(), PlaceholderVerticalAlign.TextCenter)
    }
    return InlineTextContent(box) { Latex(tex, config = config, isDarkTheme = dark) }
}

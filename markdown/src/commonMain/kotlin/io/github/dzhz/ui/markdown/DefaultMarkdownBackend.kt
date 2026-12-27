package io.github.dzhz.ui.markdown

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.unit.Density
import com.hrm.latex.renderer.measure.LatexMeasurerState
import com.hrm.latex.renderer.model.LatexConfig

internal fun parseBlocks(text: String, parseMath: Boolean = true): List<MdBlock> =
    parseBasicBlocks(text, parseMath)

// 1.6 的测量器已保存密度，鸿蒙版 1.4 需要由调用方提供。
internal fun LatexMeasurerState.inlineFormula(
    tex: String,
    config: LatexConfig,
    dark: Boolean,
    @Suppress("UNUSED_PARAMETER") density: Density,
): InlineTextContent? = inlineContent(tex, config, dark)

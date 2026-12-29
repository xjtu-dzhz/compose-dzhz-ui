package io.github.dzhz.ui.media

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.rememberRevealProgress
import io.github.dzhz.ui.theme.DzhzTheme

/** 一句居中的衬线体引文，下面可用 [caption] 标明出处。[quote] 缺失或空白时仅显示落款。 */
@Composable
fun Epigraph(quote: String?, caption: String = "", modifier: Modifier = Modifier) {
    val verse = quote?.takeIf { it.isNotBlank() }
    if (verse == null && caption.isBlank()) return
    val colors = DzhzTheme.colors
    val reveal = rememberRevealProgress(spec = tween(900), skip = LocalReducedEffects.current)
    Column(
        modifier.fillMaxWidth().graphicsLayer {
            alpha = reveal.value
            translationY = (1f - alpha) * 14.dp.toPx()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (verse != null) {
            Text(
                "“",
                modifier = Modifier.height(with(LocalDensity.current) { 34.sp.toDp() }).clearAndSetSemantics {},
                fontFamily = FontFamily.Serif,
                fontSize = 54.sp,
                lineHeight = 54.sp,
                color = colors.accent.copy(alpha = 0.32f),
            )
            Text(
                epigraphLines(verse),
                modifier = Modifier.padding(horizontal = 16.dp),
                fontFamily = FontFamily.Serif,
                fontSize = 21.sp,
                lineHeight = 36.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = colors.ink,
            )
        }
        if (caption.isNotBlank()) {
            Text(
                caption,
                modifier = if (verse == null) Modifier else Modifier.padding(top = 12.dp),
                style = DzhzTheme.type.note,
                letterSpacing = 1.sp,
                color = colors.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 两个短句在标点后分行。长句自然折行，已有的分行保持原样。 */
internal fun epigraphLines(quote: String): String {
    if ('\n' in quote || '\r' in quote) return quote
    val cut = quote.indexOfFirst { it == '，' || it == '；' } + 1
    if (cut !in 2..14 || quote.length - cut !in 1..14) return quote
    return quote.substring(0, cut) + "\n" + quote.substring(cut)
}

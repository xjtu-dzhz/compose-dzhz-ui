// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import io.github.dzhz.ui.controls.DecoratedBasicText

@Composable
internal fun GlassText(
    modifier: Modifier = Modifier,
    text: String,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalGlassTextStyle.current,
) {
    val contentColor = if (color.isSpecified) color else if (style.color.isSpecified) style.color else GlassTheme.contentColor
    DecoratedBasicText(text, modifier, style.merge(TextStyle(color = contentColor, fontSize = fontSize,
        fontWeight = fontWeight, textAlign = textAlign ?: TextAlign.Unspecified, lineHeight = lineHeight)),
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, overlayColor = contentColor)
}

@Composable
internal fun GlassIcon(modifier: Modifier = Modifier, imageVector: ImageVector, contentDescription: String?,
    tint: Color = GlassTheme.contentColor) {
    GlassIcon(modifier, rememberVectorPainter(imageVector), contentDescription, tint)
}

@Composable
internal fun GlassIcon(modifier: Modifier = Modifier, painter: Painter, contentDescription: String?,
    tint: Color = GlassTheme.contentColor) {
    // Image 的默认图片语义与 M3 Icon 不同，装饰图标不建立额外语义节点。
    val semantics = if (contentDescription == null) Modifier else Modifier.semantics {
        this.contentDescription = contentDescription
        role = Role.Image
    }
    Image(painter, null, modifier.then(semantics), colorFilter = if (tint.isSpecified) ColorFilter.tint(tint) else null)
}

// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.WithTextOverlay
import io.github.dzhz.ui.controls.rememberDecoratedText
import kotlin.math.roundToInt

/** COUI 语义排版预设，可通过 [rememberGlassTextStyle] 获取 Compose 样式。 */
enum class GlassTextKind(internal val size: Float, internal val family: String, internal val weight: Int) {
    /** 列表项的主文字，例如选项名或操作名。 */
    ItemTitle(16f, "sans-serif-medium", 500),

    /** 列表项的次要文字，用于补充说明主文字。 */
    ItemSummary(13f, "sans-serif", 400),

    /** 紧凑顶栏的参考排版。顶栏默认标题取此处的字号，字体和字重沿用 [HomeTitle]。 */
    TopBar(18f, "sans-serif-medium", 550),

    /** 主页和大标题顶栏的展开样式，也是普通顶栏默认字体与字重的来源。 */
    HomeTitle(40f, "sans-serif-semibold", 700),

    /** 常驻搜索栏的输入文字和占位提示。 */
    Search(15f, "sans-serif", 400),

    /** 列表项末端的当前值或状态，字号以 dp 固定。 */
    ItemValue(14f, "sans-serif", 400),

    /** 分组容器上方的标题。 */
    GroupTitle(12f, "sans-serif-medium", 500),

    /** 分组下方的说明文字，默认从起始侧对齐。 */
    GroupFooter(12f, "sans-serif", 400),
}

/** 系统资源决定排版；列表项标题和说明文字默认起始对齐。 */
@Composable
fun Text(modifier: Modifier = Modifier, text: String, kind: GlassTextKind, color: Color = Color.Unspecified,
    onLineCount: (Int) -> Unit = {}, textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip) {
    val style = rememberGlassTextStyle(kind)
    val resolvedColor = color.takeOrElse { GlassTheme.contentColor }
    val resolvedStyle = style.copy(
        color = resolvedColor,
        textAlign = textAlign ?: when (kind) {
            GlassTextKind.ItemTitle, GlassTextKind.ItemSummary,
            GlassTextKind.GroupFooter -> TextAlign.Start
            else -> TextAlign.Center
        },
    )
    val decorated = rememberDecoratedText(text)
    if (decorated == null) {
        BasicText(text, modifier, style = resolvedStyle, onTextLayout = { onLineCount(it.lineCount) }, maxLines = maxLines, overflow = overflow)
        return
    }
    WithTextOverlay(modifier, { onLineCount(it.lineCount) }, decorated.drawOverlay, { resolvedColor }, overflow) { mod, layout ->
        BasicText(decorated.text, mod, style = resolvedStyle, onTextLayout = layout, maxLines = maxLines, overflow = overflow, inlineContent = decorated.inlineContent)
    }
}

@Composable
fun rememberGlassTextStyle(kind: GlassTextKind): TextStyle = rememberGlassTextStyle(kind, kind.weight)

@Composable
internal fun rememberGlassSystemTextStyle(kind: GlassTextKind, size: Float = kind.size): TextStyle {
    // Compose 的已加载字体会直接返回 Typeface，需在创建字体前应用系统字重补偿。
    return rememberGlassTextStyle(kind, glassSystemFontWeight(kind.weight), size)
}

@Composable
private fun rememberGlassTextStyle(kind: GlassTextKind, weight: Int, size: Float = kind.size): TextStyle {
    val density = LocalDensity.current
    return remember(kind, weight, size, density) {
        val pixels = if (kind == GlassTextKind.ItemValue) size * density.density
            else with(density) { size.sp.toPx().roundToInt().toFloat() }
        glassTextStyle(kind.family, weight, pixels, glassLineSpacing(kind),
            includeFontPadding = kind != GlassTextKind.TopBar && kind != GlassTextKind.HomeTitle,
            density = density)
    }
}

private fun glassLineSpacing(kind: GlassTextKind): Float = when (kind) {
    GlassTextKind.GroupTitle -> 1.143f
    GlassTextKind.GroupFooter -> 1.143f
    GlassTextKind.ItemTitle -> 1.158f
    GlassTextKind.TopBar -> 1.1429f
    GlassTextKind.ItemSummary -> 1.1739f
    GlassTextKind.HomeTitle -> 1f
    GlassTextKind.Search -> 1.1321f
    GlassTextKind.ItemValue -> 1.2245f
}

package io.github.dzhz.ui.controls

import io.github.dzhz.ui.lists.ExpandArrow
import io.github.dzhz.ui.LocalUiWords
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.surface.ContinuousCapsule
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import io.github.dzhz.ui.overlay.rememberTapOrigin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.theme.Corners

/**
 * 跟在标题或一句话旁边的次要动作：「全部 ›」「撤回」。平时只有字，按下时背后浮出一块淡底，箭头往前挪一点。
 * 重试、上一页这种真要动手的操作，用 [PillButton] 的小号。
 *
 * @param expanded 点了在下面展开、收起内容的：给出现在是不是展开着，右边画一个上下翻的箭头
 * @param style 跟在一行小字后面时换成那一行的字样
 * @param contentPadding 点按区域。紧挨标题的用默认的 [TextLinkDefaults.InlinePadding]；自己占一块地方的用 [TextLinkDefaults.TouchPadding]
 */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    chevron: Boolean = false,
    color: Color = DzhzTheme.colors.accent,
    contentPadding: PaddingValues = TextLinkDefaults.InlinePadding,
    style: TextStyle = DzhzTheme.type.small,
    expanded: Boolean? = null,
) {
    val words = LocalUiWords.current
    val tint = if (enabled) color else color.copy(alpha = 0.38f)
    val origin = rememberTapOrigin(TextLinkDefaults.CornerRadius, enabled)
    val source = remember { MutableInteractionSource() }
    val held by source.collectIsPressedAsState()
    val back = animateFloatAsState(if (held) 1f else 0f, if (held) tween(70) else tween(300))
    val push = animateFloatAsState(if (held) 1f else 0f, spring(0.5f, 420f))
    Row(
        modifier.then(origin.modifier).clip(ContinuousCapsule)
            .drawBehind {
                if (back.value > 0.01f) scale(0.86f + 0.14f * back.value) { drawRoundRect(tint, cornerRadius = CornerRadius(size.height / 2f), alpha = 0.13f * back.value) }
            }
            .clickable(source, null, enabled = enabled, role = Role.Button, onClick = origin.wrap(onClick))
            .then(if (expanded == null) Modifier else Modifier.semantics { stateDescription = if (expanded) words.expanded else words.collapsed })
            .padding(contentPadding),
        // 外面给了宽度（撑满一行、平分一行）时文字居中
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = style, color = tint, fontWeight = FontWeight.Medium)
        if (expanded != null) ExpandArrow(expanded, Modifier.padding(start = 3.dp), tint)
        if (chevron) Icon(Glyphs.ArrowRight, null, Modifier.size(16.dp).graphicsLayer { translationX = 3.dp.toPx() * push.value }, tint = tint)
    }
}

object TextLinkDefaults {
    val CornerRadius = Corners.Block

    /** 嵌在标题行里：贴着标题，不把行撑高。 */
    val InlinePadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)

    /**
     * 单独放的文字按钮：点得到的范围够 48dp 高，跟着字号放大。
     */
    val TouchPadding: PaddingValues
        @Composable get() = with(LocalDensity.current) {
            PaddingValues(horizontal = 16.dp + 8.sp.toDp(), vertical = 13.dp + 3.sp.toDp())
        }
}

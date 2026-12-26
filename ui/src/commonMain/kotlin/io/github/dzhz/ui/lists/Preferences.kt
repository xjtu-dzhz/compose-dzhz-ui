package io.github.dzhz.ui.lists

import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.core.tween
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import io.github.dzhz.ui.surface.LocalInCard
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.controls.Switch
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes

/** 设置行的尺寸：行最矮 60dp，左边图标 24dp、离文字 16dp，分隔线从文字起点开始。数值参考 COUI-Kit 的设置页。 */
object PreferenceSpec {
    val cardCorner = Corners.Card
    val cardHorizontalMargin = 16.dp
    val cardVerticalMargin = 4.dp
    val rowMinHeight = 60.dp
    val rowPaddingHorizontal = 16.dp
    val rowPaddingVertical = 10.dp
    val iconSize = 24.dp
    val iconSpacing = 16.dp
    val summarySpacing = 2.dp
    val titleSize = TextSizes.Body
    val summarySize = TextSizes.Note
    val valueSize = TextSizes.Small
    val valueMaxWidth = 162.dp
}

/** 一组设置：一张圆角卡片，条目挨着排，靠留白分开，不画线。 */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Column(
    modifier.fillMaxWidth().padding(horizontal = PreferenceSpec.cardHorizontalMargin, vertical = PreferenceSpec.cardVerticalMargin)
        .clip(ContinuousRoundedShape(PreferenceSpec.cardCorner)).background(DzhzTheme.colors.card),
) { CompositionLocalProvider(LocalInCard provides true) { content() } }

/**
 * 一条设置项。标题 + 可选摘要 + 可选左侧图标 + 右侧内容（值 / 箭头 / 开关 / 自定义）。
 * 给了 [onClick] 才有整行点击与按压反馈。[selected] 垫一层淡底，分栏时标出右边正开着哪一项；[below] 接在标题下面，放滑杆这类要整行宽的。
 * [danger] 给退出登录、删除这类：标题是警示色。
 */
@Composable
fun PreferenceItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: (@Composable () -> Unit)? = null,
    value: String? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    below: (@Composable () -> Unit)? = null,
    danger: Boolean = false,
    onClickLabel: String? = null,
) {
    if (below != null) {
        Column(modifier) {
            PreferenceItem(title, Modifier, summary, icon, value, showChevron, enabled, onClick, trailing, selected, danger = danger, onClickLabel = onClickLabel)
            Box(Modifier.padding(horizontal = PreferenceSpec.rowPaddingHorizontal).padding(bottom = PreferenceSpec.rowPaddingVertical)) { below() }
        }
        return
    }
    val colors = DzhzTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    val push = animateFloatAsState(if (held) 1f else 0f, spring(0.5f, 420f))
    val here = animateFloatAsState(if (selected) 1f else 0f, tween(220))
    val ground = LayerColors.button
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (here.value < 0.01f) return@drawBehind
                // 正开着的那一项：左右各缩一点的圆角底
                val gap = 6.dp.toPx()
                val r = Corners.Menu.toPx()
                drawPath(Path().apply { addContinuousRoundRect(Rect(gap, 2.dp.toPx(), size.width - gap, size.height - 2.dp.toPx()), r, r) }, ground, here.value)
            }
            .then(if (selected) Modifier.semantics { this.selected = true } else Modifier)
            .defaultMinSize(minHeight = PreferenceSpec.rowMinHeight)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = appSinkFeedback(sink = false),
                        onClickLabel = onClickLabel,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(
                horizontal = PreferenceSpec.rowPaddingHorizontal,
                vertical = PreferenceSpec.rowPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Box(Modifier.padding(end = PreferenceSpec.iconSpacing)) { icon() }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PreferenceSpec.summarySpacing),
        ) {
            Text(
                text = title,
                fontSize = PreferenceSpec.titleSize,
                fontWeight = FontWeight.Medium,
                color = if (!enabled) colors.muted.copy(alpha = 0.5f) else if (danger) colors.danger else colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    fontSize = PreferenceSpec.summarySize,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                fontSize = PreferenceSpec.valueSize,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .padding(start = PreferenceSpec.iconSpacing)
                    .widthIn(max = PreferenceSpec.valueMaxWidth),
            )
        }
        if (showChevron) {
            Icon(
                Glyphs.ArrowRight,
                contentDescription = null,
                tint = colors.muted.copy(alpha = 0.6f),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp)
                    .graphicsLayer { translationX = 3.dp.toPx() * push.value },
            )
        }
        if (trailing != null) {
            Box(Modifier.padding(start = PreferenceSpec.iconSpacing)) { trailing() }
        }
    }
}

/** 跳转行：标题 + 可选摘要 + 可选图标 + 右侧箭头。 */
@Composable
fun ArrowPreference(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    PreferenceItem(
        title = title,
        modifier = modifier,
        summary = summary,
        icon = startAction,
        showChevron = true,
        enabled = enabled,
        onClick = onClick,
    )
}

/** 开关行：标题 + 可选摘要 + 可选图标 + 右侧开关。等联网结果时传 [loading]，整行和开关都点不动。 */
@Composable
fun SwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    PreferenceItem(
        title = title,
        // 整行是一个开关：读屏念出开没开，里面那颗不再单独占一站
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
            if (!enabled || loading) disabled()
        },
        summary = summary,
        icon = startAction,
        enabled = enabled,
        onClick = if (enabled && !loading) ({ onCheckedChange(!checked) }) else null,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.clearAndSetSemantics { },
                enabled = enabled,
                loading = loading,
            )
        },
    )
}

/** 设置行的前置图标：纯图标（不带圆底），24dp、直接填色。离文字多远由行来定。 */
@Composable
fun SettingsIcon(icon: ImageVector, color: Color) {
    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(PreferenceSpec.iconSize))
}

/** 分组标题：12sp / Medium，左右 32dp、上下 8dp。 */
@Composable
fun SmallTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 8.dp),
        fontSize = TextSizes.Note,
        fontWeight = FontWeight.Medium,
        color = DzhzTheme.colors.muted,
    )
}

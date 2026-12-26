package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.theme.TextSizes

/**
 * 中性的列表行：左边放什么都行，中间标题加说明，右边放什么都行。搜索结果、文件、链接、服务目录这类内容用它。
 * 自己没有底，放在 `SolidCard`、`rowGroup` 里，几条挨着排，靠留白分开。字色跟着外面走，放进带颜色的卡里不用另调。
 *
 * 有专门意思的用专门的：设置 [PreferenceItem]，消息 [MessageRow]，切换到另一条记录 [RecordRows]，排名 [RankRow]，日程 [AgendaRow]，
 * 二选一 `ChoiceTile`。
 *
 * @param overline 标题上面一行小字，写归属；[overlineAccent] 接在它后面、用警示色；[marker] 是最前面一颗色点
 * @param titleLines 标题最多几行，[noteLines] 是说明最多几行
 * @param noteColor 说明本身有含义时的颜色，例如「还有 5 分钟」；平时不给
 * @param below 说明下面再放一样东西，和标题左对齐：标签、进度
 * @param chevron 右边画个箭头，表示会进到另一页
 * @param enabled 用不了的，整行变淡。只是暂时点不动、样子不该变的（正在加载），把 [onClick] 去掉就行
 * @param onClickLabel 读屏念的「点了会怎样」，例如「打开详情」
 * @param titleModifier 挂在标题那行字上，标题要一路飞到详情页时给它共享过渡
 * @param contentPadding 外面已经留了边时改小；那时按下的底要圆角，把 `clip` 挂在 [modifier] 上
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String = "",
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
    chevron: Boolean = false,
    enabled: Boolean = true,
    overline: String = "",
    overlineAccent: String = "",
    marker: Color? = null,
    titleModifier: Modifier = Modifier,
    titleWeight: FontWeight = FontWeight.Medium,
    titleLines: Int = 2,
    noteLines: Int = 2,
    noteColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = ListRowPadding,
    onClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val source = remember { MutableInteractionSource() }
    val held by source.collectIsPressedAsState()
    val push = animateFloatAsState(if (held) 1f else 0f, spring(0.5f, 420f))
    val ink = LocalContentColor.current
    // 外面换过字色（带颜色的卡），说明就用同一个颜色淡一档，不用页面上的灰
    val quiet = if (ink == scheme.ink) scheme.muted else ink.copy(alpha = ink.alpha * 0.72f)
    val dim = Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.42f }
    val tap = when {
        onLongClick != null -> Modifier.appCombinedClickable(source, appSinkFeedback(sink = false), enabled, onClickLabel, Role.Button, onLongClick = onLongClick, onClick = onClick ?: {})
        onClick != null -> Modifier.clickable(source, appSinkFeedback(sink = false), enabled, onClickLabel, Role.Button, onClick)
        else -> Modifier
    }
    Row(modifier.fillMaxWidth().then(tap).heightIn(min = 60.dp).padding(contentPadding), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (leading != null) Box(dim) { leading() }
        Column(Modifier.weight(1f).then(dim), Arrangement.spacedBy(3.dp)) {
            if (overline.isNotBlank() || overlineAccent.isNotBlank() || marker != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (marker != null) Dot(marker, size = 7.dp)
                Text(
                    buildAnnotatedString {
                        append(overline)
                        if (overlineAccent.isBlank()) return@buildAnnotatedString
                        if (overline.isNotBlank()) append(" · ")
                        withStyle(SpanStyle(color = scheme.danger, fontWeight = FontWeight.Medium)) { append(overlineAccent) }
                    },
                    color = quiet, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text(title, titleModifier, color = ink, fontSize = TextSizes.Body, fontWeight = titleWeight, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
            if (note.isNotBlank()) Text(note, color = noteColor.takeOrElse { quiet }, style = DzhzTheme.type.note, maxLines = noteLines, overflow = TextOverflow.Ellipsis)
            below?.invoke(this)
        }
        trailing?.invoke(this)
        if (chevron) Icon(Glyphs.ArrowRight, null, dim.size(20.dp).graphicsLayer { translationX = 3.dp.toPx() * push.value }, tint = quiet.copy(alpha = quiet.alpha * 0.7f))
    }
}

/** 和设置行同一条左右边线。 */
private val ListRowPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

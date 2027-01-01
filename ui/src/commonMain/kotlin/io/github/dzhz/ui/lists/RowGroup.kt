package io.github.dzhz.ui.lists

import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.appCombinedClickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes

/**
 * 分组的列表：一组一个小标题、一张大圆角卡，里面一行一条。通知、消息、流水这类按日期分的内容用它，不要一条一张小卡。
 * 每一行仍是惰性列表自己的一项，组再长也不会一次全排出来。
 *
 * [row] 里通常放 [NewsRow]；要从这一行长成页面，把它的修饰符挂在 [NewsRow] 上，形状用给的那个。
 */
fun <T> LazyListScope.rowGroup(
    title: String,
    rows: List<T>,
    key: (T) -> Any,
    row: @Composable (item: T, shape: Shape) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "group-${key(rows.first())}", contentType = "groupTitle") {
        Text(
            title, Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
            color = DzhzTheme.colors.muted, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium,
        )
    }
    items(rows.size, key = { key(rows[it]) }, contentType = { "groupRow" }) { i ->
        val shape = remember(i == 0, i == rows.lastIndex) { GroupRowShape(i == 0, i == rows.lastIndex) }
        // 一条占两三行，靠留白分开，不画线
        Box(Modifier.clip(shape).background(LayerColors.card)) { row(rows[i], shape) }
    }
}

/** 一组里的一行：第一行圆上面两角，最后一行圆下面两角。 */
@Immutable
data class GroupRowShape(val first: Boolean, val last: Boolean, val corner: Dp = Corners.Card) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        if (!first && !last) return Outline.Rectangle(Rect(Offset.Zero, size))
        val r = with(density) { corner.toPx() }
        // 不圆的那一头伸出去一截，角弯在外面，这一行里看到的是直边
        val rect = Rect(0f, if (first) 0f else -r * 2f, size.width, if (last) size.height else size.height + r * 2f)
        val path = Path().apply { addContinuousRoundRect(rect, r, r) }
        if (first && last) return Outline.Generic(path)
        return Outline.Generic(Path.combine(PathOperation.Intersect, path, Path().apply { addRect(Rect(Offset.Zero, size)) }))
    }
}

/** 一条消息：标题最多两行，下面一行小字写来源、时间，[note] 留空就没有这一行。没读过的字重一点、左边一个小圆点；读过了圆点缩掉，字退一档。 */
@Composable
fun NewsRow(
    title: String,
    note: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unread: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = DzhzTheme.colors
    val words = LocalUiWords.current
    val firstLine = with(LocalDensity.current) { TitleLine.toDp() }
    val dot = animateFloatAsState(if (unread) 1f else 0f, spring(0.8f, 420f))
    Row(
        modifier.fillMaxWidth().background(LayerColors.card)
            .appCombinedClickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), onClick = onClick, onLongClick = onLongClick)
            .semantics { if (unread) stateDescription = words.unreadOne }
            .padding(end = RowEdge, top = 15.dp, bottom = 15.dp),
    ) {
        Box(Modifier.size(RowEdge, firstLine).drawBehind { drawCircle(colors.accent, 3.5.dp.toPx() * dot.value) })
        Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) {
            Text(
                title, color = if (unread) colors.ink else colors.ink.copy(alpha = 0.72f), fontSize = TextSizes.Body, lineHeight = TitleLine,
                fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (note.isNotBlank()) Text(note, color = colors.muted, fontSize = TextSizes.Note, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val RowEdge = 20.dp
/** 标题一行的高。圆点按它居中，系统字号调大后仍对着第一行。 */
private val TitleLine = 22.sp

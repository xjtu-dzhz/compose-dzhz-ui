package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.dzhz.ui.controls.TextLink
import io.github.dzhz.ui.theme.TextSizes

/**
 * 一行署名：谁、什么身份、什么时候。帖子、评论、留言的开头用它；名字太长时让名字省略，标签和时间不被挤掉。
 *
 * 头像、名字、时间各自飞到详情页时，共享过渡分别挂在 [avatar] 里的头像、[nameModifier]、[metaModifier] 上。
 *
 * @param meta 名字下面一行，一般是时间
 * @param avatar 不给就只有字：评论里头像单独站在左边，正文和名字左对齐
 * @param tags 名字后面的身份，放 `Tag`
 * @param trailing 最右边，例如这条属于哪一类
 * @param action 跟在时间后面的一个小动作，例如「回复」；要给 [onAction]
 */
@Composable
fun Byline(
    name: String,
    modifier: Modifier = Modifier,
    meta: String = "",
    avatar: (@Composable () -> Unit)? = null,
    tags: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    action: String = "",
    onAction: (() -> Unit)? = null,
    nameModifier: Modifier = Modifier,
    metaModifier: Modifier = Modifier,
) {
    val quiet = DzhzTheme.colors.muted
    val small = DzhzTheme.type.note
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        avatar?.invoke()
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f, fill = false).then(nameModifier), fontSize = TextSizes.Small, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                tags?.invoke(this)
            }
            val acts = action.isNotBlank() && onAction != null
            if (meta.isNotBlank() || acts) Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotBlank()) Text(meta, Modifier.weight(1f, fill = false).then(metaModifier), color = quiet, style = small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (acts) {
                    if (meta.isNotBlank()) Text(" · ", color = quiet, style = small)
                    // 能按的地方比字大一圈，不占版面
                    TextLink(action, onAction, Modifier.spill(10.dp, 8.dp), color = LocalContentColor.current, style = small)
                }
            }
        }
        trailing?.invoke(this)
    }
}

/** 四周各多占一截，报给外面的大小不变。 */
private fun Modifier.spill(x: Dp, y: Dp): Modifier = layout { measurable, constraints ->
    val dx = x.roundToPx()
    val dy = y.roundToPx()
    val placed = measurable.measure(constraints.offset(dx * 2, dy * 2))
    layout(constraints.constrainWidth(placed.width - dx * 2), constraints.constrainHeight(placed.height - dy * 2)) { placed.place(-dx, -dy) }
}

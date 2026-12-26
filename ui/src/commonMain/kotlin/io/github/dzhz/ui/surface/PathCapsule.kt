package io.github.dzhz.ui.surface

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.page.ownsHorizontalDrag

/**
 * 层级路径：整条路径一个浅底胶囊，段与段之间一个细箭头；上级是灰字、点了跳回那一级，
 * 当前所在那一级是白底凸起的一段。路径太长时中间折成「…」，点「…」展开全路径。
 *
 * 第 0 段是根，画成一个小房子（文字作无障碍说明）。文件夹、分类树共用。
 *
 * @param onJump 点了第几段（当前那段点不了）。
 */
@Composable
fun PathCapsule(
    segments: List<String>,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 超过这么多段就把中间折起来（根和最后两段总在）。 */
    collapseAbove: Int = 4,
) {
    if (segments.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    // 走到别的层级就重新折起来
    LaunchedEffect(segments.size) { expanded = false }
    val muted = DzhzTheme.colors.muted
    val last = segments.lastIndex
    val shown: List<Int?> = if (expanded || segments.size <= collapseAbove) segments.indices.toList()
    else listOf(0, null) + listOf(last - 1, last)
    Row(
        modifier
            .clip(ContinuousCapsule)
            .background(DzhzTheme.colors.fill)
            .animateContentSize()
            .ownsHorizontalDrag().horizontalScroll(rememberScrollState())
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        shown.forEachIndexed { n, i ->
            if (n > 0) Icon(
                Glyphs.ArrowRight,
                contentDescription = null,
                tint = muted.copy(alpha = 0.6f),
                modifier = Modifier.size(14.dp),
            )
            when {
                i == null -> Segment("…", current = false, onClick = { expanded = true })
                i == 0 && i != last -> Box(
                    Modifier.clip(ContinuousCapsule).clickable(onClickLabel = segments[0]) { onJump(0) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) { Icon(Glyphs.Home, contentDescription = segments[0], tint = muted, modifier = Modifier.size(15.dp)) }
                else -> Segment(segments[i], current = i == last, onClick = { onJump(i) })
            }
        }
    }
}

@Composable
private fun Segment(text: String, current: Boolean, onClick: () -> Unit) {
    val shape = ContinuousCapsule
    Text(
        text,
        style = DzhzTheme.type.note,
        fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
        color = if (current) DzhzTheme.colors.ink else DzhzTheme.colors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = (
            if (current) Modifier.shadow(1.dp, shape).clip(shape).background(LayerColors.card)
            else Modifier.clip(shape).clickable(onClick = onClick)
            ).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

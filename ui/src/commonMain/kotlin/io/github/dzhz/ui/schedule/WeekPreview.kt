package io.github.dzhz.ui.schedule

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import io.github.dzhz.ui.theme.deepened

/**
 * 长按周表一格浮起来的那张，放进 [WeekItemMenu.preview]：上面是那一格的颜色和名字，格子里省略掉的在这里写全；下面几行说明，空的不占地方。
 *
 * ```
 * menu = { item -> WeekItemMenu({ WeekPreview(item, listOf("周二 8:00–9:50", "东楼 201")) }) { open -> option("查看", onClick = open) } }
 * ```
 *
 * @param lines 几行说明，要紧的放第一行：什么时候、在哪儿、和谁
 */
@Composable
fun WeekPreview(title: String, color: Color, lines: List<String>, modifier: Modifier = Modifier, tag: String = "") {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    // 和格子同一个底色，浮起来时才像是它长大了
    val fill = remember(color, dark, scheme.page) { deepened(lerp(scheme.page, color, 0.92f), WEEK_CONTRAST) }
    val shown = lines.filter { it.isNotBlank() }
    Column(modifier.width(300.dp)) {
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(lerp(fill, Color.White, 0.1f), fill))).padding(horizontal = 20.dp, vertical = 18.dp),
            Arrangement.spacedBy(8.dp),
        ) {
            if (tag.isNotBlank()) Text(
                tag, Modifier.clip(ContinuousCapsule).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 9.dp, vertical = 3.dp),
                color = Color.White, fontSize = TextSizes.Note, fontWeight = FontWeight.Medium,
            )
            Text(title, color = Color.White, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
        }
        if (shown.isNotEmpty()) Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.spacedBy(6.dp)) {
            shown.forEachIndexed { i, line ->
                Text(line, color = if (i == 0) scheme.ink else scheme.muted, style = DzhzTheme.type.small, fontWeight = if (i == 0) FontWeight.Medium else FontWeight.Normal)
            }
        }
    }
}

/** 名字、颜色、小标签直接取 [item] 的。 */
@Composable
fun WeekPreview(item: WeekItem, lines: List<String>, modifier: Modifier = Modifier) = WeekPreview(item.title, item.color, lines, modifier, item.tag)

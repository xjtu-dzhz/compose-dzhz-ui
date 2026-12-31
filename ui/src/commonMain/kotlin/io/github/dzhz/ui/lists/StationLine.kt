package io.github.dzhz.ui.lists

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.TextSizes

/** 一站。[time] 写在右边，[note] 在名字下面。 */
@Immutable
class Station(val name: String, val time: String = "", val note: String = "")

/**
 * 竖着的一串站点：左边一条粗圆的软轨道，走过的那段灌上颜色，每站是轨道里的一颗白点。
 *
 * 不知道走到哪儿的（时刻表、步骤说明）不给 [at]：画成一条细线串着的圆点，不留等着灌满的轨道。
 *
 * @param at 走到哪儿了，2.5 是第三站和第四站正中间；负数是还没出发，整条都是淡的
 * @param color 走过那段的颜色；不给 [at] 时是线和圆点的颜色
 */
@Composable
fun StationLine(stations: List<Station>, modifier: Modifier = Modifier, at: Float? = null, color: Color = DzhzTheme.colors.accent) {
    val scheme = DzhzTheme.colors
    val centers = remember(stations) { FloatArray(stations.size) }
    val reach = animateFloatAsState((at ?: -1f).coerceIn(-1f, (stations.size - 1).toFloat()), spring(1f, 60f, 0.001f))
    val rest = LayerColors.button
    Column(
        modifier.fillMaxWidth().drawBehind {
            if (stations.isEmpty()) return@drawBehind
            val wide = 16.dp.toPx()
            val r = wide / 2f
            // 对着名字那一行的正中，不是整站的正中
            fun y(i: Int) = centers[i.coerceIn(stations.indices)] + 9.dp.toPx() + 11.sp.toPx()
            val x = r
            if (at == null) {
                drawLine(color.copy(alpha = 0.3f), Offset(x, y(0)), Offset(x, y(stations.lastIndex)), 2.5.dp.toPx())
                stations.indices.forEach { i ->
                    val end = i == 0 || i == stations.lastIndex
                    drawCircle(color, (if (end) 5.dp else 3.5.dp).toPx(), Offset(x, y(i)))
                }
                return@drawBehind
            }
            drawRoundRect(rest, Offset(0f, y(0) - r), Size(wide, y(stations.lastIndex) - y(0) + wide), CornerRadius(r))
            val now = reach.value
            if (now >= 0f) {
                val i = now.toInt()
                val end = y(i) + (y(i + 1) - y(i)) * (now - i)
                val top = y(0) - r
                drawRoundRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.3f), color), top, end + r), Offset(0f, top), Size(wide, end - y(0) + wide), CornerRadius(r))
                // 走到的地方有一团光
                val far = 26.dp.toPx()
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.3f), color.copy(alpha = 0f)), Offset(x, end), far), far, Offset(x, end))
            }
            stations.indices.forEach { i -> drawCircle(Color.White, (if (now >= i - 0.02f && now < i + 0.5f) 4.4.dp else 2.8.dp).toPx(), Offset(x, y(i)), if (now >= i - 0.02f) 1f else 0.9f) }
        },
    ) {
        stations.forEachIndexed { i, station ->
            val past = at != null && at >= 0f && i < at - 0.5f
            Row(
                Modifier.fillMaxWidth().onPlaced { centers[i] = it.positionInParent().y }.padding(start = 32.dp).padding(vertical = 9.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(station.name, color = scheme.ink.copy(alpha = if (past) 0.5f else 1f), fontSize = TextSizes.Body, lineHeight = 22.sp, fontWeight = if (i == 0 || i == stations.lastIndex) FontWeight.Medium else FontWeight.Normal)
                    if (station.note.isNotBlank()) Text(station.note, color = scheme.muted, style = DzhzTheme.type.note)
                }
                if (station.time.isNotBlank()) Text(station.time, color = scheme.muted, fontSize = TextSizes.Small, lineHeight = 22.sp)
            }
        }
    }
}

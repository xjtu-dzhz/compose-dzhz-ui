package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.heightIn
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.surface.reachLight
import io.github.dzhz.ui.surface.LayerColors
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes

/**
 * 日程里的一行，时间在最前面，每行一样高。没开始的没有底；开始时色块从时间那颗胶囊里长出来铺满整行，光从时间那里往右照，进行得越久照得越远。
 * 有色块就是正在进行，截图也分得清。
 *
 * @param progress 进行到几成，0 到 1；null 是没在进行
 * @param hint 右边一句：「22 分后」「还剩 12 分」，里面的数字会滚。多近才写由外面定，不写就空着
 * @param past 已经过去的，整行淡下去
 */
@Composable
fun AgendaRow(
    title: String, time: String, color: Color, modifier: Modifier = Modifier, note: String = "", progress: Float? = null, hint: String = "", past: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val going = progress != null
    val grown = animateFloatAsState(if (going) 1f else 0f, if (going) spring(0.9f, 170f, 0.001f) else tween(260))
    val run = animateFloatAsState(progress?.coerceIn(0f, 1f) ?: 0f, spring(1f, 90f, 0.001f))
    val seen = animateFloatAsState(if (past) 0.4f else 1f, tween(400))
    val ink by animateColorAsState(if (going) Color.White else scheme.ink, tween(280))
    val card = LayerColors.card
    val word = lerp(color, scheme.ink, if (dark) 0.3f else 0.2f)
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).clip(ContinuousRoundedShape(20.dp))
            .then(
                if (onClick == null) Modifier else Modifier.clickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), role = Role.Button, onClick = onClick),
            )
            .drawBehind {
                val t = grown.value
                if (t <= 0.002f) return@drawBehind
                // 从时间胶囊那么大长到整行，圆角一路跟着
                val from = Rect(Offset(12.dp.toPx(), (size.height - 36.dp.toPx()) / 2f), Size(64.dp.toPx(), 36.dp.toPx()))
                fun mix(a: Float, b: Float) = a + (b - a) * t
                val box = Rect(mix(from.left, 0f), mix(from.top, 0f), mix(from.right, size.width), mix(from.bottom, size.height))
                val r = mix(18.dp.toPx(), 20.dp.toPx())
                val seen2 = (t * 3f).coerceIn(0f, 1f)
                clipPath(Path().apply { addContinuousRoundRect(box, r, r) }) {
                    reachLight(card, color, Offset(44.dp.toPx(), center.y), size.width * (0.26f + 1.15f * run.value), strong = if (dark) 0.34f else 0.27f, alpha = seen2)
                }
            }
            .graphicsLayer { alpha = seen.value }.padding(start = 12.dp, end = 18.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(64.dp, 36.dp).clip(ContinuousCapsule).drawBehind {
                val t = grown.value.coerceIn(0f, 1f)
                if (t > 0f) drawCircle(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.14f), color)), size.width * 1.1f * t, Offset(center.x, size.height))
            },
            Alignment.Center,
        ) { Text(time, Modifier.padding(horizontal = 6.dp).shrinkToFit(), color = ink, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (note.isNotBlank()) Text(note, color = scheme.muted, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (hint.isNotBlank()) RollText(hint, color = word, fontSize = TextSizes.Small, fontWeight = FontWeight.Medium)
    }
}

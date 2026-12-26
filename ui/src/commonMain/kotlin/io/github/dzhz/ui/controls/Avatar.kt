package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.fields.clearing
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.max

/**
 * 头像，圆的是人（圆角方的 [IconTile] 是东西）。没有图时写一个字，底色按名字挑，同一个人在哪儿都一样。
 * 两到四个字的中文名写最后一个字，姓容易撞；其余写首字母。
 *
 * @param image 图，铺满；[loaded] 变成 true 时由糊变清地盖上来
 */
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 40.dp, color: Color = Color.Unspecified, loaded: Boolean = true, image: (@Composable BoxScope.() -> Unit)? = null) {
    val hue = color.takeOrElse { remember(name) { Brights.of(name) } }
    val seen = animateFloatAsState(if (loaded) 1f else 0f, tween(420))
    Box(modifier.size(size).clip(ContinuousCapsule).background(Brush.linearGradient(listOf(lerp(hue, Color.White, 0.24f), hue))), Alignment.Center) {
        Text(remember(name) { avatarLetter(name) }, color = Color.White, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Medium, maxLines = 1)
        if (image != null) Box(Modifier.matchParentSize().clearing { seen.value }, Alignment.Center, content = image)
    }
}

internal fun avatarLetter(name: String): String {
    val shown = name.trim()
    if (shown.isEmpty()) return ""
    if (shown.length in 2..4 && shown.all { it in '\u4e00'..'\u9fff' }) return shown.takeLast(1)
    // 表情这类占两个 char 的，不能切开
    return (if (shown.length > 1 && shown[0].isHighSurrogate()) shown.take(2) else shown.take(1)).uppercase()
}

/** 几个人叠在一起：后面那个真的切掉一道弧，不描白边，垫什么底都干净。最多画 [max] 个，多的写数。 */
@Composable
fun AvatarStack(names: List<String>, modifier: Modifier = Modifier, size: Dp = 32.dp, max: Int = 4) = Row(
    modifier.clearAndSetSemantics { contentDescription = names.joinToString() }, Arrangement.spacedBy(-size * 0.28f), Alignment.CenterVertically,
) {
    names.take(max).forEachIndexed { i, name ->
        Avatar(name, if (i == 0) Modifier else Modifier.bite(size), size)
    }
    if (names.size > max) Text("+${names.size - max}", Modifier.padding(start = size * 0.28f + 6.dp), color = DzhzTheme.colors.muted, fontSize = TextSizes.Note)
}

private fun Modifier.bite(size: Dp): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    drawCircle(Color.Black, (size / 2 + 2.dp).toPx(), Offset((-size * 0.22f).toPx(), center.y), blendMode = BlendMode.Clear)
}

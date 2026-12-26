package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.max

/** 一条里的配图：一张铺满，两张并排，三张以上是方的并排，放不下的在最后一张上写「+4」。
 * 每格画什么由 [picture] 定，把给的修饰符挂上；图要一路飞走时把它挂在共享过渡的里面，「+4」跟着一起飞。 */
@Composable
fun PictureStrip(count: Int, modifier: Modifier = Modifier, max: Int = 3, picture: @Composable (Int, Modifier) -> Unit) {
    val shown = minOf(count, max)
    if (shown <= 0) return
    if (shown == 1) return picture(0, modifier.fillMaxWidth().height(176.dp))
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        repeat(shown) { i ->
            Box(Modifier.weight(1f).aspectRatio(if (shown == 2) 4f / 3f else 1f)) {
                picture(i, Modifier.fillMaxSize().then(if (i == shown - 1 && count > shown) Modifier.restCount(count - shown) else Modifier))
            }
        }
    }
}

/** 压在图上的「+4」。 */
@Composable
private fun Modifier.restCount(more: Int): Modifier {
    val style = TextStyle(Color.White, TextSizes.Large, FontWeight.Medium, fontFamily = DzhzTheme.type.body.fontFamily)
    val text = rememberTextMeasurer().measure("+$more", style)
    val shape = remember { ContinuousRoundedShape(Corners.Menu) }
    return drawWithContent {
        drawContent()
        drawOutline(shape.createOutline(size, layoutDirection, this), Color.Black, alpha = 0.36f)
        drawText(text, topLeft = Offset((size.width - text.size.width) / 2f, (size.height - text.size.height) / 2f))
    }
}

package io.github.dzhz.ui.media

import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.theme.LocalContentColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners

/** 二维码、条码的点阵：[dark] 问第几列第几行是不是黑的。 */
@Immutable
class CodeDots(val columns: Int, val rows: Int, val dark: (Int, Int) -> Boolean)

/** 把点阵画成码。[quiet] 是四周留几格白边，扫码要靠它。永远是白底黑码，和深浅色无关。 */
@Composable
fun CodePicture(code: CodeDots, modifier: Modifier = Modifier, quiet: Int = 1) = Canvas(modifier) {
    drawRect(Color.White)
    val across = code.columns + 2 * quiet
    val down = code.rows + 2 * quiet
    val w = (size.width / across).coerceAtLeast(1f)
    val h = (size.height / down).coerceAtLeast(1f)
    val left = (size.width - w * across) / 2f
    val top = (size.height - h * down) / 2f
    for (y in 0 until code.rows) for (x in 0 until code.columns) if (code.dark(x, y)) drawRect(Color.Black, Offset(left + (x + quiet) * w, top + (y + quiet) * h), Size(w, h))
}

/** 放码的白底板。给了 [onRefresh] 点一下换新的；[content] 里的码换了，由糊变清地接上。[key] 是现在这张码的身份。 */
@Composable
fun CodePlate(key: Any?, modifier: Modifier = Modifier, onRefresh: (() -> Unit)? = null, content: @Composable ColumnScope.(Any?) -> Unit) {
    val touch = rememberTouch(onRefresh != null, SpotlightPreset.OpaqueMedium2)
    val shape = ContinuousRoundedShape(Corners.Card)
    val words = LocalUiWords.current
    Box(
        if (onRefresh == null) modifier.clip(shape).background(Color.White).padding(18.dp)
        else modifier.touchable(touch).solidSurface(touch, shape, Color.White)
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = words.refresh, role = Role.Button, onClick = onRefresh).padding(18.dp),
        Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color(0xFF16181C)) {
            SoftSwap(key, blur = 12.dp) { now -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { content(now) } }
        }
    }
}

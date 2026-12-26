package io.github.dzhz.ui.surface

import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified

/** 平时没有底的图标按钮，按下时从底下浮出来的那块：就是 [PillButton] 的底和光，松手淡掉。[hue] 给了就染上一点。 */
@Composable
internal fun BoxScope.PressGround(touch: Touch, shape: Shape, hue: Color = Color.Unspecified) {
    val fill = if (hue.isSpecified) LayerColors.tint(hue) else LayerColors.button
    Box(Modifier.matchParentSize().solidSurface(touch, shape, fill, shown = { touch.rim.lit }))
}

/**
 * 一片没有底的格子里按下某一格：那一格底下浮出同样的一块，松手淡掉。整片共用一个 [touch]，挂在它的 [touchable] 后面。
 *
 * @param cellAt 手指落在哪一格；按下没有反应的（空位、已经选中的、不能点的）给 null
 */
@Composable
internal fun Modifier.pressCells(touch: Touch, corner: Dp, cellAt: Density.(at: Offset, size: Size) -> Rect?): Modifier {
    val fill = LayerColors.button
    val find by rememberUpdatedState(cellAt)
    var cell by remember { mutableStateOf<Rect?>(null) }
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press) cell = find(event.changes.first().position, size.toSize())
            }
        }
    }.drawBehind {
        val box = cell ?: return@drawBehind
        val r = corner.toPx()
        if (touch.rim.lit > 0.01f) drawSolid(Path().apply { addContinuousRoundRect(box, r, r) }, box, fill, false, touch.dark, touch.rim.lit.coerceAtMost(1f), touch)
    }
}

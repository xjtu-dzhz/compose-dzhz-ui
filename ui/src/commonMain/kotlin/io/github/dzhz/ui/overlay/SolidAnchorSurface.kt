package io.github.dzhz.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.dzhz.ui.surface.Touch
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/** 实底的元素（圆钮、胶囊、一条栏）把自己的样子交给锚点，变成别的东西时从头到尾画的是同一块底。[content] 按元素的大小铺满、居中。 */
@Composable
fun ElementAnchor.PublishSolid(fill: Color, touch: Touch? = null, content: @Composable () -> Unit) {
    val current by rememberUpdatedState(content)
    val dark = LocalIsDarkTheme.current
    PublishAppearance(remember(touch, fill, dark) { SolidAnchorSurface(fill, dark, touch) { Box(Modifier.fillMaxSize(), Alignment.Center) { current() } } })
}

@Immutable
private class SolidAnchorSurface(private val fill: Color, private val dark: Boolean, private val touch: Touch?, override val content: @Composable () -> Unit) : ElementSurface {
    override val transform: () -> ElementTransform = { touch?.transform ?: ElementTransform.Identity }

    @Composable
    override fun Surface(size: Size, frame: () -> SurfaceFrame?) = Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val now = frame() ?: return@Canvas
        val r = (now.corner ?: now.rect.minDimension).coerceAtMost(now.rect.minDimension / 2f)
        val path = Path().apply { addContinuousRoundRect(now.rect, r, r) }
        if (now.backing.alpha > 0f) drawPath(path, now.backing, now.alpha.coerceIn(0f, 1f))
        drawSolid(path, now.rect, fill, false, dark, now.alpha.coerceIn(0f, 1f))
    }
}

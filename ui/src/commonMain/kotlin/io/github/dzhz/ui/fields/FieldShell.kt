package io.github.dzhz.ui.fields

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.surface.PressGround
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.LocalInCard
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 几种输入框共用的外壳，行为只写在这一处：平时一块实底，不描边、没影子；点进去整块轻轻浮起来，按着时一团光跟着手指。不变蓝，只有光标是主色。
 * 放在白卡片里时平时是浅灰，不然看不见；浮起来时变成卡片的白。
 */
@Composable
internal fun FieldShell(focused: Boolean, corner: Dp, modifier: Modifier = Modifier, enabled: Boolean = true, fill: Color = Color.Unspecified, content: @Composable BoxScope.() -> Unit) {
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueMedium2, follow = false, press = false)
    val raised = animateFloatAsState(if (focused) 1f else 0f, spring(1f, 260f))
    val card = LayerColors.card
    val rest = fill.takeOrElse { if (LocalInCard.current) LayerColors.button.copy(alpha = 0.62f).compositeOver(card) else card }
    val shape = remember(corner) { ContinuousRoundedShape(corner) }
    // 底单独一层：字不跟着底一起裁，光标和选字的把手露得出来
    Box(modifier.touchable(touch).graphicsLayer { alpha = if (enabled) 1f else 0.5f }) {
        // 底是外面垫的（玻璃、面板自己的底）：聚焦时也不另浮一块出来
        if (fill != Color.Transparent) Box(Modifier.matchParentSize().solidSurface(touch, shape, lerp(rest, card, raised.value.coerceIn(0f, 1f)), raised = { raised.value }))
        content()
    }
}

/** 清空：一个细叉，和图标一样粗。有字时转着弹出来，没字时转着缩回去；按下才浮出一块带光的底。 */
@Composable
internal fun ClearKey(shown: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = DzhzTheme.colors
    val label = LocalUiWords.current.clear
    val out = animateFloatAsState(if (shown) 1f else 0f, spring(if (shown) 0.6f else 1f, 420f))
    val touch = rememberTouch(shown, SpotlightPreset.OpaqueSmall1, follow = false)
    if (!shown && out.value < 0.01f) return
    Box(
        modifier.touchable(touch).size(36.dp)
            .clickable(remember { MutableInteractionSource() }, null, enabled = shown, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        Alignment.Center,
    ) {
        PressGround(touch, ContinuousCapsule)
        Icon(
            Glyphs.Close, null, Modifier.size(20.dp).graphicsLayer {
                val t = out.value
                alpha = t.coerceIn(0f, 1f)
                scaleX = 0.4f + 0.6f * t
                scaleY = scaleX
                rotationZ = -90f * (1f - t)
            }, tint = scheme.muted,
        )
    }
}

/** 点了清空，字往右糊着散掉，散完才真的清。 */
@Stable
internal class Vanish(private val scope: CoroutineScope, private val calm: Boolean) {
    private val gone = Animatable(0f)
    val modifier = Modifier.graphicsLayer {
        val t = gone.value
        if (t <= 0f) return@graphicsLayer
        alpha = 1f - t
        translationX = 10.dp.toPx() * t
        val blur = 7.dp.toPx() * t
        if (blur > 0.4f) renderEffect = BlurEffect(blur, blur, TileMode.Decal)
    }

    fun run(clear: () -> Unit) {
        if (calm) return clear()
        if (gone.isRunning) return
        scope.launch {
            try { gone.animateTo(1f, tween(170)) } finally { clear() }
            gone.snapTo(0f)
        }
    }
}

@Composable
internal fun rememberVanish(): Vanish {
    val scope = rememberCoroutineScope()
    val calm = LocalReducedEffects.current
    return remember(scope, calm) { Vanish(scope, calm) }
}

package io.github.dzhz.ui.glass

import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.overlay.PublishSolid
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.glass.live.SpotlightPreset
import androidx.compose.runtime.getValue
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.IconTip
import io.github.dzhz.ui.controls.IconTipPopup
import io.github.dzhz.ui.controls.LocalIconTip
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.overlay.LocalElementAnchor
import io.github.dzhz.ui.overlay.elementAnchorSurface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** 圆钮的视觉直径（和玻璃的 `TopAppBarButton` 一致）。 */
private val FallbackVisualSize = 40.dp

/** 圆钮的交互直径：视觉是 40dp，触摸区撑到 48dp，和玻璃的最小交互尺寸一致。 */
private val FallbackTouchTargetSize = 48.dp

/** 禁用时内容的透明度，内容色乘 0.38。 */
private const val FallbackDisabledContentAlpha = 0.38f

/**
 * 没有顶栏采样源时的顶栏动作按钮：实底圆钮，尺寸和禁用态同玻璃版，光和按压同库里别的实底按钮。
 *
 * 要变成菜单、变成整页时交出 [SolidAnchorSurface]：变形从头到尾画的是同一块实底，落回来时和真按钮对得上。
 */
@Composable
internal fun GlassToolbarActionButtonFallback(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tip: IconTip = IconTip.Silent,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall2, follow = false)
    val fill = fallbackButtonFill()
    val face: @Composable () -> Unit = {
        Box(Modifier.graphicsLayer { alpha = if (enabled) 1f else FallbackDisabledContentAlpha }, Alignment.Center, content = content)
    }
    LocalElementAnchor.current?.PublishSolid(fill, touch, face)
    Box(
        modifier
            .size(FallbackTouchTargetSize)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(FallbackVisualSize)
                // 要变成别的东西时从这颗圆出发，不含外圈的触控留白
                .elementAnchorSurface(LocalElementAnchor.current)
                // 外层交来的整体缩放、变淡（见 GlassHostTransform）：兜底圆钮没有边界外的投影，套图层就行
                .glassHostLayer(LocalGlassHostTransform.current)
                .touchable(touch)
                .solidSurface(touch, ContinuousCapsule, fill),
            contentAlignment = Alignment.Center,
        ) { CompositionLocalProvider(LocalIconTip provides tip) { face() } }
        IconTipPopup(tip)
    }
}

/** 实底按钮的颜色。 */
@Composable
internal fun fallbackButtonFill(): Color = LayerColors.button

/** 胶囊文字按钮的视觉高度（和玻璃的 `TopAppBarButton(text = true)` 一致）。 */
private val FallbackTextHeight = 40.dp

/** 胶囊文字按钮的最小宽度（和玻璃版一致）。 */
private val FallbackTextMinWidth = 60.dp

/**
 * 没有顶栏采样源时的胶囊文字按钮：实底胶囊 + 文字。
 *
 * 尺寸、禁用态与玻璃版对齐——高 40dp、最少 60dp 宽、内容水平留 12dp，
 * 触摸区撑到 48dp 高。同样只在不处于顶栏表面里时用。
 */
@Composable
internal fun GlassToolbarTextButtonFallback(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall2, follow = false)
    val fill = fallbackButtonFill()
    val face: @Composable () -> Unit = {
        Text(
            text,
            color = DzhzTheme.colors.ink,
            style = DzhzTheme.type.small,
            maxLines = 1,
            modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else FallbackDisabledContentAlpha },
        )
    }
    LocalElementAnchor.current?.PublishSolid(fill, touch, face)
    Box(
        modifier
            .height(FallbackTouchTargetSize)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .widthIn(min = FallbackTextMinWidth)
                .height(FallbackTextHeight)
                .elementAnchorSurface(LocalElementAnchor.current)
                .glassHostLayer(LocalGlassHostTransform.current)
                .touchable(touch)
                .solidSurface(touch, ContinuousCapsule, fill)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) { face() }
    }
}

package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.surface.PressGround
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.pressScale
import io.github.dzhz.ui.overlay.rememberTapOrigin
import io.github.dzhz.ui.surface.ContinuousCapsule

/**
 * 页面里的小图标按钮：行尾的删除、收藏、展开这类。平时没有底，按下时浮出一块带光的底，图标缩一下弹回。
 * 顶栏上的用 `GlassToolbarActionButton`，一排几个并在一起的用 `FloatingTools`，能开关的里面放 [FillIcon]。
 *
 * 里面图标的 `contentDescription` 除了给读屏念，鼠标停着、手指长按时也会写出来，见 [HoverTip]。
 *
 * @param danger 删除这类：平时和别的一样是灰的，按下才泛红。图标不要自己给颜色
 */
@Composable
fun AppIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val scheme = DzhzTheme.colors
    val origin = rememberTapOrigin(20.dp, enabled)
    val source = remember { MutableInteractionSource() }
    val tip = rememberIconTip()
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueSmall1, follow = false, press = false, letGoOnScroll = true)
    val ink = if (danger) lerp(scheme.muted, scheme.danger, touch.rim.lit.coerceIn(0f, 1f)) else scheme.muted
    Box(
        modifier.showsTip(tip, enabled).then(origin.modifier).touchable(touch) { alpha = if (enabled) 1f else 0.4f }.defaultMinSize(40.dp, 40.dp)
            .clickable(source, null, enabled, role = Role.Button, onClick = origin.wrap(onClick)),
        Alignment.Center,
    ) {
        PressGround(touch, ContinuousCapsule, if (danger) scheme.danger else Color.Unspecified)
        CompositionLocalProvider(LocalContentColor provides ink, LocalIconTip provides tip) { Box(Modifier.pressScale(source, 0.86f), Alignment.Center, content = content) }
        IconTipPopup(tip)
    }
}

package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.ContinuousCapsule
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.skin.LocalAppSkin
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable

/**
 * 筛选用的胶囊：选中是主色实底，没选是次要按钮的底，光和手感同 [PillButton]。点了去做一件事的用 `PillButton(small = true)`。
 *
 * @param multi 能同时选几个；只影响读屏怎么念
 */
@Composable
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    /** 尾部小图标，比如下拉胶囊的箭头。 */
    trailingIcon: @Composable (() -> Unit)? = null,
    multi: Boolean = false,
    /** 点开是一个菜单：尾部带向下的箭头。 */
    opensMenu: Boolean = false,
) {
    val cs = DzhzTheme.colors
    val tone = LocalSkinTone.current
    val shape = LocalAppSkin.current?.card?.chipRadius?.let { ContinuousRoundedShape(it) } ?: ContinuousCapsule
    val fill by animateColorAsState(if (selected) tone?.accent ?: cs.accent else tone?.card ?: LayerColors.button, tween(180))
    val ink by animateColorAsState(if (selected) tone?.onAccent ?: cs.onAccent else cs.muted, tween(180))
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall1, letGoOnScroll = true)
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.touchable(touch).solidSurface(touch, shape, fill, selected)
            .then(if (opensMenu) Modifier.clickable(source, null, role = Role.DropdownList, onClick = onClick) else if (multi) Modifier.toggleable(selected, source, null, role = Role.Checkbox) { onClick() } else Modifier.selectable(selected, source, null, onClick = onClick))
            .heightIn(min = 34.dp).padding(horizontal = 14.dp),
        Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            leadingIcon?.invoke()
            // 字重不随选中变：变粗会改宽度，一排胶囊跟着跳
            val name = @Composable { Text(label, style = DzhzTheme.type.small, fontWeight = FontWeight.Medium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            if (opensMenu) TailFirst(name) { Icon(Glyphs.ExpandDown, null, Modifier.size(16.dp)) } else if (trailingIcon != null) TailFirst(name, trailingIcon) else name()
        }
    }
}

/** 先给尾巴留够地方，剩下的给名字：名字太长时省略的是字，不是箭头。放在能横滑、不限宽的行里也一样。 */
@Composable
private fun TailFirst(name: @Composable () -> Unit, tail: @Composable () -> Unit) = Layout(listOf(name, tail)) { (names, tails), constraints ->
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val ends = tails.map { it.measure(loose) }
    val gap = if (ends.isEmpty()) 0 else 4.dp.roundToPx()
    val used = ends.sumOf { it.width } + gap
    val words = names.map { it.measure(if (constraints.hasBoundedWidth) loose.copy(maxWidth = (constraints.maxWidth - used).coerceAtLeast(0)) else loose) }
    val tall = (words + ends).maxOfOrNull { it.height } ?: 0
    layout(words.sumOf { it.width } + used, tall) {
        var x = 0
        words.forEach { it.placeRelative(x, (tall - it.height) / 2); x += it.width }
        x += gap
        ends.forEach { it.placeRelative(x, (tall - it.height) / 2); x += it.width }
    }
}

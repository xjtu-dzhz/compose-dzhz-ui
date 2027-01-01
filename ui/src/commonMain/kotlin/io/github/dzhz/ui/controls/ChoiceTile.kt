package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.ui.graphics.graphicsLayer
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.LayerColors
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.fields.TextField
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners

/**
 * 投票的选择状态。[answers] 是要提交的答案：选中的选项按原顺序，加上「其他」里自己填的。
 * 单选时选项和「其他」只留一个；自己填的「、」换成「，」——提交时用「、」连接各项，统计端按它切分。
 */
@Stable
class ChoiceState(private val options: List<String>, val multiple: Boolean, previous: List<String> = emptyList()) {
    var picked by mutableStateOf(previous.filter { it in options }.toSet()); private set
    var otherOn by mutableStateOf(previous.any { it !in options }); private set
    var otherText by mutableStateOf(previous.firstOrNull { it !in options }.orEmpty()); private set

    fun toggle(option: String) {
        val on = option in picked
        picked = when {
            multiple -> if (on) picked - option else picked + option
            on -> emptySet()
            else -> setOf(option)
        }
        if (!multiple && picked.isNotEmpty()) otherOn = false
    }

    fun toggleOther() {
        otherOn = !otherOn
        if (!multiple && otherOn) picked = emptySet()
    }

    fun editOther(text: String) {
        otherText = text.replace("、", "，")
    }

    /** 勾了「其他」却没填：不能提交。 */
    val otherMissing: Boolean get() = otherOn && otherText.isBlank()

    val answers: List<String>
        get() = picked.sortedBy { options.indexOf(it) } + listOfNotNull(otherText.trim().takeIf { otherOn && it.isNotEmpty() })
}

@Composable
fun rememberChoiceState(key: Any, options: List<String>, multiple: Boolean, previous: List<String> = emptyList()): ChoiceState =
    remember(key) { ChoiceState(options, multiple, previous) }

/**
 * 投票的选项列表：每项一张 [ChoiceTile]；[allowOther] 时最后一项是「其他」，选中后在它下面展开输入框。
 */
@Composable
fun ChoiceList(state: ChoiceState, options: List<String>, allowOther: Boolean, modifier: Modifier = Modifier) {
    // 刚点开「其他」才去要焦点；以前就填过的，打开页面时不弹键盘
    var typing by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            ChoiceTile(option, option in state.picked, state.multiple, onClick = { state.toggle(option) })
        }
        if (allowOther) {
            ChoiceTile(LocalUiWords.current.otherOption, state.otherOn, state.multiple, onClick = { state.toggleOther(); typing = state.otherOn })
            AnimatedVisibility(visible = state.otherOn, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { if (typing) runCatching { focus.requestFocus() } }
                TextField(
                    value = state.otherText,
                    onValueChange = state::editOther,
                    label = LocalUiWords.current.writeOption,
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
        }
    }
}

/**
 * 投票、问卷的一个选项：整块圆角卡片可点，文字占满左侧、长了自然折行，选中标记在右边，
 * 就是库里的单选、多选框。选中时底色和文字一起染上主色。
 * 扫一眼就能选的短选项用 [AppOptionGroup]，合成一张卡。
 *
 * @param note 选项下面一句说明
 */
@Composable
fun ChoiceTile(
    text: String,
    selected: Boolean,
    multiple: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String = "",
    enabled: Boolean = true,
) {
    val scheme = DzhzTheme.colors
    val card = LayerColors.cell
    val tint = LayerColors.tint()
    val fill by animateColorAsState(if (selected) tint else card, tween(180))
    val ink by animateColorAsState(if (selected) scheme.accent else scheme.ink, tween(180))
    val touch = rememberTouch(enabled, SpotlightPreset.OpaqueMedium1, follow = false, letGoOnScroll = true)
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else 0.42f }.touchable(touch).solidSurface(touch, ContinuousRoundedShape(Corners.Menu), fill, edge = false)
            .then(if (multiple) Modifier.toggleable(selected, source, null, enabled, role = Role.Checkbox) { onClick() } else Modifier.selectable(selected, source, null, enabled, role = Role.RadioButton, onClick = onClick))
            .heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 11.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(text, color = ink, style = DzhzTheme.type.small, fontWeight = FontWeight.Medium)
            if (note.isNotBlank()) Text(note, color = scheme.muted, style = DzhzTheme.type.note)
        }
        if (multiple) AppCheckbox(selected, null) else AppRadio(selected, null)
    }
}

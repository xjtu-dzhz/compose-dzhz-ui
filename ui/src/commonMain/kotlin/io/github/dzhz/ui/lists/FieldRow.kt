package io.github.dzhz.ui.lists

import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.effect.PrivacyVeilPrefs
import io.github.dzhz.ui.effect.PrivateContent
import io.github.dzhz.ui.fields.EyeGlyph
import io.github.dzhz.ui.input.copyOnLongPress
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.theme.TextSizes

/**
 * 一栏资料：栏目名加内容。默认左右排，几行的内容对成一列；[stacked] 是上下排，名字小、内容大，短的两个可以并排放。
 *
 * 遮着的时候原文不会被念出来，也复制不走。
 *
 * @param copy 给了就能长按复制（电脑上是右键），复制的是 [value] 原文，放进剪贴板由它做
 * @param selectable 能拖选其中几个字：邮箱、长地址。和 [copy] 都是长按，两样都给时只认 [copy]
 * @param veil 应用设置里打开这一类的隐藏后，内容用颗粒盖住，点一下揭开
 * @param masked 打过码的写法（`138****5678`）：先显示它，点一下看全，再点收起。[veil] 盖着时不用它，头尾几位也不露
 * @param labelWidth 左右排时名字占多宽，默认放得下五个汉字
 * @param leading 名字前面的小图标
 * @param valueColor 内容的颜色，次要的一项给灰
 * @param trailing 最右边放的东西：拨号、打开链接
 */
@Composable
fun FieldRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    copy: ((String) -> Unit)? = null,
    selectable: Boolean = false,
    veil: PrivacyKind? = null,
    masked: String? = null,
    labelWidth: Dp = Dp.Unspecified,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    valueColor: Color = Color.Unspecified,
) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val veiled = veil != null && PrivacyVeilPrefs.hides(veil)
    var lifted by remember(veil) { mutableStateOf(false) }
    val masks = masked != null && !veiled
    var open by remember(value) { mutableStateOf(false) }
    val readable = (!veiled || lifted) && (!masks || open)

    val style = if (stacked) DzhzTheme.type.body else DzhzTheme.type.small
    val weight = if (stacked) FontWeight.Medium else FontWeight.Normal
    val shown: @Composable () -> Unit = {
        val text: @Composable (String) -> Unit = { Text(it, color = valueColor.takeOrElse { scheme.ink }, style = style, fontWeight = weight) }
        when {
            veiled -> PrivateContent(veil, label, color = scheme.ink, onShown = { lifted = it }) { text(value) }
            masks -> SoftSwap(open, align = Alignment.CenterStart, blur = 5.dp) { text(if (it) value else masked) }
            selectable && copy == null -> SelectionContainer { text(value) }
            else -> text(value)
        }
    }
    val flip = { open = !open }
    val press = when {
        copy != null && readable -> Modifier.copyOnLongPress(value, copy, if (masks) flip else null)
        masks -> Modifier.clickable(remember { MutableInteractionSource() }, null, onClickLabel = if (open) words.cover else words.reveal, role = Role.Button, onClick = flip)
        else -> Modifier
    }
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        val name: @Composable (Modifier) -> Unit = {
            Text(label, it, color = scheme.muted, style = if (stacked) DzhzTheme.type.note else DzhzTheme.type.small)
        }
        Row(Modifier.weight(1f).then(press), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) Box(Modifier.padding(end = 8.dp)) { leading() }
            if (stacked) Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { name(Modifier); shown() }
            else Row(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) {
                name(Modifier.width(if (labelWidth.isSpecified) labelWidth else with(LocalDensity.current) { (TextSizes.Small.value * 5.2f).sp.toDp() }).alignByBaseline())
                Box(Modifier.weight(1f).alignByBaseline()) { shown() }
            }
            if (masks) EyeGlyph(open, scheme.muted, Modifier.padding(start = 10.dp))
        }
        trailing?.invoke()
    }
}

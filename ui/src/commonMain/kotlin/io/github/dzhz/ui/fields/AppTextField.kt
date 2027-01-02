package io.github.dzhz.ui.fields

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.IconTipLabel
import io.github.dzhz.ui.motion.SoftAppear
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * 输入框。标题平时在中间，点进去缩小滑到上面；外壳的行为和搜索框是同一份，见 [FieldShell]。
 * 
 *
 * @param error 非空时整块晃一下，原因写在下面；这是唯一会变红的时候
 * @param maxCount 大于 0 时最多输入这么多字，右边写字数。拼音选字以前可以超出，[onValueChange] 收到的始终不超
 * @param password 默认遮住，右边有眼睛
 */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    insideMargin: DpSize = FieldMargin,
    /** 底色；不给用主题的灰底，给透明就只剩字。 */
    fill: Color = Color.Unspecified,
    cornerRadius: Dp = FieldCorner,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = DzhzTheme.type.body,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush = SolidColor(DzhzTheme.colors.accent),
    error: String? = null,
    maxCount: Int = 0,
    password: Boolean = false,
) {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val max = if (singleLine) 1 else maxLines.coerceAtLeast(1)
    val min = if (singleLine) 1 else minLines.coerceIn(1, max)
    val focus = remember { FocusRequester() }
    val vanish = rememberVanish()
    var visible by remember { mutableStateOf(false) }
    val shake = remember { Animatable(1f) }
    LaunchedEffect(error) {
        if (error == null) return@LaunchedEffect
        shake.snapTo(0f)
        shake.animateTo(1f, tween(450, easing = LinearEasing))
    }
    val shell = Modifier.graphicsLayer {
        val t = shake.value
        if (t < 1f) translationX = 6.dp.toPx() * exp(-3.2f * t) * sin(t * 6f * PI.toFloat())
    }
    // 光标和正在组的字留在这里；外面的值还是上次报出去的，就接着显示手上这份，它可能正组着字、比上限长
    var typed by remember { mutableStateOf(TextFieldValue(value)) }
    val current = if (typed.text.capped(maxCount) == value) typed else typed.copy(text = value)
    val told = remember(value) { arrayOf(value) }
    val change: (TextFieldValue) -> Unit = { next ->
        val text = next.text.capped(maxCount)
        // 拼音还没选字时不截，截了输入法就接不上；选完字再截
        typed = if (next.composition == null) next.copy(text = text) else next
        if (text != told[0]) {
            told[0] = text
            onValueChange(text)
        }
    }
    val tail: (@Composable () -> Unit)? = trailingIcon ?: when {
        password -> ({ FieldEye(visible, enabled) { visible = !visible } })
        singleLine && enabled && !readOnly -> ({ ClearKey(focused && value.isNotEmpty(), { vanish.run { onValueChange("") }; focus.requestFocus() }) })
        else -> null
    }
    Column(modifier.semantics { if (error != null) error(error) }) {
        BasicTextField(
            value = current, onValueChange = change, modifier = shell.fillMaxWidth().focusRequester(focus),
            enabled = enabled, readOnly = readOnly, textStyle = resolveFieldTextStyle(textStyle, enabled),
            // 密码键盘不联想、不记词
            keyboardOptions = if (password && keyboardOptions.keyboardType == KeyboardType.Unspecified) keyboardOptions.copy(keyboardType = KeyboardType.Password) else keyboardOptions,
            keyboardActions = keyboardActions, singleLine = singleLine, maxLines = max, minLines = min,
            visualTransformation = if (password && !visible) PasswordVisualTransformation() else visualTransformation,
            onTextLayout = onTextLayout, interactionSource = src, cursorBrush = cursorBrush,
            decorationBox = { inner ->
                FieldChrome(
                    label, useLabelAsPlaceholder, value.isNotEmpty(), focused, error != null, enabled, fill, cornerRadius, insideMargin, leadingIcon,
                    if (maxCount > 0) ({ Row(verticalAlignment = Alignment.CenterVertically) { FieldCount(value.length, maxCount); tail?.invoke() } }) else tail,
                    singleLine || min <= 1, vanish.modifier, inner,
                )
            },
        )
        SoftAppear(error != null, blur = 4.dp) {
            // 收起时文字还在，不会先空掉
            val shown = remember { arrayOf("") }.also { if (error != null) it[0] = error }
            Text(shown[0], Modifier.padding(start = 18.dp, top = 6.dp), style = DzhzTheme.type.note, color = DzhzTheme.colors.danger)
        }
    }
}

/** 同上，自己管光标和选区时用。 */
@Composable
fun TextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    insideMargin: DpSize = FieldMargin,
    /** 底色；不给用主题的灰底，给透明就只剩字。 */
    fill: Color = Color.Unspecified,
    cornerRadius: Dp = FieldCorner,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = DzhzTheme.type.body,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush = SolidColor(DzhzTheme.colors.accent),
) {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val max = if (singleLine) 1 else maxLines.coerceAtLeast(1)
    val min = if (singleLine) 1 else minLines.coerceIn(1, max)
    val focus = remember { FocusRequester() }
    val vanish = rememberVanish()
    val tail: (@Composable () -> Unit)? = trailingIcon ?: if (singleLine && enabled && !readOnly) ({
        ClearKey(focused && value.text.isNotEmpty(), { vanish.run { onValueChange(TextFieldValue()) }; focus.requestFocus() })
    }) else null
    BasicTextField(
        value = value, onValueChange = onValueChange, modifier = modifier.focusRequester(focus),
        enabled = enabled, readOnly = readOnly, textStyle = resolveFieldTextStyle(textStyle, enabled),
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, singleLine = singleLine, maxLines = max, minLines = min,
        visualTransformation = visualTransformation, onTextLayout = onTextLayout, interactionSource = src, cursorBrush = cursorBrush,
        decorationBox = { inner ->
            FieldChrome(
                label, useLabelAsPlaceholder, value.text.isNotEmpty(), focused, false, enabled, fill, cornerRadius, insideMargin, leadingIcon, tail,
                singleLine || min <= 1, vanish.modifier, inner,
            )
        },
    )
}

/** 最多留 [max] 个字，不把一个表情截成半个；0 是不限。 */
private fun String.capped(max: Int): String = when {
    max <= 0 || length <= max -> this
    this[max - 1].isHighSurrogate() -> take(max - 1)
    else -> take(max)
}

private val FieldMargin = DpSize(18.dp, 16.dp)
private val FieldCorner = 20.dp

@Composable
private fun resolveFieldTextStyle(textStyle: TextStyle, enabled: Boolean): TextStyle =
    textStyle.copy(color = if (!enabled) DzhzTheme.colors.faint else textStyle.color.takeOrElse { DzhzTheme.colors.ink })

@Composable
private fun FieldChrome(
    label: String, labelIsHint: Boolean, hasText: Boolean, focused: Boolean, wrong: Boolean, enabled: Boolean, fill: Color, corner: Dp, margin: DpSize,
    leading: (@Composable () -> Unit)?, trailing: (@Composable () -> Unit)?, centered: Boolean, inside: Modifier, field: @Composable () -> Unit,
) {
    val scheme = DzhzTheme.colors
    val quiet = scheme.muted
    val titled = label.isNotEmpty() && !labelIsHint
    FieldShell(focused, corner, Modifier.fillMaxWidth(), enabled, fill) {
        Row(Modifier.fillMaxWidth().heightIn(min = if (titled) 60.dp else 52.dp).padding(end = if (trailing == null) margin.width else 8.dp), verticalAlignment = if (centered) Alignment.CenterVertically else Alignment.Top) {
            if (leading != null) leading() else Spacer(Modifier.width(margin.width))
            if (titled) {
                val up = animateFloatAsState(if (focused || hasText) 1f else 0f, spring(0.86f, 420f))
                val ink by animateColorAsState(if (wrong) scheme.danger else if (focused) scheme.ink else quiet, tween(220))
                TitledField(up, centered, margin.height, Modifier.weight(1f), {
                    Text(label, Modifier.testTag("app_textfield_label"), color = ink, fontSize = TextSizes.Note, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
                }) { Box(inside.testTag("app_textfield_input")) { field() } }
            } else Box(Modifier.weight(1f).padding(vertical = margin.height), if (centered) Alignment.CenterStart else Alignment.TopStart) {
                if (label.isNotEmpty() && !hasText) Text(label, Modifier.testTag("app_textfield_label"), color = quiet, fontSize = TextSizes.Body)
                Box(inside.fillMaxWidth().testTag("app_textfield_input")) { field() }
            }
            if (trailing != null) trailing()
        }
    }
}

/** 标题和字。标题按缩小后的字号排版，平时放大了摆在中间，[up] 到 1 时在字的上面；两个位置都按真实大小算，长标题折行也压不到字。 */
@Composable
private fun TitledField(up: State<Float>, centered: Boolean, margin: Dp, modifier: Modifier, title: @Composable () -> Unit, field: @Composable () -> Unit) = Layout(
    { title(); field() }, modifier,
) { (title, field), constraints ->
    val big = TextSizes.Body.value / TextSizes.Note.value
    val width = constraints.maxWidth
    val head = title.measure(Constraints(maxWidth = (width / big).toInt().coerceAtLeast(1)))
    val body = field.measure(Constraints(minWidth = width, maxWidth = width))
    val edge = 10.dp.roundToPx()
    val gap = 2.dp.roundToPx()
    val stack = head.height + gap + body.height
    val height = maxOf(constraints.minHeight, stack + edge * 2, 60.dp.roundToPx())
    val top = if (centered) (height - stack) / 2 else edge
    layout(width, height) {
        body.placeRelative(0, top + head.height + gap)
        head.placeRelativeWithLayer(0, 0) {
            val t = up.value
            val scale = big + (1f - big) * t
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = scale
            scaleY = scale
            val rest = if (centered) (height - head.height * big) / 2f else margin.toPx()
            translationY = rest + (top - rest) * t
        }
    }
}

@Composable
private fun FieldCount(count: Int, max: Int) = Text(
    "$count/$max", Modifier.padding(horizontal = 6.dp), style = DzhzTheme.type.note,
    color = if (count >= max) DzhzTheme.colors.danger else DzhzTheme.colors.muted,
)

@Composable
private fun FieldEye(open: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val words = LocalUiWords.current
    val label = if (open) words.hidePassword else words.showPassword
    AppIconButton(onClick, Modifier.semantics { contentDescription = label }, enabled) {
        IconTipLabel(label)
        EyeGlyph(open, DzhzTheme.colors.muted)
    }
}

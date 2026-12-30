package io.github.dzhz.ui.fields

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.feedback.LoadingArc
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.launch

/**
 * 浮在页面底下的输入条，字多了往上长到 [maxLines] 行，再多就在里面滚。外壳的行为和搜索框是同一份。
 *
 * @param above 输入框上面的一条：附件、引用的那句。没有时给 null，进出时整条跟着长高变矮
 * @param leading 左下角的按钮，例如加号
 * @param trailing 右下角的按钮，通常是一颗 [SendKey]
 * @param focusRequester 要从外面弹出键盘时给，焦点一定落在打字的地方
 * @param fill 外面已经有玻璃底时给 `Color.Transparent`
 */
@Composable
fun MessageField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 6,
    enabled: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
    fill: Color = Color.Unspecified,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    above: (@Composable ColumnScope.() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val scheme = DzhzTheme.colors
    var focused by remember { mutableStateOf(false) }
    FieldShell(focused, 27.dp, modifier.fillMaxWidth(), enabled, fill) {
        // 从底边往上长，换行的第一帧就能看到末行光标，发送键也不会先被裁掉再弹回来。
        Column(Modifier.animateContentSize(spring(1f, 520f), alignment = Alignment.BottomStart).padding(6.dp)) {
            above?.invoke(this)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                leading?.invoke(this)
                BasicTextField(
                    value, onValueChange,
                    Modifier.weight(1f).heightIn(min = 42.dp).padding(start = if (leading == null) 14.dp else 4.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                        .focusRequester(focusRequester).onFocusChanged { focused = it.isFocused },
                    enabled = enabled, singleLine = maxLines == 1, maxLines = maxLines, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
                    textStyle = DzhzTheme.type.body.copy(color = scheme.ink, fontSize = TextSizes.Body), cursorBrush = SolidColor(scheme.accent),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.text.isEmpty()) SoftSwap(placeholder, align = Alignment.CenterStart, blur = 5.dp) { Text(it, color = scheme.muted, fontSize = TextSizes.Body, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            field()
                        }
                    },
                )
                trailing?.invoke(this)
            }
        }
    }
}

/** 同上，只管字、不管光标时用。 */
@Composable
fun MessageField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 6,
    enabled: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
    fill: Color = Color.Unspecified,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    above: (@Composable ColumnScope.() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    var held by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // 外面把字改了（发完清空、点了推荐）：光标放到末尾
    val shown = if (held.text == value) held else TextFieldValue(value, TextRange(value.length))
    // 外部清空后再填回相同文字，也不能找回上次输入法的组词和选区。
    if (held.text != value) SideEffect { held = shown }
    MessageField(
        shown, { held = it; if (it.text != value) onValueChange(it.text) }, placeholder, modifier, maxLines, enabled, focusRequester, fill, keyboardOptions, keyboardActions, above, leading, trailing,
    )
}

/**
 * 发送键。没字时是一颗浅灰的圆，一打字颜色从底下涌上来灌满；点下去箭头飞出去，新的一支从底下补上来。
 * [busy] 时转圈，中间是停止，仍能点。
 */
@Composable
fun SendKey(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false,
    icon: ImageVector = Glyphs.ArrowUp, label: String = LocalUiWords.current.send, stopLabel: String = LocalUiWords.current.stop,
) {
    val scheme = DzhzTheme.colors
    val live = enabled || busy
    val touch = rememberTouch(live, SpotlightPreset.OpaqueSmall1, follow = false)
    val full = animateFloatAsState(if (live) 1f else 0f, if (live) tween(420) else tween(260))
    val fly = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val calm = LocalReducedEffects.current
    val ink = lerp(scheme.muted, scheme.onAccent, full.value)
    Box(
        modifier.touchable(touch).size(42.dp).solidSurface(touch, ContinuousCapsule, LayerColors.button, live)
            .drawBehind {
                if (full.value <= 0f) return@drawBehind
                val from = Offset(center.x, size.height)
                clipCircle(size.height * 1.12f * full.value, from) {
                    drawRect(Brush.verticalGradient(listOf(lerp(scheme.accent, Color.White, 0.16f), scheme.accent), endY = size.height * 0.75f))
                    drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0f)), Offset(center.x, 0f), size.width * 0.62f))
                }
            }
            .clickable(remember { MutableInteractionSource() }, null, enabled = live, onClickLabel = if (busy) stopLabel else label, role = Role.Button) {
                onClick()
                if (!busy && !calm) scope.launch { fly.snapTo(0f); fly.animateTo(1f, tween(460)); fly.snapTo(0f) }
            }.semantics { contentDescription = if (busy) stopLabel else label },
        Alignment.Center,
    ) {
        SoftSwap(busy, blur = 4.dp) { working ->
            if (working) Box(contentAlignment = Alignment.Center) {
                LoadingArc(size = 28.dp, strokeWidth = 2.dp, color = ink)
                Icon(Glyphs.Stop, null, Modifier.size(18.dp), tint = ink)
            } else Icon(
                icon, null, Modifier.size(22.dp).graphicsLayer {
                    // 前半程飞出上沿，后半程从底下补上来
                    val t = fly.value
                    translationY = 42.dp.toPx() * if (t < 0.45f) -(t / 0.45f) * (t / 0.45f) else (1f - (t - 0.45f) / 0.55f).let { it * it }
                }, tint = ink,
            )
        }
    }
}

private fun DrawScope.clipCircle(radius: Float, at: Offset, draw: DrawScope.() -> Unit) =
    clipPath(Path().apply { addOval(Rect(at, radius)) }, block = draw)

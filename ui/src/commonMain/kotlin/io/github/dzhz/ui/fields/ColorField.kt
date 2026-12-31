package io.github.dzhz.ui.fields

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.hsvComponents
import io.github.dzhz.ui.controls.opaqueHsv
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners

/**
 * 取色：最上面是色值，可以直接改；方块里横着调鲜艳、竖着调明暗，下面一条选色相，再下面是常用色。
 * 没有透明度：颜色只用来画色块、图标和主题色，存的时候不带透明度，给了反而对不上。
 *
 * 色值认 `#RRGGBB`、`RRGGBB`、`#RGB`。填满六位当场换；三位的要等按完成或离开输入框才换，
 * 因为六位打到一半也正好是三位。认不出时颜色不变，离开输入框就写回现在的色值。
 *
 * @param swatches 常用色，给空的就不显示
 * @param hex 要不要色值那一格；页面上已经显示着这个颜色时可以不要
 * @param label 色值那一格的标题
 */
@Composable
fun ColorField(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
    swatches: List<Color> = CommonColors,
    hex: Boolean = true,
    label: String = "",
) {
    val emit by rememberUpdatedState(onColorChanged)
    val state = remember { HsvState(color) }
    SideEffect { state.follow(color) }
    val now = state.color
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (hex) HexField(state, label) { emit(state.color) }
        Shades(state) { emit(state.color) }
        Hues(state) { emit(state.color) }
        val words = LocalUiWords.current
        if (swatches.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (each in swatches) {
                val on = each.toArgb() == now.toArgb()
                val ring = animateFloatAsState(if (on) 1f else 0f, spring(0.7f, 480f))
                Canvas(
                    Modifier.size(32.dp).clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { state.set(each); emit(each) }
                        .semantics { contentDescription = words.swatch(hexOf(each)); selected = on },
                ) {
                    // 选中时圆缩一点，外面让出一圈同色的环
                    val r = size.minDimension / 2f
                    drawCircle(each, r * (0.88f - 0.2f * ring.value))
                    if (ring.value > 0.01f) drawCircle(each, r * 0.94f, alpha = ring.value.coerceIn(0f, 1f), style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun HexField(state: HsvState, label: String, changed: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val focus = LocalFocusManager.current
    fun take(text: String) {
        val to = colorOf(text) ?: return
        if (to == state.color) return
        state.set(to)
        changed()
    }
    LaunchedEffect(focused) {
        if (focused) return@LaunchedEffect
        state.typed?.let(::take)
        state.typed = null
    }
    TextField(
        state.typed ?: hexOf(state.color),
        { text ->
            // 三位的先不认：可能是六位还没打完
            if (text.trim().removePrefix("#").length > SHORT_HEX) take(text)
            state.typed = text
        },
        Modifier.fillMaxWidth(), label = label, singleLine = true, interactionSource = source,
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        leadingIcon = { Box(Modifier.padding(start = 16.dp, end = 12.dp).size(26.dp).clip(CircleShape).background(state.color)) },
    )
}

/** `#RGB` 的位数。 */
private const val SHORT_HEX = 3

/** 取色用的色相、鲜艳、明暗。拖的时候以它为准；外面塞进来新颜色才跟过去——灰阶没有色相，跟着回声走会把色相拍成 0。 */
@Stable
private class HsvState(color: Color) {
    var hue by mutableFloatStateOf(0f)
        private set
    var saturation by mutableFloatStateOf(0f)
        private set
    var value by mutableFloatStateOf(0f)
        private set

    /** 现在的颜色。选的、填的原样留着，不从三个分量折回来，免得差一点点。 */
    var color by mutableStateOf(color)
        private set

    /** 色值框里正在打的字；没在打就是 null，框里写现在的颜色。 */
    var typed by mutableStateOf<String?>(null)
    private var synced = color.toArgb()

    init { set(color) }

    fun set(to: Color) {
        val (h, s, v) = to.hsvComponents()
        if (s > 0f && v > 0f) hue = h
        saturation = s
        value = v
        color = to.copy(alpha = 1f)
        typed = null
    }

    fun move(hue: Float = this.hue, saturation: Float = this.saturation, value: Float = this.value) {
        this.hue = hue
        this.saturation = saturation
        this.value = value
        color = opaqueHsv(hue, saturation, value)
        typed = null
    }

    fun follow(outside: Color) {
        val argb = outside.toArgb()
        if (argb == synced) return
        synced = argb
        if (argb != color.toArgb()) set(outside)
    }
}

@Composable
private fun Shades(state: HsvState, changed: () -> Unit) {
    var held by remember { mutableStateOf(false) }
    val grow = animateFloatAsState(if (held) 1.25f else 1f, spring(0.7f, 420f))
    Box(
        Modifier.fillMaxWidth().height(176.dp).drag({ held = it }) { at, area ->
            state.move(saturation = (at.x / area.width).coerceIn(0f, 1f), value = 1f - (at.y / area.height).coerceIn(0f, 1f))
            changed()
        },
    ) {
        Canvas(Modifier.fillMaxSize().clip(ContinuousRoundedShape(Corners.Menu))) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, opaqueHsv(state.hue, 1f, 1f))))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        }
        // 单独一层、不裁剪：拖到边上圆点也是整的
        Canvas(Modifier.fillMaxSize()) {
            val r = 12.dp.toPx()
            val at = Offset(
                (state.saturation * size.width).coerceIn(r, maxOf(r, size.width - r)),
                ((1f - state.value) * size.height).coerceIn(r, maxOf(r, size.height - r)),
            )
            drawKnob(at, r * grow.value, state.color)
        }
    }
}

@Composable
private fun Hues(state: HsvState, changed: () -> Unit) {
    var held by remember { mutableStateOf(false) }
    val grow = animateFloatAsState(if (held) 1.2f else 1f, spring(0.7f, 420f))
    val name = LocalUiWords.current.hue
    val change by rememberUpdatedState(changed)
    val rainbow = remember { List(13) { opaqueHsv(if (it == 12) 359.9f else it * 30f, 1f, 1f) } }
    Canvas(
        Modifier.ownsHorizontalDrag().fillMaxWidth().height(30.dp).drag({ held = it }) { at, area ->
            val pad = area.height / 2f
            state.move(hue = ((at.x - pad) / (area.width - pad * 2f)).coerceIn(0f, 1f) * 359.9f)
            changed()
        }.semantics {
            contentDescription = name
            progressBarRangeInfo = ProgressBarRangeInfo(state.hue, 0f..359.9f)
            setProgress { to ->
                state.move(hue = to.coerceIn(0f, 359.9f))
                change()
                true
            }
        },
    ) {
        val pad = size.height / 2f
        val h = 18.dp.toPx()
        drawRoundRect(Brush.horizontalGradient(rainbow, pad, size.width - pad), Offset(pad - h / 2f, (size.height - h) / 2f), Size(size.width - pad * 2f + h, h), CornerRadius(h / 2f))
        drawKnob(Offset(pad + (size.width - pad * 2f) * state.hue / 359.9f, center.y), 12.dp.toPx() * grow.value, opaqueHsv(state.hue, 1f, 1f))
    }
}

/** 白边的圆点，里面是选中的颜色，底下一点投影：放在哪种颜色上都看得清。 */
private fun DrawScope.drawKnob(at: Offset, r: Float, color: Color) {
    val soft = 4.dp.toPx()
    drawCircle(Brush.radialGradient(0f to Color.Black.copy(alpha = 0.3f), r / (r + soft) to Color.Black.copy(alpha = 0.22f), 1f to Color.Transparent, center = at + Offset(0f, 1.dp.toPx()), radius = r + soft), r + soft, at + Offset(0f, 1.dp.toPx()))
    drawCircle(Color.White, r, at)
    drawCircle(color, r - 3.dp.toPx(), at)
}

/** 按下就算，拖到外面也照样跟；多指只认第一根。 */
@Composable
private fun Modifier.drag(held: (Boolean) -> Unit, moved: (Offset, Size) -> Unit): Modifier {
    val hold by rememberUpdatedState(held)
    val move by rememberUpdatedState(moved)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val area = Size(size.width.toFloat(), size.height.toFloat())
            hold(true)
            try {
                move(down.position, area)
                down.consume()
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    move(change.position, area)
                    change.consume()
                }
            } finally {
                hold(false)
            }
        }
    }
}

internal fun hexOf(color: Color): String = "#" + (color.toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** 认 `#RRGGBB`、`RRGGBB`、`#RGB`，前后的空白不算；其余是 null。 */
internal fun colorOf(hex: String): Color? {
    val digits = hex.trim().removePrefix("#")
    // toLong(16) 认得 "+abcde"，先看清楚全是十六进制的字
    if (!digits.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    val full = when (digits.length) {
        3 -> digits.map { "$it$it" }.joinToString("")
        6 -> digits
        else -> return null
    }
    return Color(0xFF000000 or full.toLong(16))
}

/** 一圈色相里挑的八个，深浅底上都看得清。 */
val CommonColors: List<Color> = listOf(0xFF3482FF, 0xFF00B2A9, 0xFF34B862, 0xFFF5B400, 0xFFFF8A1F, 0xFFF0484B, 0xFFE85D9E, 0xFF8B63E8).map { Color(it) }

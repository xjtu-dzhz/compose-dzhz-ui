package io.github.dzhz.ui.controls

import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners

/**
 * 通用的不透明取色器：一块「饱和度 × 明度」二维方块，下面一条色相滑条。
 * 二维方块先横铺「白 → 该色相的纯色」，再压一层「透明 → 黑」。产出的颜色恒不透明：存成 Hex 时不丢东西，看到的和存下的对得上。
 */
@Composable
fun AppColorPicker(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
    showPreview: Boolean = true,
) {
    val currentOnColorChanged by rememberUpdatedState(onColorChanged)

    // 三通道各自一个状态；起步值取外部传进来的色。之后由手势驱动，只有「外面塞进一个它没
    // 同步过的色」才回头覆盖：纯黑/纯白在 HSV 里色相无定义，跟着回声重置会让色相条乱跳。
    val initial = remember { color.hsvComponents() }
    var hue by remember { mutableFloatStateOf(initial.first) }
    var saturation by remember { mutableFloatStateOf(initial.second) }
    var value by remember { mutableFloatStateOf(initial.third) }

    // 外面上一次给的颜色。拖动只改自己的三个通道，外面给的没变就不回头覆盖：
    // 应用可以晚一帧才传回来，也可以只做预览、根本不传回来
    var given by remember { mutableIntStateOf(color.toArgb()) }

    val current = opaqueHsv(hue, saturation, value)

    SideEffect {
        val external = color.toArgb()
        val changed = external != given
        given = external
        // 和现在一样就是刚发出去那一下的回声：不用同步，灰阶同步回去还会把色相拍成 0
        if (changed && external != current.toArgb()) {
            val c = color.hsvComponents()
            hue = c.first
            saturation = c.second
            value = c.third
        }
    }

    /** 落状态并通知外面；alpha 由 [opaqueHsv] 保证是 1。 */
    fun emit(h: Float, s: Float, v: Float) {
        currentOnColorChanged(opaqueHsv(h, s, v))
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showPreview) {
            Box(Modifier.fillMaxWidth().height(26.dp).clip(CircleShape).background(current))
        }

        val squareShape = ContinuousRoundedShape(Corners.Block)
        // 方块实测尺寸：命中换算与选中圈都用它。不在 pointerInput 里读 PointerInputScope.size，
        // 而是像上游 ColorPalette 那样由 onGloballyPositioned 记下来——尺寸在手势期间才稳定。
        var square by remember { mutableStateOf(IntSize.Zero) }
        Box(
            Modifier
                .fillMaxWidth()
                // 固定高度 + 满宽：标准取色器的二维图本就是略扁的矩形（饱和度走横轴、明度走纵轴各占一边），
                // 宽高都交给布局给，不在窄屏变扁条、也不至于把弹窗顶出去。
                .height(180.dp)
                .onGloballyPositioned { square = it.size }
                .pointerInput(Unit) {
                    // 手指位置先夹进方块边界，再换算成 (饱和度, 明度)：拖到外面也照样跟随
                    fun pick(pos: Offset) {
                        val w = square.width
                        val h = square.height
                        if (w <= 0 || h <= 0) return
                        val s = (pos.x / w.toFloat()).coerceIn(0f, 1f)
                        val v = 1f - (pos.y / h.toFloat()).coerceIn(0f, 1f)
                        if (s != saturation || v != value) {
                            saturation = s
                            value = v
                            emit(hue, s, v)
                        }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pick(down.position)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            // 多指时只认发起这次手势的那一根，别让第二根手指把颜色拽走
                            val change = event.changes.find { it.id == down.id } ?: break
                            if (!change.pressed) break
                            pick(change.position)
                            change.consume()
                        }
                    }
                },
        ) {
            // 底色层：圆角裁在这里，渐变只需要画满这一块
            Canvas(Modifier.fillMaxSize().clip(squareShape)) {
                // 横铺「白 → 该色相的纯色」，再竖压一层「透明 → 黑」：明度与饱和度就都在里面了
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.White, opaqueHsv(hue, 1f, 1f))),
                    size = size,
                )
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)), size = size)
            }
            // 选中点单独一层、不裁剪：拖到最边上时整圈仍看得见（画进上面那层会被圆角切掉半个）
            Canvas(Modifier.fillMaxSize()) {
                val r = 9.dp.toPx()
                // 圈心跟着手指，但不许探出方块：探出去的那半边会被父布局切掉，反而看着没对齐
                val inner = Offset(
                    (saturation * size.width).coerceIn(r, (size.width - r).coerceAtLeast(r)),
                    ((1f - value) * size.height).coerceIn(r, (size.height - r).coerceAtLeast(r)),
                )
                // 深色底上纯白圈够醒目，浅色底上靠外面那圈淡阴影兜住轮廓
                drawCircle(Color.Black.copy(alpha = 0.28f), radius = r + 1.5.dp.toPx(), center = inner)
                drawCircle(Color.White, radius = r, center = inner, style = Stroke(width = 2.5.dp.toPx()))
            }
        }

        // 滑动条同一套手感，底换成一整条色相
        Box(contentAlignment = Alignment.Center) {
            Spacer(
                Modifier.matchParentSize().drawBehind {
                    val h = 24.dp.toPx()
                    val pad = AppSliderHeight.toPx() / 2f
                    val rainbow = Brush.horizontalGradient(List(7) { Color.hsv(it * 60f % 360f, 1f, 1f) }, pad, size.width - pad)
                    drawRoundRect(rainbow, Offset(pad - h / 2f, (size.height - h) / 2f), Size(size.width - pad * 2f + h, h), CornerRadius(h / 2f))
                },
            )
            // 到 359 为止：360 就是 0，滑块会从最右跳回最左
            AppSlider(hue, { hue = it; emit(hue, saturation, value) }, valueRange = 0f..359f, colors = AppSliderColors(Color.Transparent, Color.Transparent, Color.White))
        }
    }
}

/**
 * 该色相下 (饱和度, 明度) 对应的纯色，alpha 恒为 1，取出来的颜色不带透明度。
 */
internal fun opaqueHsv(hue: Float, saturation: Float, value: Float): Color =
    Color.hsv(
        hue = ((hue % 360f) + 360f) % 360f,
        saturation = saturation.coerceIn(0f, 1f),
        value = value.coerceIn(0f, 1f),
    )

/**
 * Compose 的 `Color` 只能拿回 RGB，这里自己折回 (色相 0..360, 饱和度 0..1, 明度 0..1)。
 *
 * 灰阶（max == min）色相无定义，一律按 0 处理。
 */
fun Color.hsvComponents(): Triple<Float, Float, Float> {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val d = max - min
    val h = if (d <= 0f) {
        0f
    } else {
        val raw = when (max) {
            red -> ((green - blue) / d) % 6f
            green -> (blue - red) / d + 2f
            else -> (red - green) / d + 4f
        }
        ((raw * 60f) % 360f + 360f) % 360f
    }
    val s = if (max <= 0f) 0f else d / max
    return Triple(h, s, max)
}

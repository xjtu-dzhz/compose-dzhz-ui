package io.github.dzhz.ui.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.glass.live.rememberGlassSpotlight
import io.github.dzhz.ui.motion.focusing
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

/** 滑杆三处的颜色；浮在视频画面这类主题色看不清的地方才需要自己给。 */
@Immutable
data class AppSliderColors(val fill: Color, val track: Color, val knob: Color)

/**
 * 滑杆。按住时底下的轨道向四周撑开、露出一圈浅边，光跟着手指走，
 * 整条被手指带着轻轻偏过去（和顶栏圆钮同一种阻尼），松手平缓归位。
 *
 * 给了 [steps] 就有档位：靠近一档会吸过去，要离开得多拉一点；滑块的头跟得紧、尾巴慢半拍，两档之间会拉长；过一档轻震一下。
 * 每一档有名字的，用给出名字的那个 [AppSlider]。
 * 键盘选中后，左右键每次移动一档，没有档位的移动二十分之一，松开按键时调用 [onValueChangeFinished]。
 *
 * @param precise 播放进度、翻页这类要精确定位的长条：撑开得更少，整条不跟着偏、没有光，滑块始终贴着手指。
 * @param buffered 视频缓冲到哪，和 [value] 同一个刻度；填色条前面那段轨道亮一点
 */
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    precise: Boolean = false,
    colors: AppSliderColors? = null,
    buffered: Float? = null,
) = SliderCore(
    listOf(value), { onValueChange(it[0]) }, modifier, enabled, valueRange, steps, onValueChangeFinished, precise, colors, buffered,
)

/** 视频进度的预览在手势结束时一律清掉，只有确认才跳转。 */
@Composable
internal fun PlaybackSlider(
    value: Float,
    onPreview: (Float?) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    colors: AppSliderColors,
    buffered: Float?,
    onCommit: () -> Unit,
) = SliderCore(
    listOf(value), { onPreview(it[0]) }, modifier, enabled, 0f..1f, 0, onCommit,
    precise = true, custom = colors, buffered = buffered, onLetGo = { onPreview(null) },
)

/** 两头都能拖的滑杆，手感同 [AppSlider]。两头不会互相越过。 */
@Composable
fun AppRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) = SliderCore(
    listOf(value.start, value.endInclusive), { onValueChange(it[0]..it[1]) },
    modifier, enabled, valueRange, steps, onValueChangeFinished, precise = false, custom = null,
)

/**
 * 只有几档、每一档都有名字的滑杆（思考强度、字号）。比只给数值的多了上面的标题和下面的档位名，拖起来一样。
 * 右上角写着此刻是哪一档，手指过了一半就换，不等松手；后面的 [suffix] 不动。松手才算选中（[onSelect]）。
 *
 * 只要给出有哪几档，会变的是哪几个字它自己知道，页面不用管动画。
 *
 * @param options 从低到高，两档以上
 * @param suffix 每一档后面都一样的字：「高」「思考」写成「高思考」
 * @param filled 有高低之分时从左边填到滑块；只是并列的几种就不填
 */
@Composable
fun AppSlider(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "",
    suffix: String = "",
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    require(options.size >= 2) { "至少两档" }
    val last = options.lastIndex
    val now = selected.coerceIn(0, last)
    // 拖着时到了哪一档；没拖就是 null
    var held by remember { mutableStateOf<Int?>(null) }
    val near = (held ?: now).coerceIn(0, last)
    val colors = DzhzTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Row(Modifier.clearAndSetSemantics { }) {
                AnimatedContent(
                    near, contentAlignment = Alignment.CenterEnd, label = "step",
                    transitionSpec = {
                        val way = if (targetState > initialState) 1 else -1
                        (slideInVertically(spring(0.8f, 480f)) { it / 2 * way } + fadeIn(tween(180, 30))) togetherWith
                            (slideOutVertically(spring(1f, 600f)) { -it / 2 * way } + fadeOut(tween(110))) using SizeTransform(clip = false) { _, _ -> spring(1f, 600f) }
                    },
                ) { Box(Modifier.focusing(transition, 5.dp)) { Text(options[it], color = if (enabled) colors.accent else colors.muted, fontWeight = FontWeight.SemiBold, maxLines = 1) } }
                if (suffix.isNotEmpty()) Text(suffix, color = if (enabled) colors.accent else colors.muted, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        SliderCore(
            listOf(near.toFloat()), { held = it[0].roundToInt() },
            Modifier.semantics(mergeDescendants = true) {
                if (title.isNotEmpty()) contentDescription = title
                stateDescription = options[near] + suffix
            },
            enabled, 0f..last.toFloat(), last - 1,
            onFinished = { held?.let { if (it != now) onSelect(it) }; held = null }, precise = false, custom = null, plain = !filled, onLetGo = { held = null },
        )
        Layout(
            { options.forEachIndexed { i, name -> Text(name, color = if (i == near) colors.ink else colors.muted, fontSize = TextSizes.Note, maxLines = 1) } },
            Modifier.fillMaxWidth().padding(top = 6.dp).clearAndSetSemantics { },
        ) { measurables, constraints ->
            val children = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            layout(constraints.maxWidth, children.maxOf { it.height }) {
                // 每个字对着自己那一档，两头的贴着边
                val pad = AppSliderHeight.toPx() / 2f
                val step = (constraints.maxWidth - pad * 2f) / last
                children.forEachIndexed { i, child ->
                    child.place((pad + step * i - child.width / 2f).roundToInt().coerceIn(0, (constraints.maxWidth - child.width).coerceAtLeast(0)), 0)
                }
            }
        }
    }
}

/** @param plain 几种并列、没有高低：不从左边填色 */
@Composable
private fun SliderCore(
    values: List<Float>,
    onValues: (List<Float>) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onFinished: (() -> Unit)?,
    precise: Boolean,
    custom: AppSliderColors?,
    buffered: Float? = null,
    plain: Boolean = false,
    onLetGo: () -> Unit = {},
) {
    val letGo by rememberUpdatedState(onLetGo)
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val current by rememberUpdatedState(values.map { ((it - range.start) / span).coerceIn(0f, 1f) })
    val emit by rememberUpdatedState(onValues)
    val finished by rememberUpdatedState(onFinished)
    val haptics = LocalHapticFeedback.current
    var held by remember { mutableIntStateOf(NONE) }
    var touched by remember { mutableStateOf(false) }
    // 有档位的滑杆，手指在两档之间时滑块先跟着手，松手才落到那一档
    var finger by remember { mutableStateOf<Float?>(null) }
    var pull by remember { mutableStateOf(Offset.Zero) }
    val press by animateFloatAsState(
        if (touched) 1f else 0f,
        // 松手比按下慢，都不过头：变化要让人觉得顺，不能抢眼
        spring(dampingRatio = 1f, stiffness = if (touched) 500f else 180f, visibilityThreshold = 0.001f),
    )
    val loaded = animateFloatAsState(if (buffered == null) 0f else ((buffered - range.start) / span).coerceIn(0f, 1f), spring(1f, 120f, 0.0005f))
    // 滑块一直用弹簧追目标：拖着时紧跟手指，点一下、换档、松手都是滑过去，不会跳
    // 有档位的才吸、才拉长；要精确定位的始终贴着手指
    val sticky = steps > 0 && !precise
    val goals = values.indices.map { i ->
        val low = if (i > 0) current[i - 1] else 0f
        val high = if (i < current.lastIndex) current[i + 1] else 1f
        finger?.takeIf { i == held }?.coerceIn(low, high) ?: current[i]
    }
    val shown = goals.mapIndexed { i, goal ->
        animateFloatAsState(
            goal,
            when {
                sticky -> spring(0.86f, 1100f, 0.0001f)
                i == held && finger != null -> spring(0.9f, 1755f, 0.0001f)
                else -> spring(0.96f, 322f, 0.0001f)
            },
        )
    }
    // 有档位时滑块的尾巴：慢半拍，换档途中头尾拉开
    val tails = if (!sticky) shown else goals.map { animateFloatAsState(it, spring(1f, 260f, 0.0005f)) }
    // 键盘选中了哪一头：整条外面画一圈，那一头的圆也大一点
    val sources = values.map { remember { MutableInteractionSource() } }
    val focused = sources.map { it.collectIsFocusedAsState().value }
    val ring = animateFloatAsState(if (focused.any { it }) 1f else 0f, tween(120))
    // 每个滑块各管各的大小：共用一个的话，松手换了抓着的那头，圆会一下子变回去
    val knobs = values.indices.map { i ->
        animateFloatAsState(if (i == held || focused[i]) KNOB_HELD else 1f, spring(0.8f, 380f, 0.001f))
    }
    // 整条被手指牵着走：走得越远越沉，最多 [DRAG_LIMIT]。慢半拍跟上、松手缓缓回来，都不过头
    val drag by animateOffsetAsState(
        pull,
        spring(1f, if (pull != Offset.Zero) 180f else 140f, Offset(0.1f, 0.1f)),
    )
    val (lightInput, light) = rememberGlassSpotlight(
        interactive = enabled && !precise, preset = SpotlightPreset.OpaqueMedium1, dark = LocalIsDarkTheme.current,
    )
    val colors = DzhzTheme.colors
    val fill = custom?.fill ?: if (enabled) colors.accent else colors.accentOff
    val track = custom?.track ?: if (plain) LayerColors.tint(fill) else colors.groove
    val knobColor = custom?.knob ?: if (plain) fill else colors.onAccent
    val rest = if (precise) 22.dp else 24.dp
    // 只有轨道撑到这么高，填色那条一直是 [rest]；左右也留出撑开的地方
    val grown = if (precise) 27.dp else AppSliderHeight

    val bounds by rememberUpdatedState(range)
    fun snap(f: Float) = if (steps <= 0) f else (f * (steps + 1)).roundToInt() / (steps + 1f)

    // 这次手势里上回报出去的值。一帧里来好几下时外面还没换上新值，拿旧值比会漏报
    val told = remember { floatArrayOf(Float.NaN) }
    fun move(index: Int, to: Float) {
        val now = current
        val low = if (index > 0) now[index - 1] else 0f
        val high = if (index < now.lastIndex) now[index + 1] else 1f
        val next = snap(to.coerceIn(0f, 1f)).coerceIn(low, high)
        if (abs(next - (told[0].takeUnless { it.isNaN() } ?: now[index])) < 1e-5f) return
        if (touched) told[0] = next
        if (steps > 0 || next == 0f || next == 1f) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        emit(now.mapIndexed { i, v -> bounds.start + (bounds.endInclusive - bounds.start) * if (i == index) next else v })
    }

    Box(modifier.ownsHorizontalDrag().fillMaxWidth().height(grown)) {
        Spacer(
            Modifier
                .fillMaxSize()
                .then(lightInput)
                .pointerInput(enabled, precise, steps) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val pad = grown.toPx() / 2f
                        val room = (size.width - pad * 2f).coerceAtLeast(1f)
                        fun at(x: Float) = (x - pad) / room
                        val down = awaitFirstDown()
                        val start = at(down.position.x)
                        // 还在滑向目标时，抓住的是眼前的滑块。点在轨道上仍按目标值选最近的一头。
                        val visible = shown.map { it.value.coerceIn(0f, 1f) }
                        val closest = visible.indices.minBy { abs(visible[it] - start) }
                        val onKnob = abs(visible[closest] - start) * room < rest.toPx() * 0.6f
                        val near = if (onKnob) closest else current.indices.minBy { abs(current[it] - start) }
                        if (onKnob) {
                            held = near
                            finger = visible[near]
                        }
                        touched = true
                        try {
                            var over = 0f
                            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, slop ->
                                change.consume()
                                over = slop
                            }
                            if (drag == null) {
                                // 没拖就抬手：点哪去哪。被外面的滚动接走的不算
                                val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                if (up != null && !up.pressed && !up.isConsumed) {
                                    up.consume()
                                    move(near, start)
                                    finished?.invoke()
                                }
                                return@awaitEachGesture
                            }
                            // 两头叠在一起时才按方向区分，尚在靠拢的滑块仍可单独抓住。
                            val together = current.size == 2 && current[0] == current[1] && (!onKnob || visible[0] == visible[1])
                            val index = if (!together) near else if (over > 0f) 1 else 0
                            held = index
                            // 按在滑块上就保持手指和滑块的相对位置，不跳一下
                            val grab = if (onKnob) visible[index] - start else 0f
                            fun follow(position: Offset) {
                                val to = at(position.x) + grab
                                finger = to.coerceIn(0f, 1f).let { if (sticky) magnet(it * (steps + 1)) / (steps + 1) else it }
                                if (!precise) {
                                    val limit = DRAG_LIMIT.toPx()
                                    pull = Offset(tug(position.x - down.position.x, limit), tug(position.y - down.position.y, limit))
                                }
                                move(index, to)
                            }
                            follow(drag.position)
                            // 拖起来以后这根手指就归滑杆，往哪边移都占住：手指常往下挪开好看清数值，
                            // 只占横向的话，竖着移的那几下会让外面的页面滚起来，把手势抢走
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == drag.id } ?: break
                                if (change.isConsumed) break
                                if (change.positionChanged()) follow(change.position)
                                change.consume()
                                if (!change.pressed) {
                                    finished?.invoke()
                                    break
                                }
                            }
                        } finally {
                            held = NONE
                            touched = false
                            finger = null
                            pull = Offset.Zero
                            told[0] = Float.NaN
                            letGo()
                        }
                    }
                }
                .graphicsLayer {
                    translationX = drag.x
                    translationY = drag.y
                }
                .drawWithCache {
                    val path = Path()
                    onDrawBehind {
                        val h = rest.toPx()
                        val rim = (grown - rest).toPx() / 2f * press
                        val pad = grown.toPx() / 2f
                        val room = size.width - pad * 2f
                        val top = (size.height - h) / 2f
                        val at = shown.map { it.value.coerceIn(0f, 1f) }
                        fun x(f: Float) = pad + room * f
                        path.rewind()
                        val outer = h / 2f + rim
                        path.addContinuousRoundRect(Rect(pad - outer, top - rim, size.width - pad + outer, top + h + rim), outer, outer)
                        val fillBox = if (plain) Rect.Zero else Rect(x(if (at.size == 2) at[0] else 0f) - h / 2f, top, x(at.last()) + h / 2f, top + h)
                        // 缓冲到哪：垫在填色下面，淡一档
                        val ahead = if (loaded.value > 0f) Rect(x(0f) - h / 2f, top, x(loaded.value) + h / 2f, top + h) else null
                        drawSliderBody(path, track, fillBox, fill, light, ahead) {
                            if (steps in 1..20) for (i in 0..steps + 1) {
                                val f = i / (steps + 1f)
                                val covered = !plain && f <= at.last() && (at.size == 1 || f >= at[0])
                                drawCircle(if (covered) colors.onAccent.copy(alpha = 0.55f) else if (plain) fill.copy(alpha = 0.45f) else colors.ink.copy(alpha = 0.18f), 2.5.dp.toPx(), Offset(x(f), size.height / 2f))
                            }
                        }
                        if (ring.value > 0.01f) {
                            val line = 1.5.dp.toPx()
                            val out = h / 2f + 1.dp.toPx() + line / 2f
                            drawRoundRect(
                                fill, Offset(pad - out, size.height / 2f - out), Size(room + out * 2f, out * 2f), CornerRadius(out),
                                Stroke(line), alpha = ring.value,
                            )
                        }
                        at.forEachIndexed { i, f ->
                            val b = tails[i].value.coerceIn(0f, 1f)
                            val long = abs(x(f) - x(b))
                            // 拉得越长越扁
                            val gap = if (steps > 0) room / (steps + 1) else room
                            val thin = 1f - 0.22f * (long / gap).coerceAtMost(1f)
                            val round = rest.toPx() / 2f * KNOB_SHARE * knobs[i].value * thin
                            drawRoundRect(knobColor, Offset(minOf(x(f), x(b)) - round, size.height / 2f - round), Size(long + round * 2f, round * 2f), CornerRadius(round))
                            if (plain) drawCircle(colors.onAccent, round * 0.4f, Offset((x(f) + x(b)) / 2f, size.height / 2f))
                        }
                    }
                },
        )
        // 读屏和键盘：每一头是一个可调的进度
        Row(Modifier.fillMaxSize()) {
            values.forEachIndexed { i, v ->
                val keyed = remember { booleanArrayOf(false) }
                Spacer(
                    Modifier.weight(1f).fillMaxHeight().onFocusChanged {
                        // 按着键时焦点走了，和手势被打断一样处理
                        if (!it.isFocused && keyed[0]) {
                            keyed[0] = false
                            letGo()
                        }
                    }.onKeyEvent {
                        val way = when (it.key) {
                            Key.DirectionLeft -> -1
                            Key.DirectionRight -> 1
                            else -> return@onKeyEvent false
                        }
                        if (it.type == KeyEventType.KeyDown) {
                            keyed[0] = true
                            move(i, current[i] + way * if (steps > 0) 1f / (steps + 1) else KEY_STEP)
                        } else if (it.type == KeyEventType.KeyUp && keyed[0]) {
                            keyed[0] = false
                            try {
                                finished?.invoke()
                            } finally {
                                letGo()
                            }
                        }
                        true
                    }.focusable(enabled, sources[i]).semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(v, range, steps)
                        if (!enabled) disabled()
                        setProgress { target ->
                            // 读屏调节不经过触摸循环，也要在提交后结束预览。
                            try {
                                move(i, (target - range.start) / span)
                                finished?.invoke()
                                true
                            } finally {
                                letGo()
                            }
                        }
                    },
                )
            }
        }
    }
}

/** [AppSlider] 占的高度：撑开后也不会超出。 */
val AppSliderHeight = 33.dp

private const val NONE = -1

/** 没有档位时，左右键一次走多少。 */
private const val KEY_STEP = 0.05f

/** 整条最多被牵走多远，和刚开始时手指每走一步它跟几成。只要觉得出它有分量，多了就晃。 */
private val DRAG_LIMIT = 6.dp
private const val DRAG_SHARE = 0.03f

private fun tug(distance: Float, limit: Float): Float =
    sign(distance) * limit * (1f - 1f / (abs(distance) * DRAG_SHARE / limit + 1f))

/** 吸力：离哪一档近就往哪一档贴，正中间才跟手指一样。 */
internal fun magnet(at: Float): Float {
    val stop = at.roundToInt()
    val off = at - stop
    return stop + sign(off) * 0.5f * (2f * abs(off)).pow(1.8f)
}

/** 滑块半径占整条半高的几成，按住时放大多少。 */
private const val KNOB_SHARE = 0.72f
private const val KNOB_HELD = 1.127f

/** 滑杆的身子：[path] 里铺轨道，[box] 那一段是填色，手指的光盖在上面。[AppSlider] 和 [SlideTrack] 共用。 */
internal fun DrawScope.drawSliderBody(path: Path, track: Color, box: Rect, fill: Color, light: (DrawScope.() -> Unit)?, ahead: Rect? = null, marks: DrawScope.() -> Unit = {}) = clipPath(path) {
    drawRect(track)
    if (ahead != null) drawRoundRect(fill, ahead.topLeft, ahead.size, CornerRadius(ahead.height / 2f), alpha = 0.3f)
    drawRoundRect(fill, box.topLeft, box.size, CornerRadius(box.height / 2f))
    marks()
    light?.invoke(this)
}

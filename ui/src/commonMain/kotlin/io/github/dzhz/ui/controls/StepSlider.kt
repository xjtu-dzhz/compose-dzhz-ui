package io.github.dzhz.ui.controls

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import io.github.dzhz.ui.motion.focusing
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * 只有几档的滑杆（思考强度、字号）。拖着时每一档都有吸力：靠近了自己贴上去，要离开得多拉一点，中间那段很快滑过；过一档轻震一下。
 * 滑块的头跟得紧、尾巴慢半拍，两档之间会拉长。右上角写着此刻是哪一档，手指过了一半就换，不等松手；后面的 [suffix] 不动。
 *
 * 只要给出有哪几档，会变的是哪几个字它自己知道，页面不用管动画。松手才算选中（[onSelect]）。
 *
 * @param options 从低到高，两档以上
 * @param suffix 每一档后面都一样的字：「高」「思考」写成「高思考」
 * @param filled 有高低之分时从左边填到滑块；只是并列的几种就不填
 */
@Composable
fun StepSlider(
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
    val now by rememberUpdatedState(selected.coerceIn(0, last))
    val pick by rememberUpdatedState(onSelect)
    val touch = LocalHapticFeedback.current
    val colors = DzhzTheme.colors
    /** 手指在第几档的位置上（带小数）；没拖就是 null。 */
    var finger by remember { mutableStateOf<Float?>(null) }
    val near = finger?.roundToInt() ?: now
    val goal = finger?.let(::magnet) ?: now.toFloat()
    val head = animateFloatAsState(goal, spring(0.86f, 1100f, 0.0005f))
    val tail = animateFloatAsState(goal, spring(1f, 260f, 0.0005f))
    val glow = rememberTouch(enabled, SpotlightPreset.OpaqueMedium1, follow = false, press = false)
    var down by remember { mutableStateOf(false) }
    val held = animateFloatAsState(if (down) 1f else 0f, spring(0.8f, 380f))
    val fill = if (enabled) colors.accent else colors.accentOff

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Spacer(
            Modifier.ownsHorizontalDrag().fillMaxWidth().height(TrackHeight).touchable(glow)
                .semantics {
                    if (title.isNotEmpty()) contentDescription = title
                    stateDescription = options[now] + suffix
                    progressBarRangeInfo = ProgressBarRangeInfo(now.toFloat(), 0f..last.toFloat(), last - 1)
                    if (!enabled) disabled()
                    setProgress { to -> if (enabled) pick(to.roundToInt().coerceIn(0, last)); enabled }
                }
                .pointerInput(enabled, last) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val pad = size.height / 2f
                        val step = ((size.width - pad * 2f) / last).coerceAtLeast(1f)
                        fun at(x: Float) = ((x - pad) / step).coerceIn(0f, last.toFloat())
                        fun choose(to: Int) { if (to != now) pick(to) }
                        val first = awaitFirstDown()
                        down = true
                        try {
                        val drag = awaitHorizontalTouchSlopOrCancellation(first.id) { change, _ -> change.consume() }
                        if (drag == null) {
                            // 没拖就抬手：点哪去哪。被外面的滚动接走的不算
                            val up = currentEvent.changes.firstOrNull { it.id == first.id }
                            if (up != null && !up.pressed && !up.isConsumed) {
                                up.consume()
                                val to = at(first.position.x).roundToInt()
                                if (to != now) touch.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                choose(to)
                            }
                            return@awaitEachGesture
                        }
                        // 按在滑块上就保持手指和它的相对位置，不跳一下
                        val from = at(first.position.x)
                        val grab = if (abs(from - now) * step < size.height * 0.6f) now - from else 0f
                        var passed = now
                        fun follow(x: Float) {
                            val to = (at(x) + grab).coerceIn(0f, last.toFloat())
                            finger = to
                            if (to.roundToInt() != passed) {
                                passed = to.roundToInt()
                                touch.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                        }
                        var released = false
                        try {
                            follow(drag.position.x)
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == drag.id } ?: break
                                if (!change.pressed) { released = true; change.consume(); break }
                                if (change.positionChanged()) follow(change.position.x)
                                change.consume()
                            }
                        } finally {
                            if (released) choose(passed)
                            finger = null
                        }
                        } finally { down = false }
                    }
                }
                .drawBehind {
                    val h = size.height
                    val pad = h / 2f
                    val step = (size.width - h) / last
                    val a = pad + step * head.value.coerceIn(-0.04f, last + 0.04f)
                    val b = pad + step * tail.value.coerceIn(0f, last.toFloat())
                    // 按住时轨道从里面撑开一圈，和 AppSlider 一样
                    val shy = 2.5.dp.toPx() * (1f - held.value)
                    val body = Rect(shy, shy, size.width - shy, h - shy)
                    val right = maxOf(a, b)
                    val filling = if (filled) body.copy(right = (right + pad - shy).coerceAtMost(body.right)) else body.copy(right = body.left)
                    drawSliderBody(Path().apply { addContinuousRoundRect(body, body.height / 2f, body.height / 2f) }, colors.groove, filling, fill, glow.light) {
                        for (i in 0..last) {
                            val x = pad + step * i
                            val covered = filled && x <= right + pad * 0.5f
                            drawCircle(if (covered) colors.onAccent.copy(alpha = 0.55f) else colors.ink.copy(alpha = 0.18f), 2.5.dp.toPx(), Offset(x, h / 2f))
                        }
                    }
                    // 两档之间头尾拉开，拉得越长越扁
                    val long = abs(a - b)
                    val tall = (h - 10.dp.toPx() + 3.dp.toPx() * held.value) * (1f - 0.22f * (long / step).coerceAtMost(1f))
                    val knob = Rect(Offset(minOf(a, b) - tall / 2f, (h - tall) / 2f), Size(long + tall, tall))
                    drawSolid(Path().apply { addContinuousRoundRect(knob, tall / 2f, tall / 2f) }, knob, if (filled) colors.onAccent else fill, solid = !filled, dark = glow.dark)
                },
        )
        Layout(
            { options.forEachIndexed { i, name -> Text(name, color = if (i == near) colors.ink else colors.muted, fontSize = TextSizes.Note, maxLines = 1) } },
            Modifier.fillMaxWidth().padding(top = 8.dp).clearAndSetSemantics { },
        ) { measurables, constraints ->
            val children = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val tall = children.maxOf { it.height }
            layout(constraints.maxWidth, tall) {
                // 每个字对着自己那一档，两头的贴着边
                val pad = TrackHeight.toPx() / 2f
                val step = (constraints.maxWidth - pad * 2f) / last
                children.forEachIndexed { i, child ->
                    child.place((pad + step * i - child.width / 2f).roundToInt().coerceIn(0, (constraints.maxWidth - child.width).coerceAtLeast(0)), 0)
                }
            }
        }
    }
}

private val TrackHeight = 40.dp

/** 吸力：离哪一档近就往哪一档贴，正中间才跟手指一样。 */
internal fun magnet(at: Float): Float {
    val stop = at.roundToInt()
    val off = at - stop
    return stop + sign(off) * 0.5f * (2f * abs(off)).pow(1.8f)
}

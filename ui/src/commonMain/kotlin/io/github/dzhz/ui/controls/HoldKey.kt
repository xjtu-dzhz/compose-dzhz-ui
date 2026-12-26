package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.feedback.TypingDots
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.floatingSurface
import kotlin.math.PI
import kotlin.math.sin

/** 按住说话走到哪一步了。 */
enum class HoldPhase { Idle, Listening, Working }

/**
 * 按住说话的圆钮，和 [io.github.dzhz.ui.fields.SendKey] 一样大。按住开始，往上滑到够远是「松手取消」，滑回来又算数；松手结束。
 *
 * @param onArm 滑进、滑出取消区时叫一次
 * @param onEnd 松手或被打断，都会叫，只叫一次
 * @param onTap 只点了一下，没按住
 */
@Composable
fun HoldKey(
    phase: HoldPhase, onStart: () -> Unit, onEnd: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, onArm: (Boolean) -> Unit = {}, onTap: () -> Unit = {},
    icon: ImageVector = SoftIcons.Mic.outline, label: String = LocalUiWords.current.holdToTalk,
) {
    val scheme = DzhzTheme.colors
    val haptics = LocalHapticFeedback.current
    val words = LocalUiWords.current
    var armed by remember { mutableStateOf(false) }
    val live = phase == HoldPhase.Listening
    val listening by rememberUpdatedState(live)
    val usable = enabled && phase != HoldPhase.Working
    // 一碰就开始往上涌，涌满那一刻正好开始录；提前松手退回去
    val rise = remember { Animatable(if (live) 1f else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(phase) { if (phase != HoldPhase.Listening) rise.animateTo(0f, tween(260)) }
    val touch = rememberTouch(usable, SpotlightPreset.OpaqueSmall1)
    val grown = animateFloatAsState(if (live) 1.2f else 1f, spring(0.5f, 420f))
    val hue by animateColorAsState(if (armed && live) scheme.danger else scheme.accent, tween(180))
    val start by rememberUpdatedState(onStart)
    val end by rememberUpdatedState(onEnd)
    val arm by rememberUpdatedState(onArm)
    val tap by rememberUpdatedState(onTap)
    Box(
        modifier.size(42.dp).semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = if (phase == HoldPhase.Working) words.transcribing else label
            if (usable) onClick { tap(); true } else disabled()
        }.pointerInput(usable) {
            if (!usable) return@pointerInput
            val far = 60.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown()
                scope.launch { rise.snapTo(0f); rise.animateTo(1f, tween(viewConfiguration.longPressTimeoutMillis.toInt(), easing = LinearEasing)) }
                fun fall() { scope.launch { rise.animateTo(0f, tween(220)) } }
                val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation()?.also { it.consume() } ?: PointerCancelled }
                if (up === PointerCancelled) { fall(); return@awaitEachGesture }
                if (up != null) { fall(); tap(); return@awaitEachGesture }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                armed = false
                start()
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        val now = down.position.y - change.position.y > far
                        if (now != armed) { armed = now; haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); arm(now) }
                    }
                } finally {
                    // 没真的录起来（在要权限）：没人会换状态，自己退回去
                    if (!listening) fall()
                    end()
                    armed = false
                }
            }
        },
        Alignment.Center,
    ) {
        Box(
            Modifier.touchable(touch) { scaleX *= grown.value; scaleY *= grown.value }.size(42.dp).solidSurface(touch, ContinuousCapsule, LayerColors.button, solid = rise.value > 0.5f)
                .drawBehind {
                    val t = rise.value
                    if (t <= 0f) return@drawBehind
                    clipPath(Path().apply { addOval(Rect(Offset(center.x, size.height), size.height * 1.12f * t)) }) {
                        drawRect(Brush.verticalGradient(listOf(lerp(hue, Color.White, 0.16f), hue), endY = size.height * 0.75f))
                        drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0f)), Offset(center.x, 0f), size.width * 0.62f))
                    }
                },
            Alignment.Center,
        ) {
            SoftSwap(phase == HoldPhase.Working, blur = 4.dp) { working ->
                if (working) TypingDots(size = 5.dp) else Icon(icon, null, Modifier.size(22.dp), tint = lerp(scheme.muted, Color.White, ((rise.value - 0.35f) / 0.4f).coerceIn(0f, 1f)))
            }
        }
    }
}

private val PointerCancelled = Any()

/** 按住说话时浮出来的胶囊：在听时是跟着音量走的波，滑进取消区变红，识别时换成三个点。[level] 是此刻音量，0 到 1，每帧来问。 */
@Composable
fun VoicePill(phase: HoldPhase, armed: Boolean, level: () -> Float, modifier: Modifier = Modifier) {
    val scheme = DzhzTheme.colors
    val words = LocalUiWords.current
    val hue by animateColorAsState(if (armed) scheme.danger else scheme.accent, tween(180))
    val past = remember { FloatArray(BARS) }
    val moved = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(phase) {
        if (phase != HoldPhase.Listening) return@LaunchedEffect
        past.fill(0f)
        var since = 0L
        while (true) withFrameNanos { now ->
            if (since == 0L) since = now
            val step = (now - since) / 55e6f
            if (step >= 1f) { past.copyInto(past, 0, 1); past[BARS - 1] = level().coerceIn(0f, 1f); since = now; moved.floatValue = 0f } else moved.floatValue = step
        }
    }
    Box(modifier.floatingSurface(ContinuousRoundedShape(26.dp), elevation = 16.dp).padding(horizontal = 22.dp, vertical = 14.dp), Alignment.Center) {
        SoftSwap(phase == HoldPhase.Working, blur = 6.dp) { working ->
            if (working) Row(Modifier.heightIn(min = 54.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { TypingDots(color = scheme.accent); Text(words.transcribing, fontWeight = FontWeight.Medium) }
            else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.size(172.dp, 32.dp)) {
                    // 从右往左流过去，两头淡，中间高
                    val gap = size.width / (BARS - 1)
                    val wide = gap * 0.5f
                    clipRect {
                        for (i in 0 until BARS) {
                            val x = gap * (i - moved.floatValue)
                            val place = (x / size.width).coerceIn(0f, 1f)
                            val hill = sin(PI * place).toFloat()
                            val tall = (size.height * (0.12f + 0.88f * past[i] * (0.45f + 0.55f * hill))).coerceAtLeast(wide)
                            drawRoundRect(hue, Offset(x - wide / 2f, (size.height - tall) / 2f), Size(wide, tall), CornerRadius(wide / 2f), alpha = 0.25f + 0.75f * hill)
                        }
                    }
                }
                SoftSwap(if (armed) words.letGoToCancel else words.listening, blur = 4.dp) { Text(it, color = if (armed) scheme.danger else scheme.muted, style = DzhzTheme.type.note) }
            }
        }
    }
}

private const val BARS = 26

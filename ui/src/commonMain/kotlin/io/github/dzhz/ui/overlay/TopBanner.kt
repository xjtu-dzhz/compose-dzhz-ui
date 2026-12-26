/*
 * 从顶部出现、按住暂停、往上甩走、撤销带倒计时圈，这几样做法来自 Mochi（mochi-compose contributors，Apache-2.0）的 MochiToast；
 * 材质和弹簧是自己的：实色胶囊加上沿一道光，几乎不回弹。
 */
package io.github.dzhz.ui.overlay

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.components.ContinuousCapsule
import io.github.dzhz.ui.components.SoftSwap
import io.github.dzhz.ui.components.rememberRimTouch
import io.github.dzhz.ui.components.softRim
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 一条提示。[action] 是右边的按钮（「撤销」），有它时停得久一点，旁边有倒计时圈。 */
class BannerData internal constructor(
    val text: String, val detail: String?, val icon: ImageVector?, val action: String?, val millis: Long, val onAction: () -> Unit,
)

@Stable
class TopBannerState {
    internal var current by mutableStateOf<BannerData?>(null)
    internal var open by mutableStateOf(false)

    /** 上一条还在就原地换成新的，不排队。 */
    fun show(text: String, detail: String? = null, icon: ImageVector? = null, action: String? = null, onAction: () -> Unit = {}) {
        val length = text.length + (detail?.length ?: 0)
        val millis = if (action != null) 5000L else (2200L + (length - 14).coerceAtLeast(0) * 60L).coerceAtMost(5000L)
        current = BannerData(text, detail, icon, action, millis, onAction)
        open = true
    }

    fun dismiss() { open = false }
}

/** 放在整个界面最上面一层。没有提示时不占触摸。 */
@Composable
fun TopBannerHost(state: TopBannerState, modifier: Modifier = Modifier) {
    val data = state.current ?: return
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(0f) }
    val drag = remember { Animatable(0f) }
    var held by remember { mutableStateOf(false) }
    val left = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(state.open) {
        if (state.open) shown.animateTo(1f, spring(0.86f, 260f, 0.001f))
        else {
            shown.animateTo(0f, tween(220))
            drag.snapTo(0f)
            state.current = null
        }
    }
    LaunchedEffect(data) {
        left.floatValue = 1f
        var last = withFrameNanos { it }
        while (left.floatValue > 0f) withFrameNanos { now ->
            // 按住就停表，看完再走
            if (!held) left.floatValue -= (now - last) / 1e6f / data.millis
            last = now
        }
        state.dismiss()
    }
    val dark = LocalIsDarkTheme.current
    val colors = MiuixTheme.colorScheme
    val rim = rememberRimTouch()
    Box(modifier.fillMaxSize().statusBarsPadding().padding(top = 8.dp, start = 20.dp, end = 20.dp), Alignment.TopCenter) {
        Row(
            Modifier
                .graphicsLayer {
                    val p = shown.value
                    translationY = drag.value - (size.height + 40.dp.toPx()) * (1f - p).coerceAtLeast(-0.05f)
                    scaleX = 0.92f + 0.08f * p
                    scaleY = scaleX
                    alpha = (p * 1.6f).coerceIn(0f, 1f)
                }
                .pointerInput(state) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        held = true
                        val tracker = VelocityTracker()
                        var moved = 0f
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                tracker.addPosition(change.uptimeMillis, change.position)
                                moved += change.positionChange().y
                                // 往上一比一，往下只让一点点
                                val to = if (moved < 0f) moved else moved * 0.2f
                                scope.launch { drag.snapTo(to) }
                                if (kotlin.math.abs(moved) > viewConfiguration.touchSlop) change.consume()
                            }
                        } finally {
                            held = false
                        }
                        val speed = tracker.calculateVelocity().y
                        if (moved < -24.dp.toPx() || moved < -6.dp.toPx() && speed < -600.dp.toPx()) state.dismiss()
                        else scope.launch { drag.animateTo(0f, spring(1f, 420f)) }
                    }
                }
                .shadow(if (dark) 0.dp else 18.dp, ContinuousCapsule, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.35f))
                .clip(ContinuousCapsule)
                .softRim(ContinuousCapsule, if (dark) colors.surfaceContainerHighest else colors.surfaceContainer, false, dark, rim)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .animateContentSize(spring(1f, 420f)),
        ) {
            SoftSwap(data, blur = 6.dp) { BannerContent(it, { left.floatValue }) { it.onAction(); state.dismiss() } }
        }
    }
}

@Composable
private fun BannerContent(data: BannerData, left: () -> Float, act: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.heightIn(min = 48.dp).padding(start = 18.dp, end = if (data.action != null) 8.dp else 20.dp, top = 9.dp, bottom = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (data.action != null) {
            Canvas(Modifier.size(18.dp)) {
                val line = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
                val inset = line.width / 2f
                val box = Size(size.width - line.width, size.height - line.width)
                drawArc(colors.primary.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), box, style = line)
                drawArc(colors.primary, -90f, 360f * left().coerceIn(0f, 1f), false, Offset(inset, inset), box, style = line)
            }
        } else if (data.icon != null) {
            Icon(data.icon, null, Modifier.size(20.dp), tint = colors.primary)
        }
        Column(Modifier.widthIn(max = 240.dp)) {
            Text(data.text, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (data.detail != null) {
                Text(data.detail, color = colors.onSurfaceVariantSummary, style = MiuixTheme.textStyles.footnote1, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (data.action != null) {
            Text(
                data.action,
                Modifier.clip(ContinuousCapsule).clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = act)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = colors.primary, fontWeight = FontWeight.Medium,
            )
        }
    }
}

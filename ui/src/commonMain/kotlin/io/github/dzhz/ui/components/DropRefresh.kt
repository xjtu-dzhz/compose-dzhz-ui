package io.github.dzhz.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 下拉刷新：空出来的地方浮出一根细线，越拉越弯，弯成一个环就是拉够了，轻震一下；松手才刷新，没松手之前往回推，环又展开成线。
 * 刷新时环转着，内容照常能滚；好了以后环展开、淡掉。
 *
 * @param topPadding 从多低的地方开始算空出来的部分，通常是顶栏的下沿
 */
@Composable
fun DropRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    color: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val refresh by rememberUpdatedState(onRefresh)
    val state = remember { DropRefreshState() }
    state.scope = scope
    state.trigger = with(density) { 84.dp.toPx() }
    state.haptics = haptics
    state.refresh = { refresh() }
    LaunchedEffect(refreshing) { state.follow(refreshing) }
    LaunchedEffect(state.busy) {
        if (!state.busy) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            state.turn = (state.turn + (now - last) / 1e9f * 330f) % 360f
            last = now
        }
    }
    val ink = color.takeOrElse { MiuixTheme.colorScheme.primary }
    val quiet = MiuixTheme.colorScheme.onSurfaceVariantSummary
    // 拉够以前是安静的灰，够了才亮成主题色
    val ready by animateFloatAsState(if (state.broken) 1f else 0f, spring(1f, 420f, 0.001f))
    Box(
        modifier.clipToBounds().nestedScroll(state).drawWithContent {
            drawContent()
            val pull = state.pull.value
            if (pull < 1f) return@drawWithContent
            val part = (pull / state.trigger).coerceIn(0f, 1f)
            // 始终在空出来那一块的正中
            val at = Offset(size.width / 2f, topPadding.toPx() + pull / 2f)
            val r = 11.dp.toPx()
            val tint = lerp(quiet, ink, ready)
            val width = 2.2.dp.toPx()
            if (state.busy && !state.closing) cometRing(at, r, state.turn, tint, 1f, width)
            else {
                val curl = if (state.closing) state.size.value else ((part - 0.3f) / 0.7f).coerceIn(0f, 1f)
                val seen = if (state.closing) state.size.value else ((part - 0.12f) / 0.35f).coerceIn(0f, 1f)
                curlingLine(at, r, curl * curl * (3f - 2f * curl), tint, seen, width)
            }
        },
    ) {
        Box(Modifier.offset { IntOffset(0, state.pull.value.roundToInt()) }) { content() }
    }
}

@Stable
private class DropRefreshState : NestedScrollConnection {
    lateinit var scope: CoroutineScope
    lateinit var haptics: HapticFeedback
    var refresh: () -> Unit = {}
    var trigger = 1f
    val pull = Animatable(0f)
    val size = Animatable(1f)
    var turn by mutableFloatStateOf(0f)
    var broken by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var closing by mutableStateOf(false)
        private set
    private var raw = 0f
    private var job: Job? = null

    /** 手指走多少只跟一截，越拉越难。 */
    private fun resist(x: Float) = trigger * 2.1f * (1f - 1f / (x / (trigger * 2.1f) * 0.72f + 1f))

    private fun move(delta: Float): Float {
        val before = raw
        raw = (raw + delta).coerceAtLeast(0f)
        val at = resist(raw)
        job?.cancel()
        job = scope.launch { pull.snapTo(at) }
        // 合上和重新展开错开一点，停在边上不会来回跳
        if (!broken && at >= trigger) {
            broken = true
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        } else if (broken && at < trigger * 0.82f) broken = false
        return raw - before
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (busy || closing || source != NestedScrollSource.UserInput || available.y >= 0f || raw <= 0f) return Offset.Zero
        return Offset(0f, move(available.y))
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (busy || closing || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        return Offset(0f, move(available.y))
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (raw <= 0f || busy) return Velocity.Zero
        raw = 0f
        if (broken) {
            busy = true
            refresh()
            job?.cancel()
            job = scope.launch { pull.animateTo(trigger * 0.82f, spring(0.86f, 340f)) }
        } else {
            job?.cancel()
            job = scope.launch { pull.animateTo(0f, spring(1f, 380f)) }
        }
        return available
    }

    /** 数据好了：环展开、淡掉，内容跟着上来。 */
    suspend fun follow(refreshing: Boolean) {
        if (refreshing) {
            if (busy) return
            busy = true
            broken = true
            pull.animateTo(trigger * 0.82f, spring(1f, 340f))
        } else if (busy) {
            closing = true
            val content = scope.launch { pull.animateTo(0f, tween(420, delayMillis = 120, easing = FastOutSlowInEasing)) }
            size.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
            content.join()
            busy = false
            broken = false
            closing = false
            turn = 0f
            size.snapTo(1f)
        }
    }
}

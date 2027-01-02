/*
 * 从顶部出现、按住暂停、甩走，这几样做法来自 Mochi（mochi-compose contributors，Apache-2.0）的 MochiToast；
 * 撤销放在底部、倒计时画在胶囊的边上，材质和弹簧，是自己的。
 */
package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.PillButton
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.floatingSurface
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

internal class BannerData(
    val text: String, val detail: String? = null, val icon: ImageVector? = null, val failed: Boolean = false,
    val count: Int = 1, val millis: Long,
    /** 边上画一圈线，表示还剩多少时间。 */
    val timed: Boolean = false,
    val action: String? = null, val onAction: () -> Unit = {},
)

/** 一个位置上的那一条：新的来了原地换掉，不排队。 */
@Stable
internal class BannerSlot {
    var data by mutableStateOf<BannerData?>(null)
    var open by mutableStateOf(false)

    fun show(next: BannerData) {
        data = next
        open = true
    }
}

@Stable
class BannerState {
    internal val notice = BannerSlot()
    internal val undo = BannerSlot()
    private val undos = mutableListOf<() -> Unit>()

    /** 撤销还在底下时来的邀请先等着，撤销走了再出来。 */
    private var waiting: BannerData? = null

    /** 告诉一声就行的：从顶上来，不挡手。 */
    fun show(text: String, detail: String? = null, icon: ImageVector? = null) =
        notice.show(BannerData(text, detail, icon, millis = readingMillis(text, detail)))

    /** 没办成的：也从顶上来，带红色图标，多停一会儿。 */
    fun fail(text: String, detail: String? = null) =
        notice.show(BannerData(text, detail, Glyphs.Error, failed = true, millis = readingMillis(text, detail) * 3 / 2))

    /**
     * 做完还能反悔的：从底下来，手够得着。上一条还没走、说的又是同一件事（[done] 相同），就并成一条只加数，撤销时一起恢复。
     * [action]：按钮上的字，不给就是「撤销」。
     */
    fun undoable(done: String, action: String? = null, onUndo: () -> Unit) {
        if (!undo.open || undo.data?.text != done) undos.clear()
        undos += onUndo
        undo.show(BannerData(done, count = undos.size, millis = 5000L, timed = true, action = action ?: "") {
            val all = undos.asReversed().toList()
            undos.clear()
            all.forEach { it() }
        })
    }

    /** 问一声要不要去看看（有新版本、有未完成的内容）：带按钮，所以从底下来，线走完就算了。 */
    fun offer(text: String, action: String, icon: ImageVector? = null, millis: Long = 7000L, onAction: () -> Unit) {
        val next = BannerData(text, icon = icon, millis = millis, timed = true, action = action, onAction = onAction)
        if (undo.open && undos.isNotEmpty()) waiting = next else {
            waiting = null
            undos.clear()
            undo.show(next)
        }
    }

    /** 底下那条走完了。 */
    internal fun lowGone() {
        undos.clear()
        waiting?.let { waiting = null; undo.show(it) }
    }

    /** [millis] 毫秒内再做一次才算数的（再按一次退出）：没有按钮，也从顶上来，边上的线走完就过期；窗口失去焦点时提前过期。 */
    fun countdown(text: String, millis: Long) = notice.show(BannerData(text, millis = millis, timed = true))

    /** 窗口要走了：限时的那条直接拿掉，不演收起，免得留在退场的画面上。 */
    internal fun expireCountdown() {
        if (notice.data?.timed != true) return
        notice.open = false
        notice.data = null
    }
}

/** 一句话停多久：短的 2.2 秒，字多就久一点，最多 5 秒。 */
internal fun readingMillis(text: String, detail: String? = null): Long =
    (2200L + (text.length + (detail?.length ?: 0) - 14).coerceAtLeast(0) * 60L).coerceAtMost(5000L)

/**
 * 放在整个界面最上面一层，面板和对话框打开时也看得到；没有提示时不占触摸。
 * [bottomPadding]：底下那条离屏幕底边多高，有底栏时给它的上沿；不给就在系统导航条上方。
 */
@Composable
fun BannerHost(state: BannerState, modifier: Modifier = Modifier, bottomPadding: Dp? = null) = AboveOverlays {
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(state, focused) { if (!focused) state.expireCountdown() }
    Box(modifier.fillMaxSize()) {
        Banner(state.notice, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp), side = -1f) {}
        val keys = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        // 键盘开着时停在键盘上面
        val above = if (bottomPadding != null) Modifier.padding(bottom = maxOf(bottomPadding, keys + 12.dp))
        else Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)).padding(bottom = 20.dp)
        Banner(state.undo, Modifier.align(Alignment.BottomCenter).then(above), side = 1f, onGone = state::lowGone)
    }
}

/** [side]：从哪边来、往哪边甩走，-1 上、1 下；左右一滑也走。 */
@Composable
private fun Banner(slot: BannerSlot, modifier: Modifier, side: Float, onGone: () -> Unit) {
    val data = slot.data ?: return
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(0f) }
    val drag = remember { Animatable(0f) }
    val slide = remember { Animatable(0f) }
    val gone by rememberUpdatedState(onGone)
    var held by remember { mutableStateOf(false) }
    val left = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(slot.open, data) {
        if (slot.open) {
            // 上一条正滑到一半：连位置一起收回来
            launch { slide.animateTo(0f, spring(1f, 400f)) }
            launch { drag.animateTo(0f, spring(1f, 400f)) }
            shown.animateTo(1f, spring(0.86f, 260f, 0.001f))
        }
        else {
            // 横着滑走的接着往那边去，不再往上下收
            if (kotlin.math.abs(slide.value) > 1f) slide.animateTo(slide.value * 6f, tween(200)) else shown.animateTo(0f, tween(220))
            shown.snapTo(0f)
            drag.snapTo(0f)
            slide.snapTo(0f)
            if (slot.data === data && !slot.open) {
                slot.data = null
                gone()
            }
        }
    }
    LaunchedEffect(data) {
        var last = withFrameNanos { it }
        // 又并进来一条：时间重新给足，边上的线是补满的，不是跳回去
        while (left.floatValue < 1f) withFrameNanos { now ->
            left.floatValue = (left.floatValue + (now - last) / 1e6f / 260f).coerceAtMost(1f)
            last = now
        }
        while (left.floatValue > 0f) withFrameNanos { now ->
            // 按住就停表，看完再走
            if (!held) left.floatValue -= (now - last) / 1e6f / data.millis
            last = now
        }
        if (slot.data === data) slot.open = false
    }
    val dark = LocalIsDarkTheme.current
    val colors = DzhzTheme.colors
    Box(
        modifier.padding(horizontal = 20.dp)
            .graphicsLayer {
                val p = shown.value
                val aside = (kotlin.math.abs(slide.value) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                translationX = slide.value
                translationY = drag.value + side * (size.height + 40.dp.toPx()) * (1f - p).coerceAtLeast(-0.05f)
                scaleX = 0.92f + 0.08f * p
                scaleY = scaleX
                alpha = (p * 1.6f).coerceIn(0f, 1f) * (1f - 0.8f * aside)
            }
            .pointerInput(slot, data) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    held = true
                    val tracker = VelocityTracker()
                    var moved = 0f
                    var across = 0f
                    var sideways: Boolean? = null
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            moved += change.positionChange().y
                            across += change.positionChange().x
                            // 提示条跟着手走，手指在它自己的坐标里几乎不动：速度按累计位移算
                            tracker.addPosition(change.uptimeMillis, Offset(across, moved))
                            // 先看清是横着还是竖着，定了就不换
                            if (sideways == null && maxOf(kotlin.math.abs(moved), kotlin.math.abs(across)) > viewConfiguration.touchSlop) sideways = kotlin.math.abs(across) > kotlin.math.abs(moved)
                            if (sideways == true) { val x = across; scope.launch { slide.snapTo(x) } }
                            else {
                                // 往来的那边一比一，反着只让一点点
                                val to = if (moved * side > 0f) moved else moved * 0.2f
                                scope.launch { drag.snapTo(to) }
                            }
                            if (sideways != null) change.consume()
                        }
                    } finally {
                        held = false
                    }
                    val away = moved * side
                    if (sideways == true) {
                        if (kotlin.math.abs(across) > size.width * 0.28f || kotlin.math.abs(tracker.calculateVelocity().x) > 700.dp.toPx()) slot.open = false
                        else scope.launch { slide.animateTo(0f, spring(0.86f, 420f)) }
                    } else if (away > 24.dp.toPx() || away > 6.dp.toPx() && tracker.calculateVelocity().y * side > 600.dp.toPx()) slot.open = false
                    else scope.launch { drag.animateTo(0f, spring(1f, 420f)) }
                }
            }
            // 一行时就是胶囊，话长折了行，圆角也不跟着变大
            .floatingSurface(ContinuousRoundedShape(28.dp), if (dark) colors.fillStrong else colors.card, 18.dp)
            .then(if (data.timed) Modifier.edgeCountdown(colors.accent) { left.floatValue } else Modifier)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .animateContentSize(spring(1f, 420f)),
    ) {
        if (data.action != null) Row(Modifier.heightIn(min = 48.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (data.icon != null) Icon(data.icon, null, Modifier.padding(end = 10.dp).size(20.dp), tint = colors.accent)
            SoftSwap(data.text, Modifier.weight(1f, fill = false), blur = 6.dp) { Text(it, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            // 连着做几次只换数字
            if (data.count > 1) RollText(LocalUiWords.current.items(data.count), fontWeight = FontWeight.Medium)
            // 内容换了，旧按钮上的按住和键盘焦点不能交给新操作。
            key(data) {
                PillButton(data.action.ifEmpty { LocalUiWords.current.undo }, {
                    if (slot.open && slot.data === data) {
                        slot.open = false
                        data.onAction()
                    }
                }, Modifier.padding(start = 12.dp), enabled = slot.open, small = true, tonal = true)
            }
        } else SoftSwap(data, blur = 6.dp) { NoticeContent(it) }
    }
}

@Composable
private fun NoticeContent(data: BannerData) {
    val colors = DzhzTheme.colors
    Row(
        Modifier.heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (data.icon != null) Icon(data.icon, null, Modifier.size(20.dp), tint = if (data.failed) colors.danger else colors.accent)
        Column(Modifier.widthIn(max = 320.dp).weight(1f, fill = false)) {
            Text(data.text, fontWeight = FontWeight.Medium, maxLines = if (data.detail != null) 2 else 4, overflow = TextOverflow.Ellipsis)
            if (data.detail != null) {
                Text(data.detail, color = colors.muted, style = DzhzTheme.type.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** 沿着边画一圈细线，从正上方起，还剩几成就画几成。 */
private fun Modifier.edgeCountdown(color: Color, left: () -> Float): Modifier = drawWithCache {
    val edge = Path().apply { addOutline(ContinuousRoundedShape(28.dp).createOutline(size, layoutDirection, this@drawWithCache)) }
    val measure = PathMeasure().apply { setPath(edge, true) }
    val length = measure.length
    val top = Offset(size.width / 2f, 0f)
    val start = (0 until 240).minBy { (measure.getPosition(length * it / 240f) - top).getDistanceSquared() } / 240f * length
    // 压在边上，外面那半被裁掉
    val line = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
    val part = Path()
    onDrawWithContent {
        drawContent()
        val end = start + length * left().coerceIn(0f, 1f)
        part.reset()
        measure.getSegment(start, end.coerceAtMost(length), part, true)
        if (end > length) measure.getSegment(0f, end - length, part, true)
        drawPath(part, color, style = line)
    }
}

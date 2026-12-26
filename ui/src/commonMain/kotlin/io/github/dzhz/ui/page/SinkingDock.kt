package io.github.dzhz.ui.page

import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 导航栏停稳时在哪、此刻退出去多少，底栏（[SinkingDock]）和侧栏（[SideDock]）都用它。进出时 [restBounds] 不变，离场后也还在：要飞向它、从它长出来的东西都认这个。 */
@Stable
class DockState {
    internal var slot: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())
    internal var motion: DockMotion? by mutableStateOf(null)

    /** 整条栏停稳时该在槽里的哪儿：每次排版都算，进出途中也是对的，换边、折痕变了马上跟着变。 */
    internal var rest by mutableStateOf(Offset.Zero)

    /** 没收短时整条栏多大。退到底以后它不在组合里，位置和槽高还靠它算。 */
    internal var full by mutableStateOf(IntSize.Zero)

    /** 量 [full] 时槽有多大。 */
    private var measuredIn = IntSize.Zero
    internal var slotSize = IntSize.Zero

    /** 栏的本体在整条栏里的位置，没收短时量的。 */
    private var inner: Rect? by mutableStateOf(null)
    internal var whole: LayoutCoordinates? = null
    internal var bar: LayoutCoordinates? = null

    /** 栏本体停稳时在槽里的位置。 */
    internal val body: Rect? get() = inner?.translate(rest)

    /** 栏不在的时候槽变了大小（转屏、分屏）：收短的样子量不出新的宽度，这一次不收短，直接回来。 */
    internal val stale: Boolean get() = measuredIn != slotSize && measuredIn != IntSize.Zero

    internal fun measured(size: IntSize) {
        if (motion?.narrow?.value != 0f) return
        full = size
        measuredIn = slotSize
    }

    /** 本体和整条栏谁先摆好说不准，两边摆好都来问一次。 */
    internal fun note() {
        val whole = whole?.takeIf { it.isAttached } ?: return
        val bar = bar?.takeIf { it.isAttached } ?: return
        if (motion?.narrow?.value != 0f) return
        inner = whole.localBoundingBoxOf(bar, clipBounds = false)
    }

    /** 底栏本体（挂了 [dockBody] 的那一块）停稳后的位置，窗口坐标。还没停稳过一次时为 null。 */
    val restBounds: Rect?
        get() {
            val at = slot?.takeIf { it.isAttached }?.positionInWindow() ?: return null
            return body?.translate(at)
        }

    /** 0 = 停在原处，1 = 整个退到屏幕外。绘制阶段读，进出时逐帧变。 */
    val sunk: Float get() = motion?.sunk?.value ?: 0f

    /** 收短到几成长。 */
    internal val length: Float get() = lerp(1f, NARROW, motion?.narrow?.value ?: 0f)
}

@Composable
fun rememberDockState(): DockState = remember { DockState() }

/**
 * 底栏的进出。底栏属于几个标签页共同的上一层，不跟着某一页的内容一起糊、一起缩：打开功能页时它自己退出，回来时自己回来。
 * 放在返回栈外面、转场的叠加层下面，页面才能从它上面盖过去。
 *
 * 退出：先往中间收短一截，再沉下去。回来：从底边浮上来，边升边向两边舒展回原宽，略冲过头再落稳；格子从中间往两边依次跟上（[dockItem]）。
 * 底栏的宽度是真的在变，图标不会被压扁。中途换主意就从当时的位置接着走。
 *
 * @param away 有别的页盖在上面
 * @param peek 返回手势拖着时露出来几成（0 = 没拖），绘制以外读，可以逐帧变；松手反悔会沉回去
 * @param perch 站在栏上的东西：底边对着栏的上沿，和栏一样宽，自己不占高度。它不跟着收窄、下沉，要退场自己按 [DockState.sunk] 演
 */
@Composable
fun SinkingDock(
    away: Boolean,
    modifier: Modifier = Modifier,
    state: DockState = rememberDockState(),
    peek: () -> Float = { 0f },
    perch: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = rememberDockMotion(away, state, peek)
    Layout(
        content = {
            Box(Modifier.layoutId(DockPart.Perch), content = perch)
            if (motion.present) DockBar(state, content)
        },
        modifier = modifier.fillMaxWidth().onGloballyPositioned { state.slot = it },
    ) { measurables, constraints ->
        val whole = constraints.maxWidth
        state.slotSize = IntSize(whole, constraints.maxHeight)
        val width = (whole * lerp(1f, NARROW, motion.narrow.value)).roundToInt().coerceIn(0, whole)
        val bar = measurables.firstOrNull { it.layoutId == DockPart.Bar }?.measure(constraints.copy(minWidth = width, maxWidth = width))
        // 沉到底时底栏不在组合里，槽还留着原来那么高
        if (bar != null) state.measured(IntSize(bar.width, bar.height))
        val height = bar?.height ?: state.full.height
        val body = state.body ?: Rect(0f, 0f, whole.toFloat(), 0f)
        val standing = measurables.first { it.layoutId == DockPart.Perch }.measure(
            Constraints.fixedWidth(body.width.roundToInt().coerceIn(0, whole)),
        )
        layout(whole, height) {
            // 影子比底栏高出一截，沉到底时一起出屏
            bar?.place((whole - width) / 2, ((bar.height + 24.dp.roundToPx()) * motion.sunk.value).roundToInt())
            standing.place(body.left.roundToInt(), body.top.roundToInt() - standing.height, 1f)
        }
    }
}

internal enum class DockPart { Bar, Perch }

/** 底栏、侧栏共用的进出。 */
@Composable
internal fun rememberDockMotion(away: Boolean, state: DockState, peek: () -> Float): DockMotion {
    val motion = remember { DockMotion(away) }
    SideEffect { state.motion = motion }
    val pulled by rememberUpdatedState(peek)
    LaunchedEffect(away) {
        if (away) {
            motion.leave()
            snapshotFlow { pulled().coerceIn(0f, 1f) }.collectLatest { motion.follow(it) }
        } else motion.arrive(whole = state.stale)
    }
    return motion
}

@Composable
internal fun DockBar(state: DockState, content: @Composable BoxScope.() -> Unit) = CompositionLocalProvider(LocalDock provides state) {
    Box(Modifier.layoutId(DockPart.Bar).onGloballyPositioned { state.whole = it; state.note() }, content = content)
}

/** 挂在底栏本体（那条胶囊）上，[DockState.restBounds] 和站在栏上的东西按它对齐。 */
@Composable
fun Modifier.dockBody(): Modifier {
    val dock = LocalDock.current ?: return this
    return onGloballyPositioned { dock.bar = it; dock.note() }
}

/** 挂在底栏每一格的内容上：回来时从中间往两边依次浮上来。不在 [SinkingDock] 里就什么都不做。 */
@Composable
fun Modifier.dockItem(index: Int, count: Int): Modifier {
    val dock = LocalDock.current ?: return this
    return graphicsLayer {
        val t = dock.motion?.item(index, count) ?: 1f
        translationY = 16.dp.toPx() * (1f - t)
        scaleX = lerp(0.72f, 1f, t)
        scaleY = scaleX
        alpha = t.coerceIn(0f, 1f)
    }
}

/** 收到最短时还剩几成宽。 */
private const val NARROW = 0.72f

internal val LocalDock = staticCompositionLocalOf<DockState?> { null }

/**
 * 三根弹簧：沉下去几成、收短几成、格子上来几成。谁先谁后看前一根走到哪，不数毫秒，
 * 所以半路换主意时三根都从当时的位置、带着当时的速度往回走，没有哪一根还在等。
 */
@Stable
internal class DockMotion(away: Boolean) {
    val sunk = Animatable(if (away) 1f else 0f)
    val narrow = Animatable(if (away) 1f else 0f)

    /** 几个格子共用的一根，各自取其中一段（[item]）：中间的先上来，两边依次跟上。 */
    private val rise = Animatable(if (away) 0f else 1f)

    /** 整个沉下去以后就不留在组合里。 */
    var present by mutableStateOf(!away)
        private set

    /** 第 [index] 格上来了几成，略冲过头再落稳。绘制阶段读。 */
    fun item(index: Int, count: Int): Float {
        val middle = (count - 1) / 2f
        val far = if (middle <= 0f) 0f else abs(index - middle) / middle
        val t = ((rise.value - STAGGER * far) / (1f - STAGGER)).coerceIn(0f, 1f) - 1f
        return 1f + t * t * ((OVER + 1f) * t + OVER)
    }

    suspend fun leave() {
        if (!present) return
        coroutineScope {
            launch { narrow.animateTo(1f, spring(1f, 520f)) }
            // 先看得出收了一下，再沉
            snapshotFlow { narrow.value }.first { it > 0.16f }
            sunk.animateTo(1f, spring(1f, 330f))
        }
        hide()
    }

    /** [whole] 时一直是原来的长度，只进来、不舒展。 */
    suspend fun arrive(whole: Boolean = false) {
        if (whole) narrow.snapTo(0f)
        present = true
        coroutineScope {
            launch { sunk.animateTo(0f, spring(0.74f, 300f, 0.001f)) }
            launch { rise.animateTo(1f, spring(1f, 110f, 0.001f)) }
            // 露出一截才开始往两边舒展
            snapshotFlow { sunk.value }.first { it < 0.86f }
            narrow.animateTo(0f, spring(0.66f, 210f, 0.001f))
        }
    }

    /** 返回手势拖着：跟手露出一点，松手反悔沉回去。 */
    suspend fun follow(peek: Float) {
        if (peek <= 0f && !present) return
        present = true
        coroutineScope {
            launch { rise.animateTo(0.6f * peek, spring(1f, 700f, 0.001f)) }
            sunk.animateTo(1f - 0.45f * peek, spring(1f, if (peek > 0f) 900f else 500f))
        }
        if (peek <= 0f) hide()
    }

    private suspend fun hide() {
        narrow.snapTo(1f)
        rise.snapTo(0f)
        present = false
    }

    private companion object {
        /** 最外面的格子比中间的晚这么多才动。 */
        const val STAGGER = 0.3f

        /** 冲过头多少，见 easeOutBack。 */
        const val OVER = 1.3f
    }
}

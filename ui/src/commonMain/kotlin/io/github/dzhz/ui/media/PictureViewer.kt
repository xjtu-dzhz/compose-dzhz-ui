package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.ProvideColors
import io.github.dzhz.ui.theme.DzhzColors
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.FloatingTool
import io.github.dzhz.ui.controls.FloatingTools
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.overlay.CoverWhile
import io.github.dzhz.ui.overlay.ElementAnchor
import io.github.dzhz.ui.overlay.OverlayLayer
import io.github.dzhz.ui.overlay.rememberOverlayHost
import io.github.dzhz.ui.surface.addContinuousRoundRect
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * 全屏看图：从 [anchor] 给的那张小图长到满屏，关掉缩回原处，一直是同一张。往下拖图跟着手指缩小，松手收回；双指、双击放大，放大以后拖动是看图，不会误关。
 * 多张时左右划着看。一直留在组合里，用 [open] 开关，收起的动画才能演完。
 *
 * @param start 打开时先看第几张
 * @param anchor 第几张小图的位置，小图外面挂 `elementAnchor`；没有就由淡变实
 * @param ratio 第几张的宽高比，知道了才能一路对得上；不知道给 null
 * @param onClosed 收起的动画演完了，这时才能放掉图
 * @param onSave 给了就多一颗保存；[saving] 时原地转圈
 * @param picture 画第几张，把给的修饰符挂上，按完整显示（Fit）来画
 */
@Composable
fun PictureViewer(
    open: Boolean, onDismiss: () -> Unit, description: String, count: Int = 1, start: Int = 0, anchor: (Int) -> ElementAnchor? = { null }, ratio: (Int) -> Float? = { null },
    onSave: ((Int) -> Unit)? = null, saving: Boolean = false, onClosed: () -> Unit = {}, picture: @Composable (Int, Modifier) -> Unit,
) {
    val grown = remember { Animatable(0f) }
    var present by remember { mutableStateOf(open) }
    if (open) present = true
    val calm = LocalReducedEffects.current
    val closed by rememberUpdatedState(onClosed)
    // 底下那条工具还看得见多少；拖着图时它已经收起
    val tools = remember { Animatable(1f) }
    val dragging = remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            dragging.value = false
            tools.snapTo(1f)
            grown.animateTo(1f, if (calm) tween(120) else spring(0.88f, 260f, 0.001f))
        } else if (present) {
            // 工具先消失，图片再往回收；拖着关的不用等
            val fade = launch { tools.animateTo(0f, tween(TOOLS_FADE_MS)) }
            if (!dragging.value) fade.join()
            grown.animateTo(0f, if (calm) tween(120) else spring(1f, 340f, 0.001f))
            present = false
            closed()
        }
    }
    if (!present) return
    // 只认打开那一刻的 [start]：收起时外面往往已经把它清掉了
    val from = remember { start }
    val pager = key(from) { rememberPagerState(from.coerceIn(0, (count - 1).coerceAtLeast(0))) { count } }
    val at = pager.currentPage
    val thumb = anchor(at)
    thumb?.CoverWhile { grown.value > 0.001f }
    val host = rememberOverlayHost()
    val body: @Composable BoxScope.() -> Unit = {
        Viewer(open, grown, tools, dragging, pager, thumb, ratio(at), { host?.originInWindow ?: Offset.Zero }, onDismiss, description, onSave?.let { save -> { save(at) } }, saving, picture)
    }
    if (!OverlayLayer(interactive = open, zIndex = 5f, onBack = onDismiss, content = body)) Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) { Box(Modifier.fillMaxSize(), content = body) }
}

@Composable
private fun BoxScope.Viewer(
    open: Boolean, grown: Animatable<Float, AnimationVector1D>, tools: Animatable<Float, AnimationVector1D>, drag: MutableState<Boolean>, pager: PagerState, thumb: ElementAnchor?, ratio: Float?, origin: () -> Offset,
    onDismiss: () -> Unit, description: String, onSave: (() -> Unit)?, saving: Boolean, picture: @Composable (Int, Modifier) -> Unit,
) {
    val words = LocalUiWords.current
    val scope = rememberCoroutineScope()
    val pulled = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var dragging by drag
    LaunchedEffect(open) { if (!open) pulled.animateTo(Offset.Zero, spring(1f, 340f)) }
    fun drop(height: Float) = (abs(pulled.value.y) / height.coerceAtLeast(1f)).coerceIn(0f, 1f)
    Spacer(Modifier.matchParentSize().drawBehind { drawRect(Color.Black, alpha = grown.value.coerceIn(0f, 1f) * (1f - 1.5f * drop(size.height)).coerceIn(0.1f, 1f)) })
    Box(
        Modifier.matchParentSize().semantics { contentDescription = description }
            .drawWithContent {
                val t = grown.value.coerceIn(0f, 1f)
                val small = thumb?.boundsInWindow?.translate(-origin())
                if (t >= 0.999f || small == null) return@drawWithContent drawContent()
                // 露出来的那一块从小图长到满屏，圆角一路收掉
                fun mix(a: Float, b: Float) = a + (b - a) * t
                val move = pulled.value * t
                val box = Rect(mix(small.left, 0f), mix(small.top, 0f), mix(small.right, size.width), mix(small.bottom, size.height)).translate(move)
                val r = Corners.Menu.toPx() * (1f - t)
                clipPath(Path().apply { addContinuousRoundRect(box, r, r) }) { this@drawWithContent.drawContent() }
            }
            .graphicsLayer {
                val t = grown.value
                val small = thumb?.boundsInWindow?.translate(-origin())
                val shrink = 1f - 0.45f * drop(size.height)
                if (small == null) { alpha = t.coerceIn(0f, 1f); scaleX = (0.92f + 0.08f * t) * shrink; scaleY = scaleX; translationX = pulled.value.x; translationY = pulled.value.y; return@graphicsLayer }
                // 满屏时图有多大；小图是裁满的，按同一张图铺满小框来对
                val shape = ratio ?: (size.width / size.height)
                val wide = minOf(size.width, size.height * shape)
                val tall = wide / shape
                val fit = maxOf(small.width / wide, small.height / tall)
                scaleX = (fit + (1f - fit) * t) * shrink
                scaleY = scaleX
                translationX = (small.center.x - size.width / 2f) * (1f - t) + pulled.value.x
                translationY = (small.center.y - size.height / 2f) * (1f - t) + pulled.value.y
            }
            .pointerInput(open) {
                if (!open) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val speed = VelocityTracker()
                    var taken = false
                    var moved = Offset.Zero
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        // 放大着、翻页、双指都由里面的接，那时这里收到的已经被用掉
                        if (!taken && (change.isConsumed || event.changes.count { it.pressed } > 1)) return@awaitEachGesture
                        moved = change.position - down.position
                        if (!taken && change.pressed) {
                            if (abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) >= abs(moved.y)) return@awaitEachGesture
                            if (abs(moved.y) > viewConfiguration.touchSlop) { taken = true; dragging = true }
                        }
                        if (taken) { speed.addPosition(change.uptimeMillis, change.position); val to = moved; scope.launch { pulled.snapTo(to) }; change.consume() }
                        if (!change.pressed) break
                    }
                    if (!taken) return@awaitEachGesture
                    if (moved.y > size.height * 0.14f || speed.calculateVelocity().y > 900.dp.toPx()) return@awaitEachGesture onDismiss()
                    dragging = false
                    scope.launch { pulled.animateTo(Offset.Zero, spring(0.82f, 340f)) }
                }
            },
    ) {
        HorizontalPager(pager, Modifier.matchParentSize(), userScrollEnabled = pager.pageCount > 1) { page -> ZoomableBox(Modifier.fillMaxSize(), key = page, onTap = onDismiss) { zoom -> picture(page, zoom) } }
    }
    val toolsGone by remember { derivedStateOf { tools.value <= 0f } }
    if (toolsGone) return
    // 底下永远是黑的，工具条固定用深色
    ProvideColors(DzhzColors.Dark) {
        CompositionLocalProvider(LocalIsDarkTheme provides true) {
            FloatingTools(
                listOfNotNull(
                    onSave?.let { FloatingTool(Glyphs.Save, words.save, busy = saving, onClick = it) },
                    FloatingTool(Glyphs.Close, words.close, onClick = onDismiss),
                ),
                Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = tools.value; compositingStrategy = CompositingStrategy.ModulateAlpha }.navigationBarsPadding().padding(bottom = 24.dp), visible = open && !dragging,
            )
        }
    }
}

/** 关闭时工具条淡出要多久，演完图片才动。 */
private const val TOOLS_FADE_MS = 90

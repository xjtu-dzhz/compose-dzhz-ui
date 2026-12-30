package io.github.dzhz.ui.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.input.onWheelZoom
import io.github.dzhz.ui.page.ownsHorizontalDrag
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * 双指缩放、旋转，变换后可单指拖动。双击放大或复位，指针模式还支持 Ctrl + 滚轮。
 * 左上角缩略图保持原方向，标出当前视口，停手两秒后淡出，点它恢复全貌。
 *
 * [modifier] 需限定画布尺寸。初始等比居中显示 [contentSize]，换 [key] 或尺寸时复位。
 * [maxZoom] 相对于初始比例。[draw] 和可选的简化版 [drawOverview] 均在原图坐标下绘制，
 * DrawScope.size 等于 [contentSize]。[onTap] 只接收落在图内的原图坐标。
 * [resetLabel] 是缩略图的无障碍描述。
 */
@Composable
fun OverviewCanvas(
    contentSize: Size,
    modifier: Modifier = Modifier,
    key: Any? = Unit,
    maxZoom: Float = 6f,
    resetLabel: String = LocalUiWords.current.resetOverview,
    onTap: ((Offset) -> Unit)? = null,
    drawOverview: (DrawScope.() -> Unit)? = null,
    draw: DrawScope.() -> Unit,
) {
    require(contentSize.width.isFinite() && contentSize.height.isFinite() && !contentSize.isEmpty())
    require(maxZoom.isFinite() && maxZoom >= 1f)
    var viewport by remember { mutableStateOf(Size.Zero) }
    val home = remember(contentSize, viewport) { OverviewTransform(contentSize, viewport) }
    var view by remember(key, home, maxZoom) { mutableStateOf(home) }
    var dragging by remember(key, home, maxZoom) { mutableStateOf(false) }
    var wheelCount by remember(key, home, maxZoom) { mutableIntStateOf(0) }
    var visible by remember(key, home, maxZoom) { mutableStateOf(false) }
    val latestTap by rememberUpdatedState(onTap)
    LaunchedEffect(key, home, maxZoom) {
        // 变换只触发重绘，避免每帧重组整个画布。
        snapshotFlow { Triple(view, dragging, wheelCount) }.collectLatest { (current, held, _) ->
            visible = !current.isHome
            if (!current.isHome && !held) {
                delay(2_000)
                visible = false
            }
        }
    }
    Box(modifier.fillMaxSize().clipToBounds().onSizeChanged { viewport = it.toSize() }) {
        if (viewport.isEmpty()) return@Box
        Canvas(
            Modifier.fillMaxSize().ownsHorizontalDrag()
                .onWheelZoom { center, factor ->
                    if (factor != 1f && factor > 0f && factor.isFinite()) {
                        view = view.move(center, factor, maxZoom)
                        // 到达缩放上限后视图不再变化，继续滚动仍应重新计时。
                        wheelCount++
                    }
                }
                .pointerInput(key, home, maxZoom) {
                    // 等待双击的间隙可能发生滚轮缩放，单击仍按按下时看到的画面命中。
                    var pressedView = view
                    detectTapGestures(
                        onPress = { pressedView = view },
                        onDoubleTap = { view = if (view.isHome) home.move(it, 2.5f, maxZoom) else home },
                        onTap = {
                            val point = pressedView.toContent(it)
                            if (point.x in 0f..contentSize.width && point.y in 0f..contentSize.height) {
                                latestTap?.invoke(point)
                            }
                        },
                    )
                }
                .pointerInput(key, home, maxZoom) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var zoomed = 1f
                        var rotated = 0f
                        var panned = Offset.Zero
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.any { it.isConsumed } || event.changes.none { it.pressed }) break
                                // 全貌时保留外层的单指滚动。
                                val multi = event.changes.count { it.pressed } >= 2
                                if (view.isHome && !multi) continue
                                val zoom = event.calculateZoom()
                                val rotation = event.calculateRotation()
                                val pan = event.calculatePan()
                                if (!dragging) {
                                    zoomed *= zoom
                                    rotated += rotation
                                    panned += pan
                                    val radius = event.calculateCentroidSize(useCurrent = false)
                                    val motion = maxOf(abs(zoomed - 1f) * radius, abs(rotated.radians()) * radius, panned.getDistance())
                                    if (motion <= viewConfiguration.touchSlop) {
                                        // 一指移动可能先越过列表的滚动阈值，两指中心和指距尚未越过。保留双指手势。
                                        if (multi) event.changes.forEach { it.consume() }
                                        continue
                                    }
                                    dragging = true
                                }
                                val focus = event.calculateCentroid(useCurrent = false)
                                if (focus != Offset.Unspecified) view = view.move(focus, zoom, maxZoom, rotation, pan)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } finally {
                            dragging = false
                        }
                    }
                },
        ) { drawLayer(view, draw) }
        val colors = DzhzTheme.colors
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(AbsoluteAlignment.TopLeft).padding(10.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val shape = RoundedCornerShape(10.dp)
            val height = (120f * contentSize.height / contentSize.width).coerceIn(64f, 150f)
            Canvas(
                Modifier.size(120.dp, height.dp).clip(shape).background(colors.card)
                    .border(1.dp, colors.outline, shape)
                    .semantics { contentDescription = resetLabel }
                    .clickable { view = home },
            ) {
                if (size.isEmpty()) return@Canvas
                val mini = OverviewTransform(contentSize, size)
                drawLayer(mini, drawOverview ?: draw)
                val current = view
                fun corner(x: Float, y: Float) = mini.toScreen(current.toContent(Offset(x, y)))
                val path = Path().apply {
                    val first = corner(0f, 0f)
                    moveTo(first.x, first.y)
                    for (point in listOf(corner(viewport.width, 0f), corner(viewport.width, viewport.height), corner(0f, viewport.height))) {
                        lineTo(point.x, point.y)
                    }
                    close()
                }
                val start = mini.toScreen(Offset.Zero)
                clipRect(start.x, start.y, size.width - start.x, size.height - start.y) {
                    drawPath(path, colors.accent.copy(alpha = 0.14f))
                    drawPath(path, colors.accent, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
    }
}

private fun DrawScope.drawLayer(view: OverviewTransform, paint: DrawScope.() -> Unit) {
    withTransform({
        translate(view.viewport.width / 2f, view.viewport.height / 2f)
        rotate(view.rotation, Offset.Zero)
        scale(view.scale, view.scale, Offset.Zero)
        translate(-view.focus.x, -view.focus.y)
        inset(0f, 0f, view.viewport.width - view.content.width, view.viewport.height - view.content.height)
        clipRect()
    }) { paint() }
}

private fun Float.radians() = this * (PI.toFloat() / 180f)

private fun Offset.rotated(degrees: Float): Offset {
    val c = cos(degrees.radians())
    val s = sin(degrees.radians())
    return Offset(x * c - y * s, x * s + y * c)
}

/** [focus] 是视口中心对应的原图点。绘制、点按和缩略图都使用这对正逆变换。 */
internal data class OverviewTransform(
    val content: Size,
    val viewport: Size,
    val zoom: Float = 1f,
    val rotation: Float = 0f,
    val focus: Offset = content.center,
) {
    val isHome get() = zoom == 1f && rotation == 0f
    val scale = minOf(viewport.width / content.width, viewport.height / content.height) * zoom

    fun toContent(point: Offset) = focus + (point - viewport.center).rotated(-rotation) / scale
    fun toScreen(point: Offset) = viewport.center + (point - focus).rotated(rotation) * scale

    fun move(center: Offset, factor: Float, maxZoom: Float, degrees: Float = 0f, pan: Offset = Offset.Zero): OverviewTransform {
        val next = copy(zoom = (zoom * factor).coerceIn(1f, maxZoom), rotation = (rotation + degrees) % 360f)
        if (next.isHome) return OverviewTransform(content, viewport)
        val target = toContent(center) - (center + pan - viewport.center).rotated(-next.rotation) / next.scale
        // 将随图旋转的矩形等比缩至视口内，用其半边长限制平移，确保各个图角都可达。
        val c = abs(cos(next.rotation.radians()))
        val s = abs(sin(next.rotation.radians()))
        val width = viewport.width * c + viewport.height * s
        val height = viewport.height * c + viewport.width * s
        val ratio = minOf(viewport.width / (width * c + height * s), viewport.height / (width * s + height * c))
        fun clamp(value: Float, length: Float, extent: Float): Float {
            val margin = minOf(length / 2f, extent * ratio / (2f * next.scale))
            return value.coerceIn(margin, length - margin)
        }
        return next.copy(focus = Offset(
            clamp(target.x, content.width, width),
            clamp(target.y, content.height, height),
        ))
    }
}

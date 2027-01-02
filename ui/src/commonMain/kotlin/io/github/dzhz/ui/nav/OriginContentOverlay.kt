package io.github.dzhz.ui.nav

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import io.github.dzhz.ui.motion.LocalTransitionFrameRate
import io.github.dzhz.ui.motion.TransitionFrames
import io.github.dzhz.ui.motion.windowMotionScale
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.surface.RoundRectIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.motion.smooth
import io.github.dzhz.ui.overlay.ElementSurface
import io.github.dzhz.ui.overlay.ElementTransform
import io.github.dzhz.ui.overlay.SurfaceFrame
import kotlin.math.roundToInt

/** 一次卡片展开/返回会话复用的固定 `origin.size` 静态替身图层，避免转场期逐帧重测与重绘玻璃。 */
internal class OriginFaceCache(val layer: GraphicsLayer) {
    var origin: ExpandOrigins.Origin? = null
        private set
    var size: IntSize = IntSize.Zero
        private set

    fun isReadyFor(target: ExpandOrigins.Origin, targetSize: IntSize): Boolean =
        origin === target && size == targetSize && targetSize.width > 0 && targetSize.height > 0

    fun markReady(target: ExpandOrigins.Origin, targetSize: IntSize) {
        origin = target
        size = targetSize
    }

    fun clear() {
        origin = null
        size = IntSize.Zero
    }
}

/** 源卡片与目的页共用形变窗口；位置、裁剪、透明度只在绘制阶段更新。 */
@Composable
fun OriginContentOverlay(
    screenCornerPx: Float,
    windowColor: Color,
) = OriginContentOverlay(screenCornerPx, windowColor, faceCache = null)

@Composable
internal fun OriginContentOverlay(
    screenCornerPx: Float,
    windowColor: Color,
    faceCache: OriginFaceCache?,
) {
    val transition = ExpandOrigins.contentTransition.value ?: return
    // 换手放在帧开头（帧回调里，绘制之前）：导航库在绘制阶段报的结束只记了一笔，这里下一帧才切 ending，
    // 原卡「放出来」和叠加层「不画」在同一帧的绘制里同时生效，中间没有空帧。之后再盖两帧才撤
    val scale = rememberUpdatedState(windowMotionScale())
    val report = LocalTransitionFrameRate.current
    LaunchedEffect(transition.motion, report) {
        // 展开中途换向会换一份 ContentTransition，但仍是同一根弹簧。沿用帧循环，避免重新等首帧。
        var live: ExpandOrigins.ContentTransition
        // 第一帧只组合、摆位不画，下一帧开头才和原卡换手（见 ContentTransition.overlayReady）
        var tail = 0
        val frames = report?.let { TransitionFrames(it) }
        try {
            // 按键返回没有触摸提频。叠加层开始组合时就为下一帧申请，不能等那一帧到了才报。
            if (frames != null && scale.value > 0f) {
                val active = ExpandOrigins.contentTransition.value
                if (active != null && active.motion === transition.motion && !active.overlayReady &&
                    !active.held && !active.ending && !active.endRequested
                ) frames.start()
            }
            while (true) {
                // 在帧回调里推进。只取时间戳再等协程恢复，绘制可能已经用上一帧的窗口画完了。
                live = androidx.compose.runtime.withFrameNanos { now ->
                    ExpandOrigins.noteFrameNanos(now)
                    if (ExpandOrigins.cancelPendingIfPopped()) return@withFrameNanos null
                    val active = ExpandOrigins.contentTransition.value?.takeIf { it.motion === transition.motion }
                        ?: return@withFrameNanos null
                    active.overlayReady = true
                    frames?.frame(now, scale.value > 0f && (active.moving || (!active.held && active.framesSinceReport == 0)))
                    active.advance(now, scale.value)
                    active
                } ?: return@LaunchedEffect
                if (live.lost) break
                // 导航库不报转场结束，收尾动画每帧都会上报：连着几帧没人报，就是没人会来收尾的残留。
                // 手势按着不动时没人上报是正常的，但久到离谱也照样收掉，不让卡面一直盖在页面上
                val idle = ++live.framesSinceReport > STALE_FRAMES
                val over = live.endRequested ||
                    (idle && (!live.held || live.framesSinceReport > HELD_STALE_FRAMES))
                // 返回要等卡面停稳再和原卡换手，最多等 [TAIL_FRAMES] 帧
                if (over && (!live.popping || (!live.moving && !live.restoringPage) || ++tail > TAIL_FRAMES)) break
            }
        } finally {
            frames?.clear()
        }
        live.ending = true
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        ExpandOrigins.finishContent(live)
    }
    val origin = transition.origin
    val snapshot = origin.snapshot ?: return
    val headerHeight = origin.source?.headerHeight
    if (ButtonZoom.isCircle(origin)) {
        ButtonMorph(transition, origin.surface ?: remember(origin) { RecordedSurface(snapshot) }, screenCornerPx, windowColor)
        return
    }
    // 布局、裁剪和底色共用可见性。透明后不再订阅每一帧的矩形，反向时同帧恢复。
    val faceVisible = remember(transition, headerHeight) {
        derivedStateOf {
            val cover = if (headerHeight != null) CardZoom.headerAlpha(transition.grown)
            else transition.coverAlpha(CardZoom.veilAlpha(transition.grown, transition.popping))
            // 原卡已经完全接手后，弹簧还要走完回弹。只让真卡跟随，不再测量透明的替身。
            // 帧初还没拿到落点时先正常摆放，不在测量期间读取根坐标。
            cover > 0f && (!transition.returningToCard || origin.landing == null || transition.standIn > 0f)
        }
    }
    val fastFace = headerHeight == null && !origin.recorded && ExpandOrigins.keepStaticUntilEnding(transition)
    val boxSizeModifier = if (fastFace) {
        Modifier.layout { measurable, _ ->
            if (!faceVisible.value) return@layout layout(0, 0) {}
            val window = transition.window
            val w = window.width.roundToInt().coerceAtLeast(1)
            val h = window.height.roundToInt().coerceAtLeast(1)
            val placeable = measurable.measure(Constraints.fixed(w, h))
            layout(w, h) { placeable.place(0, 0) }
        }
    } else {
        Modifier.fillMaxSize()
    }
    Box(
        boxSizeModifier.graphicsLayer {
            // 刚点开就返回时，旧的展开图层可能比换向晚一帧重组。原卡已接手就不再盖上去。
            val active = ExpandOrigins.contentTransition.value
            val handedOff = active != null && active !== transition && active.motion === transition.motion &&
                active.landingFace && active.standIn <= 0f
            if (!faceVisible.value || handedOff) {
                alpha = 0f
                return@graphicsLayer
            }
            val window = transition.window
            val grown = transition.grown
            translationX = window.left
            translationY = window.top
            shape = RoundRectIn(Rect(0f, 0f, window.width, window.height), lerp(origin.cornerPx, screenCornerPx, grown))
            clip = true
            // 整个卡面先合成再淡出，文字、玻璃高光与底色不会各自叠加变深。
            // 贴近原位时不淡出：原卡整段藏着，转场结束那一帧一次换手，不和原卡叠在一起。
            // 结束后叠加层还留两帧（防空帧），这两帧必须不画：原卡已经放出来了，两张半透明玻璃卡叠着会亮一下。
            // 「藏叠加层」和「放原卡」都在绘制阶段读同一个 ending，同一帧生效
            // 返回接近原位时真卡片接手，替身在它上面淡掉（见 ExpandOrigins.follow）
            val cover = when {
                transition.ending || !transition.overlayReady -> 0f
                headerHeight != null -> CardZoom.headerAlpha(grown)
                else -> transition.coverAlpha(CardZoom.veilAlpha(grown, transition.popping))
            }
            // 卡面完全透明时不必把原卡的坐标换算到根布局。
            alpha = if (cover > 0f) cover * transition.standIn else 0f
        }
            // 窗口比卡片长得快：多出来的部分用页面底色填上。
            // 回到原位附近时底色退掉，只剩卡面本身的材质，和原处的玻璃卡对得上
            .drawBehind {
                if (!faceVisible.value) return@drawBehind
                val grown = transition.grown
                var fill = CardZoom.fillAlpha(grown, transition.popping)
                if (origin.recorded) fill = maxOf(fill, smooth((transition.window.height / origin.size.height.coerceAtLeast(1f) - 1f) / 0.05f))
                val base = if (origin.recorded && origin.fill.isSpecified) lerp(origin.fill, windowColor, smooth(grown / 0.5f)) else windowColor
                if (fill > 0f) drawRect(base.copy(alpha = base.alpha * fill))
            }
            // 点开那一刻的按压压暗接着画，开头一小段里退掉
            .drawWithContent {
                drawContent()
                if (origin.pressDim > 0f && !transition.popping && faceVisible.value) {
                    val dim = origin.pressDim * CardZoom.pressLeft(transition.grown)
                    if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
                }
            },
    ) {
        if (headerHeight != null) {
            // 透明后保留组合，停掉窗口逐帧驱动的测量。反向时按同一帧的透明度恢复布局。
            // 与详情页共用左上角和缩放。交接时两边用同样的像素尺寸排版，避免文字跳动。
            snapshot(
                Modifier.layout { measurable, constraints ->
                    if (!faceVisible.value) return@layout layout(constraints.minWidth, constraints.minHeight) {}
                    val window = transition.window
                    val progress = CardZoom.headerProgress(transition.grown)
                    val scale = lerp(1f, CardZoom.pageScale(window, transition.full), progress)
                    val width = (window.width / scale).roundToInt().coerceAtLeast(1)
                    val height = lerp(window.height / scale, headerHeight.toPx(), progress).roundToInt().coerceAtLeast(1)
                    val cover = measurable.measure(Constraints.fixed(width, height))
                    layout(width, height) {
                        cover.placeWithLayer(0, 0) {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = scale
                            scaleY = scale
                        }
                    }
                },
            )
            return@Box
        }
        if (origin.recorded) {
            RecordedPicture(transition, snapshot)
            return@Box
        }
        if (fastFace) {
            val fallbackLayer = rememberGraphicsLayer()
            val cache = faceCache ?: remember(transition) { OriginFaceCache(fallbackLayer) }
            val originW = origin.size.width.roundToInt().coerceAtLeast(1)
            val originH = origin.size.height.roundToInt().coerceAtLeast(1)
            val originIntSize = IntSize(originW, originH)
            val reuseBaked = remember(transition, cache, originIntSize) { cache.isReadyFor(origin, originIntSize) }
            if (reuseBaked) {
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        val sx = size.width / originW.toFloat()
                        val sy = size.height / originH.toFloat()
                        withTransform({ scale(sx, sy, Offset.Zero) }) { drawLayer(cache.layer) }
                    },
                )
            } else {
                Box(
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(Constraints.fixed(originW, originH))
                        val sx = constraints.maxWidth.toFloat() / originW.toFloat()
                        val sy = constraints.maxHeight.toFloat() / originH.toFloat()
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeWithLayer(0, 0) {
                                transformOrigin = TransformOrigin(0f, 0f)
                                scaleX = sx
                                scaleY = sy
                            }
                        }
                    }.drawWithContent {
                        if (!cache.isReadyFor(origin, originIntSize)) {
                            cache.layer.setRectOutline(Offset.Zero, originIntSize.toSize())
                            cache.layer.clip = false
                            cache.layer.record(size = originIntSize) {
                                val recording = drawContext.canvas
                                this@drawWithContent.draw(this@drawWithContent, layoutDirection, recording, originIntSize.toSize()) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            cache.markReady(origin, originIntSize)
                        }
                        drawLayer(cache.layer)
                    },
                ) { snapshot(Modifier.fillMaxSize()) }
            }
            return@Box
        }
        // 卡面铺满窗口但不拉伸：内容等比放大一部分，其余由卡面自己按更大的尺寸排版，
        // 材质、边缘顺着延出去，内容不变形
        // 完全透明后不再按窗口逐帧测量卡面。反向时恢复测量，保留原组合。
        Box(
            Modifier.layout { measurable, constraints ->
                if (!faceVisible.value) return@layout layout(constraints.minWidth, constraints.minHeight) {}
                val window = transition.window
                // 底页后退时也在缩小，不能把这层缩放再反算到卡面文字上。
                val from = origin.size
                val tight = minOf(
                    window.width / from.width.coerceAtLeast(1f),
                    window.height / from.height.coerceAtLeast(1f),
                ).coerceAtLeast(0.01f)
                // 放大和延边各担一部分：全靠放大，图标和字会放大好几倍叠在页面上
                val scale = CardZoom.faceScale(tight)
                // 原卡跟随时宽高分别缩放。交接前逐步对齐，避免两层文字、水印各在不同位置。
                val align = transition.faceAlignment
                val sx = lerp(scale, window.width / from.width.coerceAtLeast(1f), align)
                val sy = lerp(scale, window.height / from.height.coerceAtLeast(1f), align)
                // 卡面圆角随缩放变大，四边外扩到窗口圆角之外，角上由窗口来裁。
                val windowCorner = lerp(origin.cornerPx, screenCornerPx, transition.grown)
                val bleed = (origin.cornerPx * scale - windowCorner).coerceAtLeast(0f) * CORNER_BLEED * (1f - align)
                val width = ((window.width + bleed * 2f) / sx).roundToInt().coerceAtLeast(1)
                val height = ((window.height + bleed * 2f) / sy).roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) {
                    placeable.placeWithLayer(0, 0) {
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = sx
                        scaleY = sy
                        translationX = -bleed
                        translationY = -bleed
                    }
                }
            },
        ) { snapshot(Modifier.fillMaxSize()) }
    }
}

/** 录下的那张画面：不跟着窗口拉长，保持原来的大小贴着上沿，糊着化开。 */
@Composable
private fun RecordedPicture(transition: ExpandOrigins.ContentTransition, picture: @Composable (Modifier) -> Unit) {
    val own = remember(transition) { transition.origin.size }
    val density = LocalDensity.current
    Box(
        Modifier.size(with(density) { own.width.toDp() }, with(density) { own.height.toDp() }).graphicsLayer {
            val window = transition.window
            val (kx, ky) = CardZoom.pictureScale(Size(window.width, window.height), own)
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = kx
            scaleY = ky
            translationX = (window.width - own.width * kx) / 2f
            val left = CardZoom.pictureAlpha(transition.grown)
            alpha = left
            val blur = ButtonZoom.MorphBlur.toPx() * (1f - left)
            renderEffect = if (blur > 0.5f && left > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
            outsets = IconOutsets
        },
    ) { picture(Modifier.fillMaxSize()) }
}

/**
 * 圆钮长成页面：从头到尾只有按钮自己的那块玻璃，窗口（[ButtonZoom.draw]）多大它多大，边和光泽一直在。
 * 变的是它背后垫的东西：贴近按钮时透出后面的画面，长开就垫实；图标停在正中、越来越糊地化开，
 * 页面内容在里面由糊变清浮出来，这时玻璃才退。返回倒着走，最后剩下的就是那颗按钮。
 */
@Composable
private fun ButtonMorph(
    transition: ExpandOrigins.ContentTransition, surface: ElementSurface, screenCornerPx: Float, pageColor: Color,
) {
    val origin = transition.origin
    val size = remember(origin) { origin.size }
    val density = LocalDensity.current
    /** 按钮的按压、跟手只在按钮那一端起作用，长开就没了。 */
    fun held(): ElementTransform {
        val near = 1f - ButtonZoom.backing(transition.grown)
        val now = surface.transform()
        return if (near >= 1f) now
        else ElementTransform(now.translation * near, 1f + (now.scaleX - 1f) * near, 1f + (now.scaleY - 1f) * near)
    }
    Box(
        // 转场结束、真按钮放出来的那一帧起不画；返回接近原位时真按钮接手，这里在它上面淡掉（见 ExpandOrigins.follow）
        Modifier.fillMaxSize().graphicsLayer { alpha = if (transition.ending || !transition.overlayReady) 0f else transition.standIn },
    ) {
        surface.Surface(size) {
            val grown = transition.grown
            val alpha = ButtonZoom.coverAlpha(grown)
            if (alpha <= 0f) return@Surface null
            val window = transition.window
            val now = held()
            val w = window.width * now.scaleX
            val h = window.height * now.scaleY
            SurfaceFrame(
                Rect(window.center + now.translation - Offset(w / 2f, h / 2f), Size(w, h)), alpha,
                corner = lerp(minOf(w, h) / 2f, screenCornerPx, grown).coerceAtMost(minOf(w, h) / 2f),
                backing = pageColor.copy(alpha = ButtonZoom.backing(grown)),
            )
        }
        Box(
            Modifier.size(with(density) { size.width.toDp() }, with(density) { size.height.toDp() }).graphicsLayer {
                val left = ButtonZoom.iconAlpha(transition.grown)
                val now = held()
                val at = transition.window.center + now.translation
                translationX = at.x - size.width / 2f
                translationY = at.y - size.height / 2f
                scaleX = now.scaleX
                scaleY = now.scaleY
                alpha = left
                val blur = ButtonZoom.MorphBlur.toPx() * (1f - left)
                renderEffect = if (blur > 0.5f && left > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
                // 糊开的部分比图标大，不留余量会被切成方的
                outsets = IconOutsets
            },
            contentAlignment = Alignment.Center,
        ) { surface.content() }
    }
}

private val IconOutsets = LayerOutsets(all = ButtonZoom.MorphBlur * 2)

/** 元素没有交出自己的表面：退回它此刻录下的画面，铺在窗口里，长开时换成实底。 */
private class RecordedSurface(private val picture: @Composable (Modifier) -> Unit) : ElementSurface {
    override val transform: () -> ElementTransform = { ElementTransform.Identity }
    override val content: @Composable () -> Unit = {}

    @Composable
    override fun Surface(size: Size, frame: () -> SurfaceFrame?) {
        val density = LocalDensity.current
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = frame()?.alpha ?: 0f }.drawBehind {
            val now = frame() ?: return@drawBehind
            drawRoundRect(now.backing, now.rect.topLeft, now.rect.size, CornerRadius(now.corner ?: 0f))
        }) {
            Box(
                Modifier.size(with(density) { size.width.toDp() }, with(density) { size.height.toDp() }).graphicsLayer {
                    val now = frame()
                    alpha = if (now == null) 0f else 1f - now.backing.alpha
                    if (now == null || size.width <= 0f || size.height <= 0f) return@graphicsLayer
                    transformOrigin = TransformOrigin(0f, 0f)
                    translationX = now.rect.left
                    translationY = now.rect.top
                    scaleX = now.rect.width / size.width
                    scaleY = now.rect.height / size.height
                },
            ) { picture(Modifier.fillMaxSize()) }
        }
    }
}

/** 大圆角要外扩多少才盖住小圆角：两者半径之差的 1 − 1/√2。 */
private const val CORNER_BLEED = 0.2929f

/** 连着这么多帧没人上报进度就当残留：正常转场每帧都报，留几帧余量给卡顿。 */
private const val STALE_FRAMES = 4

/** 手势按着时最多容忍这么多帧没人上报。 */
private const val HELD_STALE_FRAMES = 240

/** 返回落位后最多再等这么多帧让回弹停稳。 */
private const val TAIL_FRAMES = 90

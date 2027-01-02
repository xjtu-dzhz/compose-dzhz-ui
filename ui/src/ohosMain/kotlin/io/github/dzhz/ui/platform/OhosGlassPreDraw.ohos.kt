@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ChoreographerManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalOhosComposeControllerId
import androidx.compose.ui.platform.LocalOhosSkiaDirectContext
import androidx.compose.ui.platform.LocalOhosSkiaDirectContextGeneration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.dzhz.ui.glass.base.BOARD_PRE_DRAW_BYTES
import io.github.dzhz.ui.glass.base.BoardPreDrawObserver
import io.github.dzhz.ui.glass.base.BoardPreDrawPatch
import io.github.dzhz.ui.glass.base.BoardPreDrawPatchKind
import io.github.dzhz.ui.glass.base.BoardPreDrawPlan
import io.github.dzhz.ui.glass.base.BoardPreDrawSample
import io.github.dzhz.ui.glass.base.LocalBoardPreDrawObserver
import io.github.dzhz.ui.glass.base.LocalPreparationBudget
import io.github.dzhz.ui.glass.base.PreDrawSettleTracker
import io.github.dzhz.ui.glass.base.PreparationBudget
import io.github.dzhz.ui.glass.base.QuietPreDraw
import io.github.dzhz.ui.glass.base.computeBoardPreDrawPatches
import io.github.dzhz.ui.nav.ExpandOrigins
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.skia.DirectContext
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.Paint
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import org.jetbrains.skia.impl.use
import org.jetbrains.skiko.currentNanoTime
import platform.egl.EGL_DRAW
import platform.egl.eglGetCurrentContext
import platform.egl.eglGetCurrentDisplay
import platform.egl.eglGetCurrentSurface

/**
 * 看板首页小区域 GPU 预绘的可独立开关入口。
 *
 * 放在 ProvideOhosWindow 内，把传入的修饰符挂在窗口根节点上。
 * - `off`（默认）：严格零开销透传，不登记观察器、不订阅帧、不创建资源。
 * - `single`：64×48 单裁片预绘（正文区域轻缩放）。
 * - `minimal4`：64×48 四项最小指令集（正文、抗锯齿矩形、非对称圆角、纯色垫底）。
 * - `minimal6`：在 `minimal4` 基础上补齐 `BlurBehind` 与 `PageTransform` 两条滤镜管线。
 * - `minimal8`：在 `minimal6` 基础上补齐详情页 `AlphaFadeLayer`（圆角半透明离屏层）与 `ChartCurve`（曲线渐变填充与描边）。
 *
 * 鸿蒙 CPF 仅在帧绘制回调内持有绑定的 EGL 上下文，因此预绘严格在 `drawWithContent` 同步执行
 * （每帧最多提交 1 个裁片，不调用 `eglMakeCurrent` 或 `glFinish`）。
 */
@Composable
fun WithOhosGlassPreDraw(
    mode: String = "off",
    report: (String) -> Unit = {},
    holdUnderCover: () -> Boolean = { false },
    onSettled: () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val normalized = when (mode) {
        "off", "false", "" -> "off"
        "single", "true" -> "single"
        "minimal4" -> "minimal4"
        "minimal6" -> "minimal6"
        "minimal8" -> "minimal8"
        else -> error("Unknown boardPreDraw mode: $mode")
    }
    if (normalized == "off") {
        onSettled()
        content(Modifier)
        return
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val controller = LocalOhosComposeControllerId.current
    val context = LocalOhosSkiaDirectContext.current
    val generation = LocalOhosSkiaDirectContextGeneration.current
    val density = LocalDensity.current.density
    val rate = rememberUpdatedState(LocalDisplayRefreshRate.current)
    val latestGeneration = rememberUpdatedState(generation)
    val latestDensity = rememberUpdatedState(density)
    val latestReport = rememberUpdatedState(report)
    val latestHoldUnderCover = rememberUpdatedState(holdUnderCover)
    val latestOnSettled = rememberUpdatedState(onSettled)
    val settleTracker = remember { PreDrawSettleTracker { latestOnSettled.value() } }
    val low = LocalMemoryPressure.current
    val budget = LocalPreparationBudget.current
    // 仅在 drawWithContent 绘制阶段读取，触发绘制失效而不触发外层重组。
    var preDrawTick by remember { mutableIntStateOf(0) }
    val sources = remember { mutableStateListOf<BoardPreDrawSample>() }
    val observer = remember {
        BoardPreDrawObserver { sample ->
            sources.add(sample)
            return@BoardPreDrawObserver { sources.remove(sample) }
        }
    }
    val runner = remember(controller, context, generation, density, lifecycle, normalized, budget) {
        BoardPreDrawRunner(
            mode = normalized,
            density = density,
            plan = BoardPreDrawPlan(generation, density, normalized),
            budget = budget,
            canDraw = {
                lifecycle.currentState == Lifecycle.State.RESUMED && !skiaLowMemory &&
                    ExpandOrigins.contentTransition.value == null && !ExpandOrigins.coveredFromOrigin.value
            },
            pickSource = { sources.firstOrNull { it.idle() && it.backdrop()?.recordedLayer() != null } },
        )
    }
    DisposableEffect(Unit) {
        onDispose { settleTracker.onLeaveComposition() }
    }
    DisposableEffect(runner) {
        onDispose { runner.stop("dispose") }
    }
    LaunchedEffect(runner, low) {
        val validDensity = density > 0f && density.isFinite()
        if (low || !validDensity) {
            runner.stop(if (low) "low-memory" else "invalid-density")
            latestReport.value("skip mode=$normalized context=${context != null} low=$low density=$density generation=$generation")
            settleTracker.onEnvironment(context != null, low, validDensity)
            return@LaunchedEffect
        }
        if (context == null) {
            // 首帧组合时 Skia DirectContext 尚未创建，不提前 settle；由 Main.ohos.kt 的硬上限兜底。
            runner.stop("no-context")
            latestReport.value("skip mode=$normalized context=false low=false generation=$generation")
            return@LaunchedEffect
        }
        runner.firstDraw.await()
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            withTimeoutOrNull(3_000) {
                while (runner.hasMore() && !context.isClosed) {
                    if (latestHoldUnderCover.value()) {
                        // 冷启遮罩期间逐帧驱动一次 drawWithContent 提交 1 个裁片，触摸或超时即止。
                        withFrameNanos { preDrawTick++ }
                    } else {
                        delay(24)
                        if (runner.hasMore() && !context.isClosed) {
                            withFrameNanos { preDrawTick++ }
                        }
                    }
                }
            }
            settleTracker.onBatchEnded(
                stopped = runner.isStopped(),
                hasMore = runner.hasMore(),
                contextClosed = context.isClosed,
                underCover = latestHoldUnderCover.value(),
            )
        }
    }
    val modifier = Modifier.pointerInput(runner) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                // 只旁听、不消费；用户按下或滚动时立即取消并让出渲染资源。
                if (event.type == PointerEventType.Press || event.type == PointerEventType.Scroll) {
                    budget?.onUserInput()
                    runner.stop("input")
                    settleTracker.onUserInput()
                }
            }
        }
    }.drawWithContent {
        // 订阅绘制驱动脉冲，不触发组合阶段重跑。
        preDrawTick
        drawContent()
        if (context != null && !low && size.width > 0f && size.height > 0f) {
            runner.onFrameDrawn(
                context = context,
                currentGeneration = latestGeneration.value,
                currentDensity = latestDensity.value,
                refreshRate = rate.value,
                underCover = latestHoldUnderCover.value(),
                onBatchEnded = { stopped, hasMore, closed, cover ->
                    settleTracker.onBatchEnded(stopped, hasMore, closed, cover)
                },
                log = { latestReport.value("mode=$normalized generation=$generation density=$density $it") },
            )
        }
    }
    CompositionLocalProvider(LocalBoardPreDrawObserver provides observer) { content(modifier) }
}

private class BoardPreDrawRunner(
    private val mode: String,
    private val density: Float,
    private val plan: BoardPreDrawPlan,
    private val budget: PreparationBudget?,
    private val canDraw: () -> Boolean,
    private val pickSource: () -> BoardPreDrawSample?,
) {
    val firstDraw = CompletableDeferred<Unit>()
    private val quiet = QuietPreDraw()
    private var stopped = false

    fun hasMore(): Boolean = !stopped && plan.hasMore()

    fun isStopped(): Boolean = stopped

    fun stop(reason: String) {
        stopped = true
        plan.interrupt(reason)
    }

    /**
     * 在 drawWithContent 的 drawContent() 之后同步执行（当前线程持有绑定的 EGL 上下文）。
     * 每帧最多提交 1 个裁片，绝不调用 eglMakeCurrent 或 glFinish。
     */
    fun onFrameDrawn(
        context: DirectContext,
        currentGeneration: Int,
        currentDensity: Float,
        refreshRate: Float,
        underCover: Boolean,
        onBatchEnded: (stopped: Boolean, hasMore: Boolean, contextClosed: Boolean, underCover: Boolean) -> Unit,
        log: (String) -> Unit,
    ) {
        val frameNs = ChoreographerManager.getCurFrameTimeNs()
        val nowNs = currentNanoTime()
        quiet.onDraw(frameNs, nowNs)
        if (!firstDraw.isCompleted) firstDraw.complete(Unit)

        if (stopped || context.isClosed || !plan.hasMore()) {
            onBatchEnded(stopped, plan.hasMore(), context.isClosed, underCover)
            return
        }
        if (eglGetCurrentDisplay() == null || eglGetCurrentContext() == null || eglGetCurrentSurface(EGL_DRAW) == null) {
            return
        }
        if (!canDraw()) return

        val sample = pickSource() ?: return
        val layer = sample.backdrop()?.recordedLayer() ?: return
        if (layer.isReleased) return

        // 首页已揭开后的空闲预绘仍遵循安静帧门槛；冷启遮罩期间直接逐帧提交。
        if (!underCover && !quiet.eligible(false, frameNs, nowNs, refreshRate)) return

        val patches = computeBoardPreDrawPatches(
            mode = mode,
            sourceWidth = layer.size.width,
            sourceHeight = layer.size.height,
            cardBounds = sample.cardBounds(),
            cornerPx = sample.cornerPx(),
        )
        val step = plan.beginStep(currentGeneration, currentDensity) ?: run {
            if (!plan.hasMore()) onBatchEnded(stopped, false, context.isClosed, underCover)
            return
        }
        val patch = patches.getOrNull(step)
        if (patch == null) {
            plan.finishStep(finished = false, submitNs = 0L)
            onBatchEnded(stopped, plan.hasMore(), context.isClosed, underCover)
            return
        }
        val permit = budget?.request(PreparationBudget.Part.Home, BOARD_PRE_DRAW_BYTES)
        if (budget != null && permit == null) {
            plan.cancelStep()
            log("step=$step kind=${patch.kind} cover=$underCover result=occupied")
            return
        }
        if (!canDraw() || layer.isReleased || permit?.valid() == false) {
            plan.cancelStep()
            permit?.release()
            return
        }
        if (permit?.beginGpu() == false) {
            plan.cancelStep()
            permit.release()
            return
        }

        var finished = false
        var submitNs = 0L
        var outcome = "surface-failed"
        try {
            val start = currentNanoTime()
            submitPatch(context, layer, patch, density)
            submitNs = currentNanoTime() - start
            finished = true
            outcome = if (!underCover && submitNs > 2_000_000L) "overrun" else "submitted"
        } catch (_: Exception) {
            outcome = "surface-failed"
        } catch (failure: Error) {
            if (failure::class != Error::class) throw failure
            outcome = "shader-failed"
        } finally {
            val overrun = !underCover && submitNs > 2_000_000L
            permit?.release(overrun = overrun)
            plan.finishStep(finished = finished, submitNs = submitNs, bypassOverrun = underCover)
            log("step=$step kind=${patch.kind} cover=$underCover bytes=$BOARD_PRE_DRAW_BYTES result=$outcome submitNs=$submitNs")
        }
        if (!plan.hasMore() || stopped || context.isClosed) {
            onBatchEnded(stopped, plan.hasMore(), context.isClosed, underCover)
        }
    }
}

private fun submitPatch(
    context: DirectContext,
    source: androidx.compose.ui.graphics.layer.GraphicsLayer,
    patch: BoardPreDrawPatch,
    density: Float,
) {
    val width = patch.width
    val height = patch.height
    val widthPx = width.toFloat()
    val heightPx = height.toFloat()
    val info = ImageInfo.makeN32Premul(width, height)
    Surface.makeRenderTarget(context, true, info).use { target ->
        val canvas = target.canvas
        canvas.clear(0)
        canvas.save()
        try {
            when (patch.kind) {
                BoardPreDrawPatchKind.Body,
                BoardPreDrawPatchKind.BlurBehind,
                BoardPreDrawPatchKind.PageTransform,
                BoardPreDrawPatchKind.ChartCurve -> Unit
                BoardPreDrawPatchKind.RectEdge -> {
                    canvas.clipRect(Rect.makeXYWH(0.25f, 0.25f, widthPx - 0.5f, heightPx - 0.5f), true)
                }
                BoardPreDrawPatchKind.RRectEdge,
                BoardPreDrawPatchKind.RRectFlat,
                BoardPreDrawPatchKind.AlphaFadeLayer -> {
                    val k = patch.cornerPx
                    val u = 26.25f - 0.2928932f * k
                    canvas.clipRRect(
                        RRect.makeComplexLTRB(
                            u, u, u + source.size.width.toFloat(), u + source.size.height.toFloat(),
                            floatArrayOf(k, k - 1f, k - 2f, k - 1f, k - 2f, k - 3f, k, k - 3f),
                        ),
                        true,
                    )
                }
            }
            when (patch.kind) {
                BoardPreDrawPatchKind.RRectFlat -> {
                    Paint().use { paint ->
                        paint.color = 0xff63542a.toInt()
                        canvas.drawRect(Rect.makeXYWH(-5f, -4f, widthPx * 0.91f, heightPx + 7f), paint)
                    }
                }
                BoardPreDrawPatchKind.BlurBehind -> {
                    ImageFilter.makeBlur(12f, 12f, FilterTileMode.CLAMP).use { filter ->
                        Paint().use { paint ->
                            paint.imageFilter = filter
                            canvas.saveLayer(Rect.makeWH(widthPx, heightPx), paint)
                            try {
                                canvas.translate(-source.size.width * patch.offsetXRatio, -source.size.height * patch.offsetYRatio)
                                CanvasDrawScope().draw(
                                    Density(density), LayoutDirection.Ltr, canvas.asComposeCanvas(),
                                    Size(widthPx, heightPx),
                                ) {
                                    scale(patch.scale, patch.scale, pivot = Offset.Zero) { drawLayer(source) }
                                }
                            } finally {
                                canvas.restore()
                            }
                        }
                    }
                }
                BoardPreDrawPatchKind.PageTransform -> {
                    val matrix = Matrix33.makeScale(patch.scale, patch.scale)
                        .makeConcat(Matrix33.makeTranslate(0.35f, 0.25f))
                    ImageFilter.makeMatrixTransform(matrix, SamplingMode.LINEAR, null).use { filter ->
                        Paint().use { paint ->
                            paint.imageFilter = filter
                            canvas.saveLayer(Rect.makeWH(widthPx, heightPx), paint)
                            try {
                                canvas.translate(-source.size.width * patch.offsetXRatio, -source.size.height * patch.offsetYRatio)
                                CanvasDrawScope().draw(
                                    Density(density), LayoutDirection.Ltr, canvas.asComposeCanvas(),
                                    Size(widthPx, heightPx),
                                ) {
                                    drawLayer(source)
                                }
                            } finally {
                                canvas.restore()
                            }
                        }
                    }
                }
                BoardPreDrawPatchKind.AlphaFadeLayer -> {
                    Paint().use { paint ->
                        paint.alpha = 128
                        canvas.saveLayer(Rect.makeWH(widthPx, heightPx), paint)
                        try {
                            canvas.translate(-source.size.width * patch.offsetXRatio, -source.size.height * patch.offsetYRatio)
                            CanvasDrawScope().draw(
                                Density(density), LayoutDirection.Ltr, canvas.asComposeCanvas(),
                                Size(widthPx, heightPx),
                            ) {
                                scale(patch.scale, patch.scale, pivot = Offset.Zero) { drawLayer(source) }
                            }
                        } finally {
                            canvas.restore()
                        }
                    }
                }
                BoardPreDrawPatchKind.ChartCurve -> {
                    val accent = Color(0xFF2F6BFF)
                    CanvasDrawScope().draw(
                        Density(density), LayoutDirection.Ltr, canvas.asComposeCanvas(),
                        Size(widthPx, heightPx),
                    ) {
                        val line = Path().apply {
                            moveTo(4f, heightPx * 0.72f)
                            cubicTo(widthPx * 0.25f, heightPx * 0.72f, widthPx * 0.28f, heightPx * 0.28f, widthPx * 0.5f, heightPx * 0.34f)
                            cubicTo(widthPx * 0.72f, heightPx * 0.40f, widthPx * 0.78f, heightPx * 0.62f, widthPx - 4f, heightPx * 0.22f)
                        }
                        val area = Path().apply {
                            addPath(line)
                            lineTo(widthPx - 4f, heightPx)
                            lineTo(4f, heightPx)
                            close()
                        }
                        drawPath(
                            area,
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0f)),
                                startY = 4f,
                                endY = heightPx,
                            ),
                        )
                        drawPath(line, accent, style = Stroke(width = 3f * density, cap = StrokeCap.Round))
                        drawCircle(accent, radius = 4.5f * density, center = Offset(widthPx - 4f, heightPx * 0.22f))
                        drawCircle(Color.White, radius = 1.8f * density, center = Offset(widthPx - 4f, heightPx * 0.22f))
                    }
                }
                else -> {
                    canvas.translate(-source.size.width * patch.offsetXRatio, -source.size.height * patch.offsetYRatio)
                    CanvasDrawScope().draw(
                        Density(density), LayoutDirection.Ltr, canvas.asComposeCanvas(),
                        Size(widthPx, heightPx),
                    ) {
                        scale(patch.scale, patch.scale, pivot = Offset.Zero) { drawLayer(source) }
                    }
                }
            }
        } finally {
            canvas.restore()
        }
        context.flushAndSubmit(target, false)
    }
}

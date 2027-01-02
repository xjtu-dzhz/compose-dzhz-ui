@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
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
import io.github.dzhz.ui.glass.base.BOARD_PRE_DRAW_HEIGHT
import io.github.dzhz.ui.glass.base.BOARD_PRE_DRAW_WIDTH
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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
import platform.egl.eglClientWaitSync
import platform.egl.eglCreateSync
import platform.egl.eglDestroySync
import platform.egl.eglGetCurrentContext
import platform.egl.eglGetCurrentDisplay
import platform.egl.eglGetCurrentSurface
import platform.gles3.glFlush

/**
 * 看板首页小区域 GPU 预绘的可独立开关入口。
 *
 * 放在 ProvideOhosWindow 内，把传入的修饰符挂在窗口根节点上。
 * - `off`（默认）：严格零开销透传，不登记观察器、不订阅帧、不创建资源。
 * - `single`：64×48 单裁片预绘（正文区域轻缩放）。
 * - `minimal4`：64×48 四项最小指令集（正文、抗锯齿矩形、非对称圆角、纯色垫底），按真实卡片几何动态计算位置。
 *
 * 仅从 BoardScaffold 显式提供的 page.liveSource 读取有效已记录层，不使用全局猜测；
 * 仅在自然首帧后的静止间隙借用已绑定的同一 EGL 上下文，不调用 eglMakeCurrent 或 glFinish。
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
            runner.run(
                context = context,
                currentGeneration = { latestGeneration.value },
                currentDensity = { latestDensity.value },
                refreshRate = { rate.value },
                holdUnderCover = { latestHoldUnderCover.value() },
                onBatchEnded = { stopped, hasMore, closed, underCover ->
                    settleTracker.onBatchEnded(stopped, hasMore, closed, underCover)
                },
                log = { latestReport.value("mode=$normalized generation=$generation density=$density $it") },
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
        drawContent()
        if (context != null && !low && size.width > 0f && size.height > 0f) {
            runner.afterDraw()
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
    private var stillBound: (() -> Boolean)? = null

    fun stop(reason: String) {
        stopped = true
        stillBound = null
        plan.interrupt(reason)
    }

    fun afterDraw() {
        if (stopped) return
        val display = eglGetCurrentDisplay()
        val egl = eglGetCurrentContext()
        val surface = eglGetCurrentSurface(EGL_DRAW)
        stillBound = if (display != null && egl != null && surface != null) {
            {
                eglGetCurrentDisplay() == display &&
                    eglGetCurrentContext() == egl &&
                    eglGetCurrentSurface(EGL_DRAW) == surface
            }
        } else {
            null
        }
        quiet.onDraw(ChoreographerManager.getCurFrameTimeNs(), currentNanoTime())
        if (!firstDraw.isCompleted) firstDraw.complete(Unit)
    }

    private fun eligible(currentGeneration: Int, currentDensity: Float, refreshRate: Float): Boolean {
        if (stopped || !canDraw() || !plan.canRun(currentGeneration, currentDensity)) return false
        val frame = ChoreographerManager.getCurFrameTimeNs()
        return quiet.eligible(false, frame, currentNanoTime(), refreshRate) && stillBound?.invoke() == true
    }

    suspend fun run(
        context: DirectContext,
        currentGeneration: () -> Int,
        currentDensity: () -> Float,
        refreshRate: () -> Float,
        holdUnderCover: () -> Boolean,
        onBatchEnded: (stopped: Boolean, hasMore: Boolean, contextClosed: Boolean, underCover: Boolean) -> Unit,
        log: (String) -> Unit,
    ) {
        snapshotFlow { canDraw() && pickSource() != null }.collectLatest { ready ->
            if (!ready || !plan.hasMore() || stopped) return@collectLatest
            try {
                withTimeoutOrNull(3_000) {
                // 等待主队列完成自然首帧交接后再计时，不借慢首帧凑静止时长。
                delay(1)
                if (stopped || context.isClosed) return@withTimeoutOrNull
                quiet.onDraw(ChoreographerManager.getCurFrameTimeNs(), currentNanoTime())
                while (!stopped && !context.isClosed && plan.hasMore()) {
                    val underCover = holdUnderCover()
                    while (!underCover && !stopped && !context.isClosed && !eligible(currentGeneration(), currentDensity(), refreshRate())) {
                        if (!plan.hasMore() || !canDraw()) return@withTimeoutOrNull
                        delay(24)
                    }
                    if (stopped || context.isClosed || !plan.hasMore()) return@withTimeoutOrNull
                    val sample = pickSource() ?: return@withTimeoutOrNull
                    val layer = sample.backdrop()?.recordedLayer() ?: return@withTimeoutOrNull
                    val patches = computeBoardPreDrawPatches(
                        mode = mode,
                        sourceWidth = layer.size.width,
                        sourceHeight = layer.size.height,
                        cardBounds = sample.cardBounds(),
                        cornerPx = sample.cornerPx(),
                    )
                    val step = plan.beginStep(currentGeneration(), currentDensity()) ?: return@withTimeoutOrNull
                    val patch = patches.getOrNull(step)
                    if (patch == null) {
                        plan.finishStep(finished = false, submitNs = 0L)
                        return@withTimeoutOrNull
                    }
                    val permit = budget?.request(PreparationBudget.Part.Home, BOARD_PRE_DRAW_BYTES)
                    if (budget != null && permit == null) {
                        plan.cancelStep()
                        log("step=$step kind=${patch.kind} result=occupied")
                        return@withTimeoutOrNull
                    }
                    var finished = false
                    var submitNs = 0L
                    var outcome = "unbound"
                    val bypass = holdUnderCover()
                    try {
                        val bound = stillBound
                        if (bound == null || !bound()) return@withTimeoutOrNull
                        if (!waitFenceZeroTimeout(bound) { !stopped && !context.isClosed && canDraw() }) {
                            outcome = "queue-busy"
                            return@withTimeoutOrNull
                        }
                        if (!canDraw() || !bound() || layer.isReleased || permit?.valid() == false) {
                            outcome = "superseded"
                            return@withTimeoutOrNull
                        }
                        if (permit?.beginGpu() == false) {
                            outcome = "gpu-busy"
                            return@withTimeoutOrNull
                        }
                        val start = currentNanoTime()
                        submitPatch(context, layer, patch, density)
                        submitNs = currentNanoTime() - start
                        finished = waitFenceZeroTimeout(bound) { !stopped && !context.isClosed }
                        outcome = when {
                            !finished -> "in-flight"
                            !bypass && submitNs > 2_000_000L -> "overrun"
                            else -> "submitted"
                        }
                    } catch (cancelled: CancellationException) {
                        outcome = "cancelled"
                        throw cancelled
                    } catch (_: Exception) {
                        outcome = "surface-failed"
                    } catch (failure: Error) {
                        if (failure::class != Error::class) throw failure
                        outcome = "shader-failed"
                    } finally {
                        val overrun = !bypass && submitNs > 2_000_000L
                        permit?.release(overrun = overrun)
                        plan.finishStep(finished = finished, submitNs = submitNs, bypassOverrun = bypass)
                        log("step=$step kind=${patch.kind} cover=$bypass bytes=$BOARD_PRE_DRAW_BYTES result=$outcome submitNs=$submitNs")
                    }
                    if (!finished || (!bypass && submitNs > 2_000_000L)) return@withTimeoutOrNull
                    // 冷启动遮罩下连续提交加速预热；首页可见后给输入和自然帧让路。
                    if (!holdUnderCover()) delay(16)
                }
                }
            } finally {
                onBatchEnded(stopped, plan.hasMore(), context.isClosed, holdUnderCover())
            }
        }
    }
}

private suspend fun waitFenceZeroTimeout(
    stillBound: () -> Boolean,
    stillValid: () -> Boolean,
): Boolean {
    val display = eglGetCurrentDisplay() ?: return false
    // EGL_SYNC_FENCE：仅做零等待轮询，绝不阻塞 UI 线程，绝不调用 glFinish。
    val sync = eglCreateSync(display, 0x30F9u, null) ?: return false
    try {
        glFlush()
        repeat(8) {
            delay(2)
            if (!stillValid() || !stillBound()) return false
            when (eglClientWaitSync(display, sync, 0, 0uL)) {
                0x30F6 -> return true // EGL_CONDITION_SATISFIED
                0x30F5 -> Unit // EGL_TIMEOUT_EXPIRED
                else -> return false
            }
        }
        return false
    } finally {
        eglDestroySync(display, sync)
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
                BoardPreDrawPatchKind.PageTransform -> Unit
                BoardPreDrawPatchKind.RectEdge -> {
                    canvas.clipRect(Rect.makeXYWH(0.25f, 0.25f, widthPx - 0.5f, heightPx - 0.5f), true)
                }
                BoardPreDrawPatchKind.RRectEdge, BoardPreDrawPatchKind.RRectFlat -> {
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

package io.github.dzhz.ui.glass.base

import androidx.compose.ui.geometry.Rect

internal const val BOARD_PRE_DRAW_WIDTH = 64
internal const val BOARD_PRE_DRAW_HEIGHT = 48
internal const val BOARD_PRE_DRAW_SCALE = 0.99737f
internal const val BOARD_PRE_DRAW_DEFAULT_EDGE_X = 0.45f
internal const val BOARD_PRE_DRAW_DEFAULT_EDGE_Y = 0.57f
internal const val BOARD_PRE_DRAW_DEFAULT_CORNER_PX = 128f
internal const val BOARD_PRE_DRAW_BYTES = BOARD_PRE_DRAW_WIDTH * BOARD_PRE_DRAW_HEIGHT * 4L

internal enum class BoardPreDrawPatchKind {
    /** 正文裁片：无额外裁剪，直接缩放采样。 */
    Body,
    /** 抗锯齿矩形裁剪：覆盖卡片右/下边缘水印与边框。 */
    RectEdge,
    /** 大半径非对称圆角裁剪：匹配卡片交接时的 Skia invRadiiLTRB + uscale 分支。 */
    RRectEdge,
    /** 同一大半径圆角内的纯色矩形垫底。 */
    RRectFlat,
    /** 底层模糊路径：覆盖 Recede.blur 对应的 Clamp 高斯模糊滤镜管线。 */
    BlurBehind,
    /** 整页矩阵采样路径：覆盖 cardPageTransform 对应的 LINEAR 矩阵滤波管线。 */
    PageTransform,
    /** 圆角半透明离屏合成层：覆盖展开首帧卡片替身与详情页淡入淡出着色器。 */
    AlphaFadeLayer,
    /** 曲线渐变填充与圆头描边：覆盖 TouchChart 首次渲染着色器。 */
    ChartCurve,
}

internal data class BoardPreDrawPatch(
    val kind: BoardPreDrawPatchKind,
    val offsetXRatio: Float,
    val offsetYRatio: Float,
    val cornerPx: Float,
    val width: Int = BOARD_PRE_DRAW_WIDTH,
    val height: Int = BOARD_PRE_DRAW_HEIGHT,
    val scale: Float = BOARD_PRE_DRAW_SCALE,
)

/**
 * 依据真实源图层尺寸与卡片坐标计算预绘裁片。
 * 无有效卡片矩形时退回保守默认值，不依赖全局最大图层猜测。
 */
internal fun computeBoardPreDrawPatches(
    mode: String,
    sourceWidth: Int,
    sourceHeight: Int,
    cardBounds: Rect?,
    cornerPx: Float,
): List<BoardPreDrawPatch> {
    if (mode == "off" || sourceWidth <= 0 || sourceHeight <= 0) return emptyList()
    val body = BoardPreDrawPatch(BoardPreDrawPatchKind.Body, 0.22f, 0.49f, 0f)
    if (mode == "single") return listOf(body)
    require(mode == "minimal4" || mode == "minimal6" || mode == "minimal8") { "Unknown boardPreDraw mode: $mode" }

    val maxX = ((sourceWidth - BOARD_PRE_DRAW_WIDTH).coerceAtLeast(0)).toFloat() / sourceWidth
    val maxY = ((sourceHeight - BOARD_PRE_DRAW_HEIGHT).coerceAtLeast(0)).toFloat() / sourceHeight
    val validCard = cardBounds != null &&
        cardBounds.width > 0f && cardBounds.height > 0f &&
        cardBounds.right.isFinite() && cardBounds.bottom.isFinite() &&
        cardBounds.right > 0f && cardBounds.bottom > 0f &&
        cardBounds.left < sourceWidth && cardBounds.top < sourceHeight
    val edgeX = if (validCard) {
        ((cardBounds.right - BOARD_PRE_DRAW_WIDTH * 0.875f) / sourceWidth).coerceIn(0f, maxX)
    } else {
        BOARD_PRE_DRAW_DEFAULT_EDGE_X.coerceIn(0f, maxX)
    }
    val edgeY = if (validCard) {
        ((cardBounds.bottom - BOARD_PRE_DRAW_HEIGHT * 0.75f) / sourceHeight).coerceIn(0f, maxY)
    } else {
        BOARD_PRE_DRAW_DEFAULT_EDGE_Y.coerceIn(0f, maxY)
    }
    val k = if (cornerPx.isFinite() && cornerPx >= 32f) cornerPx else BOARD_PRE_DRAW_DEFAULT_CORNER_PX
    val base4 = listOf(
        body,
        BoardPreDrawPatch(BoardPreDrawPatchKind.RectEdge, edgeX, edgeY, 0f),
        BoardPreDrawPatch(BoardPreDrawPatchKind.RRectEdge, edgeX, edgeY, k),
        BoardPreDrawPatch(BoardPreDrawPatchKind.RRectFlat, edgeX, edgeY, k),
    )
    if (mode == "minimal4") return base4
    val base6 = base4 + listOf(
        BoardPreDrawPatch(BoardPreDrawPatchKind.BlurBehind, 0.22f, 0.49f, 0f),
        BoardPreDrawPatch(BoardPreDrawPatchKind.PageTransform, 0.22f, 0.49f, 0f),
    )
    if (mode == "minimal6") return base6
    return base6 + listOf(
        BoardPreDrawPatch(BoardPreDrawPatchKind.AlphaFadeLayer, 0.22f, 0.49f, k),
        BoardPreDrawPatch(BoardPreDrawPatchKind.ChartCurve, 0f, 0f, 0f),
    )
}

/**
 * 按窗口和 DirectContext 代次严格只执行一次的小区域预绘计划。
 * CPU 准备与 GPU 提交分离，输入、后台、低内存、代次变化或超预算时立即停止。
 */
internal class BoardPreDrawPlan(
    private val generation: Int,
    private val density: Float,
    private val mode: String,
    private val overrunLimitNs: Long = 2_000_000L,
) {
    private var interrupted = mode == "off"
    private var completed = false
    private var inFlight = false
    private var nextIndex = 0
    private var totalPatches = when (mode) {
        "single" -> 1
        "minimal4" -> 4
        "minimal6" -> 6
        "minimal8" -> 8
        else -> 0
    }
    var stopReason: String? = if (mode == "off") "off" else null
        private set

    fun canRun(currentGeneration: Int, currentDensity: Float): Boolean {
        if (interrupted || completed || inFlight || totalPatches == 0) return false
        if (generation != currentGeneration) {
            stop("generation")
            return false
        }
        if (density != currentDensity || !density.isFinite() || density <= 0f) {
            stop("density")
            return false
        }
        return true
    }

    fun hasMore(): Boolean = !interrupted && !completed && nextIndex < totalPatches

    fun currentIndex(): Int = nextIndex

    fun beginStep(currentGeneration: Int, currentDensity: Float): Int? {
        if (!canRun(currentGeneration, currentDensity) || nextIndex >= totalPatches) return null
        inFlight = true
        return nextIndex
    }

    /** 未实际进入 GPU 提交（例如预算暂时被占用）时撤销占用，不永久终止本代次预绘。 */
    fun cancelStep() {
        inFlight = false
    }

    fun finishStep(finished: Boolean, submitNs: Long, bypassOverrun: Boolean = false) {
        inFlight = false
        if (!finished) {
            stop("incomplete")
            return
        }
        if (!bypassOverrun && submitNs > overrunLimitNs) {
            stop("overrun")
            return
        }
        nextIndex++
        if (nextIndex >= totalPatches) {
            completed = true
            stopReason = "completed"
        }
    }

    fun interrupt(reason: String = "input") {
        stop(reason)
    }

    private fun stop(reason: String) {
        if (interrupted) return
        interrupted = true
        inFlight = false
        stopReason = reason
    }
}

/**
 * 冷启动遮罩下预绘完成信号协调器，确保 onSettled() 最多触发一次（幂等）。
 * 首次组合时 DirectContext 尚未就绪（!hasContext）绝不提前放行遮罩，避免 400 ms 窗口被跳过。
 */
internal class PreDrawSettleTracker(private val onSettled: () -> Unit) {
    private var settled = false

    fun onModeOff() = settle()

    fun onEnvironment(hasContext: Boolean, lowMemory: Boolean, validDensity: Boolean) {
        if (lowMemory || !validDensity) settle()
    }

    fun onUserInput() = settle()

    fun onBatchEnded(stopped: Boolean, hasMore: Boolean, contextClosed: Boolean, underCover: Boolean) {
        if (stopped || !hasMore || contextClosed || underCover) settle()
    }

    fun onLeaveComposition() = settle()

    private fun settle() {
        if (settled) return
        settled = true
        onSettled()
    }
}

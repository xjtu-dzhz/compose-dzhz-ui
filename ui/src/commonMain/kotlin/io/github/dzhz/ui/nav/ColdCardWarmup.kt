package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.surface.RoundRectIn

/**
 * 开屏遮罩内的「真实卡片详情 + 转场管线」预加载阶段。
 * 全程不调用 [ExpandOrigins.onPush]，不修改 [PageStack]，不推进真实弹簧。
 */
enum class ColdCardWarmupStage {
    Idle,
    /** Step 1: 真实详情页 + ModulateAlpha + RoundRectIn + 缩放 + 底层模糊(0.25) + 压暗遮罩（匹配 UP1 F2/F3）。 */
    OpeningModulate,
    /** Step 2: 真实详情页 + alpha=1 + cardPageTransform + Offscreen + 底层模糊(0.50)（匹配 UP1 F4）。 */
    OpeningTransform,
    /** Step 3: 真实详情页 + cardPageTransform + RoundRectIn + 底层模糊(0.75)（覆盖高档模糊核分桶）。 */
    BlurBucketHigh,
    /** Step 4: 真实详情页全屏实画第 1 帧 + 底层模糊(1.00)（PageScaffold + GlassTopAppBar + BackButton + 摘要 + 图表）。 */
    SettledFirst,
    /** Step 5: 真实详情页全屏实画第 2 帧（让图表 reveal 动画绘制完整贝塞尔渐变与描边）。 */
    SettledAnimated,
    /** Step 6: 返回/交接半透明混合 + 底层模糊(0.50)（覆盖关闭/反向路径）。 */
    ReturnBlend,
    /** 卸载详情页并等待干净首页帧，确保撤掉开屏遮罩前画面已切回干净首页。 */
    Cleaning,
    Done,
}

/**
 * 在开屏遮罩底下，按真实转场与详情组件精确走一遍渲染管线，让驱动与当前进程 GrDirectContext 完成着色器编译缓存。
 * - [active] 为 false 时严格零组合、零分配、零回调；
 * - [fastWarm] 为 false 时走满 6 步（覆盖 Recede.blur 全 4 档模糊核分桶）+ 2 帧清理；
 * - [fastWarm] 为 true 时走 3 步快速热启（OpeningModulate → OpeningTransform → SettledAnimated）+ 1 帧清理；
 * - 任一时刻取消（触摸打断或超时）或离开组合时立即卸载 [detail] 并幂等触发 [onFinished]。
 */
@Composable
fun ColdCardWarmupOverlay(
    active: Boolean,
    screenCornerPx: Float,
    fastWarm: Boolean = false,
    onStepDrawn: () -> Unit = {},
    onFinished: () -> Unit = {},
    detail: @Composable () -> Unit,
) {
    if (!active) return
    val latestStep = rememberUpdatedState(onStepDrawn)
    val latestFinish = rememberUpdatedState(onFinished)
    val latestFast = rememberUpdatedState(fastWarm)
    val finishedRef = remember { booleanArrayOf(false) }
    fun finishOnce() {
        if (!finishedRef[0]) {
            finishedRef[0] = true
            latestFinish.value()
        }
    }
    var stage by remember { mutableStateOf(ColdCardWarmupStage.Idle) }
    DisposableEffect(active) {
        onDispose {
            stage = ColdCardWarmupStage.Done
            finishOnce()
        }
    }
    LaunchedEffect(active) {
        val fast = latestFast.value
        val drawStages = if (fast) FAST_WARM_STAGES else FULL_WARM_STAGES
        for (next in drawStages) {
            stage = next
            withFrameNanos { }
            latestStep.value()
        }
        stage = ColdCardWarmupStage.Cleaning
        repeat(if (fast) 1 else 2) { withFrameNanos { } }
        stage = ColdCardWarmupStage.Done
        finishOnce()
    }
    if (stage !in DRAW_STAGES) return
    val corner = if (screenCornerPx.isFinite() && screenCornerPx > 0f) screenCornerPx else 0f
    val blurBehind = when (stage) {
        ColdCardWarmupStage.OpeningModulate -> if (fastWarm) 0.35f else 0.25f
        ColdCardWarmupStage.OpeningTransform -> if (fastWarm) 0.85f else 0.50f
        ColdCardWarmupStage.BlurBucketHigh -> 0.75f
        ColdCardWarmupStage.SettledFirst -> 1.0f
        ColdCardWarmupStage.ReturnBlend -> 0.50f
        else -> 0f
    }
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        if (blurBehind > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val blurPx = Recede.blur(blurBehind).toPx()
                        clip = true
                        renderEffect = if (blurPx > 0.5f) BlurEffect(blurPx, blurPx, TileMode.Clamp) else null
                    }
                    .background(Color.Black.copy(alpha = 0.25f)),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val w = size.width.coerceAtLeast(1f)
                    val h = size.height.coerceAtLeast(1f)
                    when (stage) {
                        ColdCardWarmupStage.OpeningModulate -> {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = 0.72f
                            scaleY = 0.72f
                            translationX = w * 0.14f
                            translationY = h * 0.12f
                            alpha = 0.85f
                            clip = true
                            shape = RoundRectIn(Rect(0f, 0f, w, h), lerp(48f, corner, 0.35f))
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        }
                        ColdCardWarmupStage.OpeningTransform, ColdCardWarmupStage.BlurBucketHigh -> {
                            val progress = if (stage == ColdCardWarmupStage.BlurBucketHigh) 0.88f else 0.86f
                            val sampled = cardPageTransform(progress, Offset(36f, 120f))
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = 1f
                            scaleY = 1f
                            translationX = 0f
                            translationY = 0f
                            alpha = 1f
                            clip = true
                            val rect = Rect(36f, 120f, (36f + w * progress).coerceAtMost(w), (120f + h * progress).coerceAtMost(h))
                            shape = RoundRectIn(rect, lerp(48f, corner, 0.7f))
                            renderEffect = sampled
                            compositingStrategy = if (sampled != null) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                        }
                        ColdCardWarmupStage.ReturnBlend -> {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = 0.65f
                            scaleY = 0.65f
                            translationX = w * 0.17f
                            translationY = h * 0.18f
                            alpha = 0.55f
                            clip = true
                            shape = RoundRectIn(Rect(0f, 0f, w, h), lerp(48f, corner, 0.25f))
                            compositingStrategy = CompositingStrategy.Auto
                        }
                        else -> Unit
                    }
                },
        ) {
            detail()
        }
    }
}

private val FULL_WARM_STAGES = listOf(
    ColdCardWarmupStage.OpeningModulate,
    ColdCardWarmupStage.OpeningTransform,
    ColdCardWarmupStage.BlurBucketHigh,
    ColdCardWarmupStage.SettledFirst,
    ColdCardWarmupStage.SettledAnimated,
    ColdCardWarmupStage.ReturnBlend,
)

private val FAST_WARM_STAGES = listOf(
    ColdCardWarmupStage.OpeningModulate,
    ColdCardWarmupStage.OpeningTransform,
    ColdCardWarmupStage.SettledAnimated,
)

private val DRAW_STAGES = FULL_WARM_STAGES.toSet()

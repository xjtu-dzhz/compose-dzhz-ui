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
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.RoundRectIn

/**
 * 开屏遮罩内的「真实卡片详情 + 转场管线」预加载阶段。
 * 全程不调用 [ExpandOrigins.onPush]，不修改 [PageStack]，不推进真实弹簧。
 * 全量冷启 7 步逐一对应 [Recede.BLUR_BUCKETS]（2/4/7/10/14/18/24 dp），
 * 通过 [onBehindBlurChanged] 直接模糊外层真实带纹理首页。
 */
enum class ColdCardWarmupStage {
    Idle,
    /** Step 1 (2 dp): 真实详情页 + ModulateAlpha + RoundRectIn + 缩放 + 卡片替身 veil。 */
    OpeningModulate,
    /** Step 2 (4 dp): 真实详情页 + cardPageTransform + Offscreen + 卡片替身与 pressDim。 */
    OpeningVeil,
    /** Step 3 (7 dp): cardPageTransform + Offscreen + RoundRectIn。 */
    OpeningTransform,
    /** Step 4 (10 dp): cardPageTransform + RoundRectIn（中档模糊核分桶）。 */
    BlurBucketMid,
    /** Step 5 (14 dp): 真实详情页全屏实画第 1 帧（触发图表 reveal 推进）。 */
    BlurBucketHigh,
    /** Step 6 (18 dp): 真实详情页全屏实画第 2 帧（绘制完整贝塞尔渐变与圆头描边）。 */
    SettledAnimated,
    /** Step 7 (24 dp): 返回/反向半透明混合 + 卡片替身 veil（覆盖关闭首帧与满档模糊）。 */
    ReturnBlend,
    /** 卸载详情页并等待干净首页帧，确保撤掉开屏遮罩前画面已切回干净首页。 */
    Cleaning,
    Done,
}

/**
 * 在开屏遮罩底下，按真实转场与详情组件精确走一遍渲染管线，让驱动与当前进程 GrDirectContext 完成着色器编译缓存。
 * - [active] 为 false 时严格零组合、零分配、零回调；
 * - [fastWarm] 为 false 时走满 7 步（逐档覆盖 [Recede.BLUR_BUCKETS]）+ 2 帧清理；
 * - [fastWarm] 为 true 时走 3 步快速热启（4 dp → 14 dp → 24 dp）+ 1 帧清理；
 * - 任一时刻取消（触摸打断或超时）或离开组合时立即卸载 [detail]、归零 [onBehindBlurChanged] 并幂等触发 [onFinished]。
 */
@Composable
fun ColdCardWarmupOverlay(
    active: Boolean,
    screenCornerPx: Float,
    fastWarm: Boolean = false,
    onBehindBlurChanged: (Dp) -> Unit = {},
    onStepDrawn: () -> Unit = {},
    onFinished: () -> Unit = {},
    detail: @Composable () -> Unit,
) {
    if (!active) return
    val latestBlur = rememberUpdatedState(onBehindBlurChanged)
    val latestStep = rememberUpdatedState(onStepDrawn)
    val latestFinish = rememberUpdatedState(onFinished)
    val latestFast = rememberUpdatedState(fastWarm)
    val finishedRef = remember { booleanArrayOf(false) }
    fun finishOnce() {
        latestBlur.value(0.dp)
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
            latestBlur.value(stageBlurDp(next, fast))
            withFrameNanos { }
            latestStep.value()
        }
        stage = ColdCardWarmupStage.Cleaning
        latestBlur.value(0.dp)
        repeat(if (fast) 1 else 2) { withFrameNanos { } }
        stage = ColdCardWarmupStage.Done
        finishOnce()
    }
    if (stage !in DRAW_STAGES) return
    val corner = if (screenCornerPx.isFinite() && screenCornerPx > 0f) screenCornerPx else 0f
    val showCardVeil = stage == ColdCardWarmupStage.OpeningModulate ||
        stage == ColdCardWarmupStage.OpeningVeil ||
        stage == ColdCardWarmupStage.ReturnBlend
    val cardColor = LayerColors.card
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        // 真实底页模糊已通过 onBehindBlurChanged 施加到外层真实 TodayPage 上；此处仅保留压暗遮罩。
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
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
                        ColdCardWarmupStage.OpeningVeil,
                        ColdCardWarmupStage.OpeningTransform,
                        ColdCardWarmupStage.BlurBucketMid -> {
                            val progress = when (stage) {
                                ColdCardWarmupStage.OpeningVeil -> 0.82f
                                ColdCardWarmupStage.OpeningTransform -> 0.86f
                                else -> 0.88f
                            }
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
        if (showCardVeil) {
            val veilAlpha = if (stage == ColdCardWarmupStage.OpeningVeil) 0.65f else 0.45f
            val cornerFraction = when (stage) {
                ColdCardWarmupStage.OpeningVeil -> 0.5f
                ColdCardWarmupStage.ReturnBlend -> 0.25f
                else -> 0.35f
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val w = size.width.coerceAtLeast(1f)
                        val h = size.height.coerceAtLeast(1f)
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = 0.72f
                        scaleY = 0.72f
                        translationX = w * 0.14f
                        translationY = h * 0.12f
                        clip = true
                        shape = RoundRectIn(Rect(0f, 0f, w, h), lerp(48f, corner, cornerFraction))
                    }
                    .background(cardColor.copy(alpha = veilAlpha)),
            ) {
                if (stage == ColdCardWarmupStage.OpeningVeil) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.08f)))
                }
            }
        }
    }
}

private fun stageBlurDp(stage: ColdCardWarmupStage, fastWarm: Boolean): Dp =
    if (fastWarm) {
        when (stage) {
            ColdCardWarmupStage.OpeningModulate -> 4.dp
            ColdCardWarmupStage.OpeningTransform -> 14.dp
            ColdCardWarmupStage.ReturnBlend -> 24.dp
            else -> 0.dp
        }
    } else {
        when (stage) {
            ColdCardWarmupStage.OpeningModulate -> 2.dp
            ColdCardWarmupStage.OpeningVeil -> 4.dp
            ColdCardWarmupStage.OpeningTransform -> 7.dp
            ColdCardWarmupStage.BlurBucketMid -> 10.dp
            ColdCardWarmupStage.BlurBucketHigh -> 14.dp
            ColdCardWarmupStage.SettledAnimated -> 18.dp
            ColdCardWarmupStage.ReturnBlend -> 24.dp
            else -> 0.dp
        }
    }

private val FULL_WARM_STAGES = listOf(
    ColdCardWarmupStage.OpeningModulate,
    ColdCardWarmupStage.OpeningVeil,
    ColdCardWarmupStage.OpeningTransform,
    ColdCardWarmupStage.BlurBucketMid,
    ColdCardWarmupStage.BlurBucketHigh,
    ColdCardWarmupStage.SettledAnimated,
    ColdCardWarmupStage.ReturnBlend,
)

private val FAST_WARM_STAGES = listOf(
    ColdCardWarmupStage.OpeningModulate,
    ColdCardWarmupStage.OpeningTransform,
    ColdCardWarmupStage.ReturnBlend,
)

private val DRAW_STAGES = FULL_WARM_STAGES.toSet()

/**
 * 供开屏静默真实开合预热定位目标卡片的轻量注册表。
 * 常态 [LocalWarmupCardRegistry] 为 null，卡片板零额外分配与副作用。
 */
class WarmupCardRegistry {
    private val triggers = LinkedHashMap<String, () -> Boolean>()

    fun register(key: String, trigger: () -> Boolean) {
        triggers[key] = trigger
    }

    fun unregister(key: String, trigger: () -> Boolean) {
        if (triggers[key] === trigger) triggers.remove(key)
    }

    fun trigger(key: String): Boolean = triggers[key]?.invoke() == true
}

val LocalWarmupCardRegistry = staticCompositionLocalOf<WarmupCardRegistry?> { null }

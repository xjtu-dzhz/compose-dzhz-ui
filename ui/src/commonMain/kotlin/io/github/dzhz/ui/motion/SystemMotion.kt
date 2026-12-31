package io.github.dzhz.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.MotionDurationScale
import io.github.dzhz.ui.platform.systemReducesMotion

/**
 * 系统的动画时长缩放（开发者选项里的「动画程序时长调整」）。
 *
 * Compose 自己的 tween / spring / Animatable 已经按它走；自己按真实时间推进的动画（卡片放大的弹簧、
 * 主页看板的弹簧、常驻背景循环）要把经过的时间按它折算，才和系统、和其余动画同快同慢。
 * 安卓的「移除动画」就是把它拨到 0；苹果和网页另有「减弱动态效果」，见 [reduced]。
 * 值由 [TrackSystemMotion] 从 Compose 的 [MotionDurationScale] 接进来；没接上的端（预览、测试）按 1。
 */
object SystemMotion {
    @kotlin.concurrent.Volatile
    private var source: MotionDurationScale? = null

    /** 用户在系统里要求减少动画：常驻的动态背景停住，放大转场一下到位，发光、模糊这类能省则省。 */
    @kotlin.concurrent.Volatile
    var reduced: Boolean = false
        internal set

    /** 1 = 正常，2 = 慢一倍，0 = 关掉动画。 */
    val scale: Float get() = if (reduced) 0f else source?.scaleFactor ?: 1f

    /** 过渡动画（弹簧积分）：真实经过的 [seconds] 折成动画时间；关掉动画时一下走到头。 */
    fun scaled(seconds: Float): Float = scaled(seconds, scale)
    internal fun scaled(seconds: Float, windowScale: Float): Float = seconds / windowScale.coerceAtLeast(MIN_SCALE)

    /** 常驻循环每秒推进几秒：关掉动画时停住不转。 */
    val loopRate: Float get() = scale.let { if (it <= 0f) 0f else 1f / it }

    internal fun attach(scale: MotionDurationScale?) {
        source = scale
    }

    private const val MIN_SCALE = 0.01f
}

/** 挂在每个窗口的根上：把这一端 Compose 的动画时长缩放交给 [SystemMotion]。 */
@Composable
fun TrackSystemMotion() {
    trackWindowMotion()
}

// 常驻动画按所在窗口的倍率运行。没有主题的宿主仍可以单独调用 TrackSystemMotion。
internal val LocalWindowMotionScale = compositionLocalOf<Float?> { null }

@Composable
internal fun windowMotionScale(): Float {
    LocalWindowMotionScale.current?.let { return it }
    // 单独使用控件时第一帧就读当前窗口，避免拿到上一个窗口在 SideEffect 中写入的倍率。
    val duration = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    return if (systemReducesMotion()) 0f else duration?.scaleFactor ?: 1f
}

@Composable
internal fun trackWindowMotion(): Float {
    val duration = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val reduce = systemReducesMotion()
    SideEffect {
        SystemMotion.attach(duration)
        SystemMotion.reduced = reduce
    }
    return if (reduce) 0f else duration?.scaleFactor ?: 1f
}

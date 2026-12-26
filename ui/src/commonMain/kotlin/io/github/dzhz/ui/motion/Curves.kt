package io.github.dzhz.ui.motion

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.PI

/*
 * 按进度算透明度、模糊、大小用的几条曲线，和几处动效共用的数。控件和转场都从这里取，不各写一份。
 * 时间上的快慢用弹簧，不用它们。
 */

/** 两头缓、中间快，越界按两头算。 */
fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** 比 [smooth] 两头更缓，起步、停下时连加速度都是 0。 */
fun smoother(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

/** [t] 从 [from] 走到 [to] 的这一段里，按 [smooth] 从 0 到 1。[from] 可以比 [to] 大。 */
fun ramp(t: Float, from: Float, to: Float): Float = smooth((t - from) / (to - from))

/** 按「阻尼比、周期（秒）」写的弹簧：[damping] 1 不冲过头，[response] 越小越快。 */
fun responseSpring(damping: Float, response: Float, threshold: Float = 0.001f): SpringSpec<Float> {
    val omega = (2.0 * PI / response).toFloat()
    return spring(dampingRatio = damping, stiffness = omega * omega, visibilityThreshold = threshold)
}

/** 返回手势拖到头时，整页缩到多大。 */
const val HELD_PAGE_SCALE = 0.86f

/**
 * 子页转场（程序化跳转）的节奏：360ms，ease-in-out(0.4, 0, 0.2, 1)。
 *
 * 页面内部的二级页如果自己做滑入，也用这组值，
 * 这样点进去和压栈打开子页是同一个手感。
 */
object AppPageMotion {
    const val DurationMillis = 360
    val Easing: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
}

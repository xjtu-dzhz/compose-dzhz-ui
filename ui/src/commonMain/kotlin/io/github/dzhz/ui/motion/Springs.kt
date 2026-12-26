package io.github.dzhz.ui.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.PI

/** 按「多久晃一个来回」给弹簧：[seconds] 越小越利落，比直接写刚度好估。[damping] 1 是不过头。 */
internal fun <T> springOver(damping: Float, seconds: Float, visibilityThreshold: T? = null): SpringSpec<T> {
    val pace = (2.0 * PI / seconds).toFloat()
    return spring(damping, pace * pace, visibilityThreshold)
}

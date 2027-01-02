package io.github.dzhz.ui.page

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.github.dzhz.ui.motion.AppPageMotion
import io.github.dzhz.ui.platform.FollowingBackHandler
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** 页面里自己管的下一级（设置的分类、关于里的各页）：开没开，和此刻盖住了多少。 */
@Stable
class PageLevel internal constructor(open: Boolean) {
    internal var open by mutableStateOf(open)
    internal val slide = Animatable(if (open) 1f else 0f)

    /** 0 = 还没进来，1 = 完全盖住。绘制阶段读。 */
    val cover: Float get() = slide.value
}

@Composable
fun rememberPageLevel(open: Boolean): PageLevel {
    val level = remember { PageLevel(open) }
    level.open = open
    LaunchedEffect(open) { level.settle() }
    return level
}

/** 走完剩下的路：和压栈打开子页同一条曲线，已经被手指拉过一截的按剩下的路程缩短。 */
private suspend fun PageLevel.settle() {
    val target = if (open) 1f else 0f
    val left = abs(target - slide.value)
    if (left == 0f) return
    slide.animateTo(target, tween((AppPageMotion.DurationMillis * left).roundToInt().coerceAtLeast(120), easing = AppPageMotion.Easing))
}

/**
 * 下一级的页面：从右侧整屏滑进来，返回手势拉着时跟着手指走。退场滑完才离开组合，
 * 所以 [content] 要能画出关掉之前的那一页。
 *
 * [onBack] 可以不关（先问要不要放弃、正在提交）：页面滑回去盖满。
 */
@Composable
fun PageLevelContent(level: PageLevel, onBack: () -> Unit, content: @Composable () -> Unit) {
    val present by remember(level) { derivedStateOf { level.open || level.cover > 0f } }
    if (!present) return
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    FollowingBackHandler(
        enabled = level.open,
        onProgress = { level.slide.snapTo(1f - it) },
        onCancel = { level.settle() },
        onBack = {
            onBack()
            scope.launch {
                // 关没关要等重组过才知道；关了的由 rememberPageLevel 收尾
                withFrameNanos { }
                if (level.open) level.settle()
            }
        },
    )
    Box(Modifier.fillMaxSize().graphicsLayer { translationX = (if (rtl) -1f else 1f) * (1f - level.cover) * size.width }) { content() }
}

/** 被 [levels] 盖住的那一级：往左让开四分之一屏、淡到没有：同一页里的两级叠着画，不淡干净会透出两层字。 */
@Composable
fun Modifier.underPageLevel(vararg levels: PageLevel): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return coveredPage(levels.any { it.open }).graphicsLayer {
        val cover = levels.maxOf { it.cover }
        translationX = (if (rtl) 1f else -1f) * cover * size.width * 0.25f
        alpha = 1f - cover
    }
}

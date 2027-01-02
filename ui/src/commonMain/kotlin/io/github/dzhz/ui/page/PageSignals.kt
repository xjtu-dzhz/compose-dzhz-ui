package io.github.dzhz.ui.page

import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 随转场变化的页面信号（可见、转场中、要不要演入场）。
 *
 * 以终身不换的持有者往下传，值在快照状态里：变化时只有读 [value] 的地方重组。
 * 直接把 Boolean 当 Local 的值提供的话，值一变，下层每个子组合（页面插槽、懒列表的项、
 * BoxWithConstraints）下次重组都不能跳过，整页重跑——子组合按上层 Local 有没有变决定能否跳过。
 */
@Stable
class PageSignal(private val read: () -> Boolean) {
    /** 当前值；在组合里读会订阅变化。 */
    val value: Boolean get() = read()

    /** 只看一眼、不订阅：只在首次组合时有意义的判断（要不要演入场）用它。 */
    fun peek(): Boolean = Snapshot.withoutReadObservation { read() }

    companion object {
        val True = PageSignal { true }
        val False = PageSignal { false }
    }
}

/** 这一页的控件要不要各自错峰入场。整页一起放大进来时关掉，否则控件和页面不同步。 */
val LocalEnterAnimations = staticCompositionLocalOf { PageSignal.True }

/**
 * 这一页正随导航转场进出：常驻循环先停。页面画面不动，顶栏模糊和材质就沿用上一帧，不必逐帧重算。
 * 与可见性无关，[LocalPageVisible] 照旧。
 */
val LocalPageSettling = staticCompositionLocalOf { PageSignal.False }

/** 这一页已经出栈，正在演退场。开着的浮层这时就收，见 [io.github.dzhz.ui.overlay.OverlayLayer]。 */
internal val LocalPageLeaving = staticCompositionLocalOf { PageSignal.False }

/** 当前导航宿主（含外层）正在转场，被覆盖的底页也要推迟非必要的重活。 */
internal val LocalPageTransitionRunning = staticCompositionLocalOf { PageSignal.False }

/**
 * 所在页面此刻是否真的显示着。被别的页盖住、不是底栏当前那一格时为假：常驻动画停下，开着的面板和菜单跟着消失。
 * 由 [io.github.dzhz.ui.nav.PageHost] 和 [TabPageHost] 提供；自己写宿主的要自己给。
 */
val LocalPageVisible = staticCompositionLocalOf { PageSignal.True }

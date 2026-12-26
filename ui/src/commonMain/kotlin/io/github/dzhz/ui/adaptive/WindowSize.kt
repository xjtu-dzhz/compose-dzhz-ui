package io.github.dzhz.ui.adaptive

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.platform.smallestScreenWidthDp

/**
 * Material 3 WindowSizeClass 的最小版（不引 androidx.compose.material3.windowSizeClass 依赖）。
 *
 * 断点（dp）：
 * - Compact  < 600   手机竖屏
 * - Medium   600-839 手机横屏 / 折叠屏
 * - Expanded ≥ 840   平板 / 桌面 / 折叠屏展开
 *
 * 数据源是 **窗口**（`LocalWindowInfo.containerSize`）而不是
 * `LocalConfiguration.screenWidthDp`：后者在系统分屏 / 自由小窗下仍然报整屏宽度，
 * 于是小窗里的应用会按平板排版。
 */
@Immutable
enum class WindowSize { Compact, Medium, Expanded }

/**
 * 是否使用宽屏布局（侧栏 + 分屏）：
 * 宽 ≥ 840dp，或宽 ≥ 600dp 且接近方形/横置（高宽比 < 1.2）。
 *
 * 前提是**设备本身是平板**：最短边 ≥ 600dp（经典的 sw600dp 分界）。手机横过来宽也有
 * 七八百 dp，只看窗口宽度就会把横屏手机排成侧栏 + 分栏，高度只剩三百多 dp。
 * 这也防住了系统强制旋转、自由窗口之类的情况。折叠屏内屏最短边过 600，照常走宽屏。
 *
 * 不要直接调它做布局判断，读 [LocalIsWideLayout]——那一份在导航根部算好后向下提供，
 * 保证同一帧内所有页面拿到同一个结论。
 */
@Composable
fun calculateIsWideLayout(): Boolean {
    val windowInfo = LocalWindowInfo.current
    if (smallestScreenWidthDp() < 600) return false
    return with(LocalDensity.current) {
        val widthDp = windowInfo.containerSize.width.toDp()
        val heightDp = windowInfo.containerSize.height.toDp()
        val ratio = heightDp / widthDp
        widthDp >= 840.dp || (widthDp >= 600.dp && ratio < 1.2f)
    }
}

/**
 * 当前是否走宽屏布局。由 [io.github.dzhz.ui.glass.GlassWindow] 算一次后提供。
 *
 * 默认值 false：没被提供时（预览、单测）一律按手机排版，不会误判成平板。
 */
val LocalIsWideLayout = compositionLocalOf { false }

/** 语法糖：`isWideLayout()` 等价于读 [LocalIsWideLayout]。 */
@Composable
fun isWideLayout(): Boolean = LocalIsWideLayout.current

/**
 * 当前页面请求外壳临时隐藏底栏（例如手机横屏看平面图）：
 * 由应用的外壳提供状态并在为 true 时隐藏底栏；非壳内独立页为 null（无底栏可藏）。
 */
val LocalBottomBarHidden = compositionLocalOf<MutableState<Boolean>?> { null }

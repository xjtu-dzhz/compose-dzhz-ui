package io.github.dzhz.ui.theme

import androidx.compose.runtime.Composable

/** 平台能力：系统栏外观（状态栏 / 导航栏图标随主题明暗）。 */
@Composable
expect fun PlatformSystemBars(darkTheme: Boolean)

/**
 * 状态栏图标临时换成浅色：页面顶端铺着深色头图时用，[light] 变回 false 或离开组合时还给主题。
 * 没有状态栏的窗口忽略这项请求。
 */
@Composable
expect fun LightStatusBarIcons(light: Boolean)

package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 鸿蒙的触感、状态栏深浅、屏幕常亮、减少动画和防截屏都只有 ArkTS 那边叫得动，库里拿不到窗口。
 * 应用在自己的外壳里接好，经 [LocalSkikoWindow] 传进来；不传就没有触感，其余照常。
 */
internal actual fun defaultSkikoWindow(): SkikoWindow? = null

@Composable
internal actual fun systemReducesMotion(): Boolean = false

/** 遮不住系统截屏：要防截屏的页面，由外壳给窗口开隐私模式。 */
actual fun Modifier.sensitive(): Modifier = this

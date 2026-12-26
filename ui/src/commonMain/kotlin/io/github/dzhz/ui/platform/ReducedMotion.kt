package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable

/** 用户有没有在系统里打开「减弱动态效果」。安卓用动画时长表达同一件事，不在这里报。 */
@Composable
internal expect fun systemReducesMotion(): Boolean

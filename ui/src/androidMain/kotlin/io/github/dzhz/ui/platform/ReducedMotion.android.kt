package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable

/** 安卓的「移除动画」会把动画时长拨到 0，已经由 [io.github.dzhz.ui.motion.SystemMotion.scale] 带到。 */
@Composable
internal actual fun systemReducesMotion(): Boolean = false

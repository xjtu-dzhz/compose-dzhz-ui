package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable

/** 桌面的 Java 读不到系统的这个开关。 */
@Composable
internal actual fun systemReducesMotion(): Boolean = false

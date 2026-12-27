package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable

/** 鸿蒙：不截窗口，菜单面板保持不透明。 */
@Composable
actual fun rememberWindowSnapshot(capture: Boolean): WindowSnapshot? = null

package io.github.dzhz.ui.theme

import androidx.compose.runtime.Composable

/** 有的安卓横屏平板、折叠屏派发窗口边距时漏掉刘海那一块，这里补回来。别的平台什么都不做。 */
@Composable
internal expect fun CutoutFix()

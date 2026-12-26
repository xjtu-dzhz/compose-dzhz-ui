package io.github.dzhz.ui.background

import androidx.compose.ui.Modifier

/** null 表示这台设备跑不动着色器背景，画静态渐变；Modifier 是给系统的帧率提示，没有要提示的就是空的。 */
expect val shaderFrameRate: Modifier?

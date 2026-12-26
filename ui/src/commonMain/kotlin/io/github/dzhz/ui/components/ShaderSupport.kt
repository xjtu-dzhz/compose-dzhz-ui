package io.github.dzhz.ui.components

import androidx.compose.ui.Modifier

/** null 表示这台设备跑不动全屏着色器，改画静态渐变；Modifier 是给系统的帧率提示。 */
internal expect val liquidShaderFrameRate: Modifier?

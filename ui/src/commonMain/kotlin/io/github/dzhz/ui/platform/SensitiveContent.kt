package io.github.dzhz.ui.platform

import androidx.compose.ui.Modifier

/** 敏感内容。Android 使用区域保护，鸿蒙由宿主授权后请求窗口隐私模式，其他端原样返回。 */
expect fun Modifier.sensitive(): Modifier

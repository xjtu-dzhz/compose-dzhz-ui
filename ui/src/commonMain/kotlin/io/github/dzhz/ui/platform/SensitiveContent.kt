package io.github.dzhz.ui.platform

import androidx.compose.ui.Modifier

/** 敏感内容。Android 使用区域保护，鸿蒙停用组件快照，宿主可授权并委托窗口隐私管理，其他端原样返回。 */
expect fun Modifier.sensitive(): Modifier

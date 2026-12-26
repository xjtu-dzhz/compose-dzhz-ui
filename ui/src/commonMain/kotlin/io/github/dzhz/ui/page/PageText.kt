package io.github.dzhz.ui.page

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics

/**
 * 从语义树里读「看得见的文字」的人（应用里的助手、测试）遇到它就跳过整棵子树：
 * 预组合着、透明藏起的页，和被盖住的页，在语义树里照样有字。读屏软件不受影响。
 */
val PageTextExcluded = SemanticsPropertyKey<Boolean>("PageTextExcluded")

/** [excluded] 为真时这一块不算这页看得见的文字（见 [PageTextExcluded]）。 */
fun Modifier.excludeFromPageText(excluded: Boolean): Modifier = if (!excluded) this else semantics { this[PageTextExcluded] = true }

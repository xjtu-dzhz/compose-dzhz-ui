package io.github.dzhz.ui.markdown

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/** 排版自己要说的几句话，默认中文；应用放一份 [LocalMarkdownWords] 就整张换掉。 */
@Immutable
data class MarkdownWords(
    /** 图片没写说明时怎么称呼它。 */
    val picture: String = "图片",
    val pictureFailed: String = "加载失败，点开看原图",
    val tapToLoad: String = "点一下加载",
    val otherSite: String = "外部网站",
    val linkBlocked: String = "链接已拦截",
) {
    companion object {
        val English = MarkdownWords("Picture", "Failed to load, tap to open", "Tap to load", "external site", "link blocked")
    }
}

val LocalMarkdownWords = staticCompositionLocalOf { MarkdownWords() }

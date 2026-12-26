package io.github.dzhz.ui.nav

import top.yukonga.miuix.kmp.nav.core.NavKey

/** 应用里的一页。转场只要知道它叫什么：点开的那一块和打开的那一页按 [id] 对上。 */
interface PageRoute : NavKey {
    /** 同一页始终相同，带不带参数由应用定。 */
    val id: String
}

package io.github.dzhz.ui.nav

/** 测试用的几页。 */
internal sealed class TestPage(override val id: String) : PageRoute {
    data object Main : TestPage("main")
    data object Library : TestPage("library")
    data object Settings : TestPage("settings")
    data class Detail(val key: String) : TestPage("detail/$key")
}

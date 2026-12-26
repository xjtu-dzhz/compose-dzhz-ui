package io.github.dzhz.ui.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.url.URLSearchParams

/** `?id=button&lang=en&dark=1`；网站切换明暗时改地址里 `#` 后面那段，演示不用重新加载。 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalWasmJsInterop::class)
fun main() {
    val query = URLSearchParams(window.location.search.toJsString())
    var dark by mutableStateOf(query.get("dark") == "1")
    window.addEventListener("hashchange", { dark = window.location.hash == "#dark" })
    if (window.location.hash.isNotEmpty()) dark = window.location.hash == "#dark"
    ComposeViewport(document.getElementById("demo")!!) { WithDemoFont { DemoEmbed(query.get("id"), query.get("lang") == "en", dark) } }
}

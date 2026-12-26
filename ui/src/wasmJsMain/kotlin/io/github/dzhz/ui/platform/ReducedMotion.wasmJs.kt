package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.browser.window
import org.w3c.dom.events.Event

@Composable
internal actual fun systemReducesMotion(): Boolean {
    val query = remember { window.matchMedia("(prefers-reduced-motion: reduce)") }
    var on by remember { mutableStateOf(query.matches) }
    DisposableEffect(query) {
        val changed: (Event) -> Unit = { on = query.matches }
        query.addEventListener("change", changed)
        onDispose { query.removeEventListener("change", changed) }
    }
    return on
}

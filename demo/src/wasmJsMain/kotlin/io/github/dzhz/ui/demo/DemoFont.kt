package io.github.dzhz.ui.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.w3c.fetch.Response

/** 先把带来的中文小字体装好再显示画面；浏览器自己去下载要好几秒，那几秒里全是方框。装不上就照旧。 */
@OptIn(ExperimentalWasmJsInterop::class)
@Composable
internal fun WithDemoFont(content: @Composable () -> Unit) {
    val fonts = LocalFontFamilyResolver.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching {
            val answer: Response = window.fetch("demo-sc.ttf").await()
            val bytes: ArrayBuffer = answer.arrayBuffer().await()
            fonts.preload(FontFamily(Font("demo-sc", Int8Array(bytes).toByteArray())))
        }
        ready = true
    }
    if (ready) content()
}

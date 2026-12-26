// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/** 提供页面正文采样源；宿主仍须将 glassBackdrop 挂到唯一正文节点，并排除其消费者。 */
@Composable
fun ProvideGlassBackdrop(backdrop: GlassBackdrop, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop, content = content)
}

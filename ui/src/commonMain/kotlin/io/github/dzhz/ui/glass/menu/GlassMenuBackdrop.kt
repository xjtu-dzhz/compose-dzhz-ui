// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import io.github.dzhz.ui.glass.live.GlassBackdrop
import io.github.dzhz.ui.glass.live.glassBackdrop
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop

internal val LocalGlassMenuBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/**
 * 里面的菜单不采窗口：退回实色面板。页面里有 WebView、视频这类自己出帧的内容时用——
 * 采样要把整窗录进离屏层，WebView 被这样录会画成灰块、闪烁。
 */
@Composable
fun WithoutGlassMenuBackdrop(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassMenuBackdrop provides null, content = content)
}

/** 内容修饰符挂到所属窗口的内容根节点; 菜单自身（Popup 窗口或根部覆盖层 OverlayHost）不进入采样树。 */
@Composable
fun ProvideGlassMenuBackdrop(content: @Composable (Modifier) -> Unit) {
    ProvideGlassMenuBackdrop(isolateContent = true, content = content)
}

/**
 * isolateContent 为 false 时, 空闲窗口保留绘制指令而不强制整窗离屏。
 * 菜单及材质弹窗在实际消费期间恢复原分辨率离屏, 并保留所有父窗口源。
 * 此模式要求内容中的 Clear、DstIn 等目标混合在其所属组件内隔离。
 * 优先用于已核对的不透明静态页面根; 透明内容、缩放或分数位移须独立验证栅格化结果。
 * 不确定内容的合成要求时, 使用保留隔离的单参数入口。
 */
@Composable
fun ProvideGlassMenuBackdrop(
    isolateContent: Boolean,
    content: @Composable (Modifier) -> Unit,
) {
    val backdrop = rememberGlassBackdrop(parent = LocalGlassMenuBackdrop.current)
    SideEffect { backdrop.setIsolated(isolateContent) }
    CompositionLocalProvider(LocalGlassMenuBackdrop provides backdrop) {
        content(Modifier.glassBackdrop(backdrop))
    }
}

package io.github.dzhz.ui.glass

import io.github.dzhz.ui.adaptive.calculateIsWideLayout
import io.github.dzhz.ui.adaptive.LocalIsWideLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.glass.menu.LocalGlassMenuBackdrop
import io.github.dzhz.ui.glass.menu.ProvideGlassMenuBackdrop
import io.github.dzhz.ui.overlay.OverlayHost
import io.github.dzhz.ui.theme.ThemeRevealHost
import io.github.dzhz.ui.motion.LocalReducedEffects

/**
 * 窗口的根部：覆盖层宿主（菜单、抽屉、对话框画在里面）包着整窗采样源（菜单的毛玻璃取它）。
 *
 * 宽窄屏也在这里算好（[LocalIsWideLayout]），里面再给一次就以里面的为准。
 *
 * [glass]：页面用不用玻璃顶栏，见 [LocalGlassStyle]。软件渲染时菜单不采样，是实色面板。
 * [reducedEffects]：简化光效，见 [LocalReducedEffects]。切换主题的动画、弹窗都在页面外面，要从这里给。
 */
@Composable
fun GlassWindow(glass: Boolean, reducedEffects: Boolean = LocalReducedEffects.current, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReducedEffects provides reducedEffects) {
        ThemeRevealHost { OverlayHost {
            ProvideGlassMenuBackdrop(isolateContent = false) { source ->
                Box(Modifier.fillMaxSize().then(source)) {
                    CompositionLocalProvider(
                        LocalGlassStyle provides glass,
                        LocalIsWideLayout provides calculateIsWideLayout(),
                        LocalGlassMenuBackdrop provides LocalGlassMenuBackdrop.current.takeIf { glassEffectsSupported },
                        content = content,
                    )
                }
            }
        } }
    }
}

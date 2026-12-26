package io.github.dzhz.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.glass.live.GlassBackdrop
import io.github.dzhz.ui.glass.live.GlassBarSurface
import io.github.dzhz.ui.glass.live.LocalGlassDarkTheme
import io.github.dzhz.ui.glass.live.MobileBarRenderer
import io.github.dzhz.ui.glass.live.MobileBarSurface
import io.github.dzhz.ui.glass.live.glassBackdrop
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop

/** 用 [GlassBackdrop] 录下来的一页。 */
private class SampledPage(val backdrop: GlassBackdrop) : GlassPageBackdrop {
    override fun createBarBackdrop(): GlassBarBackdrop = SampledBar(backdrop)
    override fun recordInto(modifier: Modifier): Modifier = modifier.glassBackdrop(backdrop)
    override fun setStaticSnapshot(enabled: Boolean) = backdrop.setSharedSnapshot(enabled)
    override fun setBase(color: Color) {
        backdrop.base = color
    }
}

/** 底栏的采样源；各页登记了自己的正文层时，只采那几层。 */
private class SampledBar(val backdrop: GlassBackdrop) : MobileBarRenderer {
    override fun recordInto(modifier: Modifier): Modifier = modifier.glassBackdrop(backdrop)
    override fun asPageBackdrop(): GlassPageBackdrop = SampledPage(backdrop)
    override fun samplePage(page: GlassPageBackdrop) {
        page.liveSource()?.let(backdrop::addSubstitute)
    }
    override fun stopSamplingPage(page: GlassPageBackdrop) {
        page.liveSource()?.let(backdrop::removeSubstitute)
    }
    override fun setBase(color: Color) {
        backdrop.base = color
    }

    @Composable
    override fun Surface(dark: Boolean, content: @Composable (MobileBarSurface) -> Unit) {
        CompositionLocalProvider(LocalGlassDarkTheme provides dark) {
            GlassBarSurface(backdrop, dark, draw = content)
        }
    }
}

/**
 * 每页自己建一份（[rememberPageGlass] 里顺带创建）；这台设备画不出玻璃时为 null。
 *
 */
@Composable
fun rememberGlassPageBackdrop(parent: GlassPageBackdrop? = null): GlassPageBackdrop? {
    if (!glassBarSupported) return null
    val backdrop = rememberGlassBackdrop(parent = parent.liveSource())
    return remember(backdrop) { SampledPage(backdrop) }
}

/** 解回 [GlassBackdrop]，给直接用底层玻璃件的页面；null = 经典风格 / 没有采样源。 */
fun GlassPageBackdrop?.liveSource(): GlassBackdrop? = (this as? SampledPage)?.backdrop

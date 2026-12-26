package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import io.github.dzhz.ui.glass.live.GlassSwitch
import io.github.dzhz.ui.glass.live.GlassSwitchArt
import io.github.dzhz.ui.glass.live.GlassSwitchDefaults
import io.github.dzhz.ui.skin.LocalAppSkin
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.skin.drawSkinArt
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 开关。点一下或按住拖都能切；主题只换滑块上的图案和轨道颜色，手势、读屏、大小都不变。
 *
 * 要联网才生效的开关，等结果时传 [loading]：滑块换成转圈，这段时间点不动。
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val dark = LocalIsDarkTheme.current
    val tone = LocalSkinTone.current
    val thumb = LocalAppSkin.current?.switchThumb
    val primary = tone?.accent ?: DzhzTheme.colors.accent
    val colors = remember(tone, primary, dark) {
        val base = GlassSwitchDefaults.colors(primary, dark)
        if (tone == null) base else base.copy(uncheckedTrack = lerp(tone.background, tone.ink, if (tone.dark) 0.24f else 0.20f))
    }
    val art: GlassSwitchArt? = remember(thumb) {
        thumb?.let {
            { bounds, on ->
                val picture = if (on) it.on else it.off
                val w = bounds.height * 0.725f
                drawSkinArt(picture, Offset(bounds.center.x - w / 2f, bounds.center.y - w / picture.aspect / 2f), w)
            }
        }
    }
    GlassSwitch(checked, onCheckedChange, modifier, enabled, loading, dark, colors, art)
}

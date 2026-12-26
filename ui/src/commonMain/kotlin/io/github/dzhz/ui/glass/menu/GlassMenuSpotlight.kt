// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.glass.live.rememberGlassSpotlight

/** 光照特化和诊断由宿主提供, 不传播到其他组件。 */
@Composable
internal fun glassMenuSpotlight(
    interactive: Boolean,
    dark: Boolean,
    inputTarget: ((Offset, Boolean) -> LayoutCoordinates?)? = null,
): Pair<Modifier, (DrawScope.() -> Unit)?> =
    rememberGlassSpotlight(
        interactive = interactive,
        inputTarget = inputTarget,
        preset = SpotlightPreset.TranslucentLarge1,
        dark = dark,
        diffuse = LocalGlassMenuStyle.current.spotlightDiffuse,
        onDiagnostic = LocalGlassMenuDiagnostic.current ?: {},
    )

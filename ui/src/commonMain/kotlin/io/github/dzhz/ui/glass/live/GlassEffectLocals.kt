// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.compositionLocalOf

/** 统一控制 COUI 描边与内光晕, 不控制模糊、材质、跟手光或外投影。 */
val LocalGlassContourGlowEnabled = compositionLocalOf { true }

// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast

/** COUI 的 AGSL / Mesh 特效只在 Android 15 起开启。 */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.VANILLA_ICE_CREAM)
actual val glassEffectsSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

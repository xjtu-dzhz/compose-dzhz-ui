// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.ui.input.pointer.PointerEvent

// Compose 合成的 CANCEL 没有平台事件, 且将上一帧原地转为已消费的抬手。
internal fun PointerEvent.isGlassTouchCancelled(): Boolean =
    !isFromPlatform() && isSyntheticRelease()

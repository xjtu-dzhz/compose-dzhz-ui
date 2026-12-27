package io.github.dzhz.ui.overlay

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.layout

/** 弹层不一定画在发起处。把窗口的实时保护状态传到最终绘制位置。 */
internal interface OverlayPrivacy {
    val canDrawOverlay: Boolean
    val capturePermit: Any?
}

internal val LocalOverlayPrivacy = staticCompositionLocalOf<OverlayPrivacy?> { null }

/** 保留组合，避免弹层内的敏感节点因移出组合而反复释放和申请保护。 */
internal fun Modifier.guardOverlay(privacy: OverlayPrivacy?): Modifier {
    if (privacy == null) return this
    return layout { measurable, constraints ->
        val child = measurable.measure(constraints)
        layout(child.width, child.height) {
            if (privacy.canDrawOverlay) child.place(0, 0)
        }
    }.drawWithContent {
        if (privacy.canDrawOverlay) drawContent()
    }
}

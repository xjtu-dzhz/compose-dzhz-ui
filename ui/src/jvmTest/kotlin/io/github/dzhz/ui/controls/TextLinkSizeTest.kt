package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertTrue

/** [TextLink] 不画底，点按范围不能因此变小：至少 58×40 dp，和一颗小按钮一样大。 */
class TextLinkSizeTest {
    @Test
    fun touchPaddingKeepsAButtonSizedTarget() {
        for (fontScale in listOf(0.85f, 1f, 1.3f, 1.5f, 2f)) for (label in listOf("重试", "取消", "上一页", "恢复原文", "账号管理")) {
            val size = measure(label, fontScale)
            assertTrue(size.width >= 58 * 2 && size.height >= 40 * 2, "「$label」字号 $fontScale 倍只有 $size")
        }
    }

    private fun measure(label: String, fontScale: Float): IntSize {
        var size = IntSize.Zero
        val scene = ImageComposeScene(width = 1200, height = 600, density = Density(2f, fontScale)) {
            Column { TextLink(label, {}, Modifier.onSizeChanged { size = it }, contentPadding = TextLinkDefaults.TouchPadding) }
        }
        try {
            scene.render().close()
        } finally {
            scene.close()
        }
        return size
    }
}

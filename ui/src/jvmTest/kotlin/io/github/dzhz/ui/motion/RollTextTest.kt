package io.github.dzhz.ui.motion

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RollTextTest {
    @Test fun digitsAndWordsAreSplit() {
        assertEquals(listOf("2023", "年", "10", "月"), rollParts("2023年10月"))
        assertEquals(listOf("还有 ", "3", " 天"), rollParts("还有 3 天"))
        // 跨年时月份变小了，仍是往前走
        assertEquals(1, rollWay(rollParts("2023年12月"), rollParts("2024年1月")))
        assertEquals(1, rollWay(rollParts("9 项"), rollParts("10 项")))
        assertEquals(-1, rollWay(rollParts("128.50"), rollParts("96.90")))
    }

    /** 连着快点、位数增减、换成另一句话，最后都停在最新的那句。 */
    @Test fun rollTextSettlesOnTheLatest() {
        var text by mutableStateOf("2023年9月")
        InputScene.run(InputProfile.Touch, { RollText(text) }) {
            for (next in listOf("2023年10月", "2023年11月", "2024年1月", "2023年12月")) { text = next; advance(60) }
            advance(1500)
            assertNotNull(find("2023年12月"))
            text = "已完成"; advance(1200)
            assertNotNull(find("已完成"))
            assertNull(find("2023年12月"))
            text = "2023年8月"; advance(1200)
            assertNotNull(find("2023年8月"))
        }
    }
}

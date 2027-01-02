package io.github.dzhz.ui.lists

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class InsightPanelTest {
    /** 展开筛选时面板的底边一直贴着结果，不会慢半拍把结果切掉。 */
    @Test fun panelKeepsUpWithItsFilters() = InputScene.run(InputProfile.Touch, {
        Column {
            InsightPanel("建议", controls = { InsightContextLine("二楼南区", filters = { Box(Modifier.height(160.dp)) }) }) { Text("结果") }
            Text("下面")
        }
    }) {
        fun top(label: String) = assertNotNull(findNode(label)).positionInRoot.y
        advance(300)
        val start = top("结果")
        val gap = top("下面") - start
        val at = assertNotNull(find("调整"))
        touchDown(at); touchUp(at)
        repeat(60) {
            frame()
            assertEquals(gap, top("下面") - top("结果"), 1.5f, "第 $it 帧")
        }
        assertTrue(top("结果") - start > 150f, "筛选没有展开")
    }
}

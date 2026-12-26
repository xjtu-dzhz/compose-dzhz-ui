package io.github.dzhz.ui.motion

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerType
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.lists.NewsRow
import io.github.dzhz.ui.lists.rowGroup
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertTrue

class SpeedBlurTest {
    /** 甩起来、停下、反着甩，列表照常滚，画面不出错。 */
    @Test fun speedBlurDoesNotGetInTheWay() {
        val list = LazyListState()
        InputScene.run(InputProfile.Touch, {
            LazyColumn(Modifier.fillMaxSize().speedBlur(list), list) {
                rowGroup("今天", List(200) { it }, { it }) { i, _ -> Column { NewsRow("第 $i 条", "通知中心", {}, unread = i % 2 == 0) } }
            }
        }) {
            drag(Offset(200f, 700f), Offset(200f, 100f), PointerType.Touch)
            val there = list.firstVisibleItemIndex
            assertTrue(there > 5)
            drag(Offset(200f, 100f), Offset(200f, 700f), PointerType.Touch)
            assertTrue(list.firstVisibleItemIndex < there)
        }
    }
}

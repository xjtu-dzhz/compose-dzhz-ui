package io.github.dzhz.ui.controls

import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 地方窄、字又长时，该省略的是字。 */
class NarrowTextTest {
    private var tail = Rect.Zero

    @Composable private fun Tail() = Box(Modifier.size(16.dp).background(Color.Red).onGloballyPositioned { tail = it.boundsInRoot() })

    @Test fun longChipKeepsItsArrow() = InputScene.run(InputProfile.Touch, {
        AppFilterChip(false, {}, "长".repeat(20), Modifier.width(220.dp), trailingIcon = { Tail() })
    }) {
        assertEquals(16f, tail.width)
        assertTrue(tail.right <= 220f - 14f + 0.5f, "$tail")
    }

    /** 能横滑的一排里不限宽，字和箭头都得完整。 */
    @Test fun chipInAScrollingRowShowsItsWholeName() = InputScene.run(InputProfile.Touch, {
        Row(Modifier.horizontalScroll(rememberScrollState())) { AppFilterChip(false, {}, "四个汉字", trailingIcon = { Tail() }) }
    }) {
        assertEquals(16f, tail.width)
        assertTrue(tail.left > 14f + 40f, "名字被挤没了：$tail")
    }

    @Test fun pickedChipIsScrolledIntoView() = InputScene.run(InputProfile.Touch, {
        // 桌面测试里没有玻璃，走的是普通胶囊那一排
        AppChipTabRow(List(12) { "第 $it 类" }, "第 10 类", {}, { it })
    }) {
        advance(300)
        assertTrue(assertNotNull(find("第 10 类")).x in 0f..400f, "${find("第 10 类")}")
    }

    @Test fun likeButtonSaysWhatTheNumberIs() = InputScene.run(InputProfile.Touch, { LikeButton(true, 3, {}) }) { assertNotNull(find("赞 3")) }

    @Test fun repeatedCategoryIsShownOnce() {
        var options by mutableStateOf(listOf("全部", "未读"))
        InputScene.run(InputProfile.Touch, { AppChipTabRow(options, "全部", {}, { it }) }) {
            val alone = assertNotNull(find("未读"))
            options = listOf("全部", "全部", "未读")
            advance(300)
            assertEquals(alone, find("未读"))
        }
    }

    /** 系统字号调到两倍，角标跟着长高，数字不被切掉。 */
    @Test fun badgeGrowsWithTheFontSize() {
        var height = 0f
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) { CountBadge(8, Modifier.onGloballyPositioned { height = it.boundsInRoot().height }) }
        }) { assertTrue(height >= 19f, "$height") }
    }
}

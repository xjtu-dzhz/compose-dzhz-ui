package io.github.dzhz.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.BackButton
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GlassPageTopAppBarTitleTest {
    @Test fun expandedTitlesFitOneLine() {
        for (title in listOf("用户协议与免责声明", "WebDAV 云端备份")) {
            checkTitle(title, width = 366)
        }
    }

    @Test fun pinnedTitlesCanShrinkBelow18SpBesideActions() {
        // 返回键和右侧操作占位后只剩 136 dp，默认 18 sp 和自定义 24 sp 都需要缩小。
        for (size in listOf(null, 24.sp)) {
            checkTitle("用户协议与免责声明", width = 320, pinned = true, titleSize = size, actionsWidth = 96)
        }
    }

    @Test fun ellipsizedTitleKeepsFullDescription() {
        checkTitle("用户协议与免责声明".repeat(4), width = 320, ellipsized = true)
    }

    private fun checkTitle(
        title: String,
        width: Int,
        pinned: Boolean = false,
        titleSize: TextUnit? = null,
        actionsWidth: Int = 0,
        ellipsized: Boolean = false,
    ) = InputScene.run(InputProfile.Touch, {
        Box(Modifier.width(width.dp)) {
            GlassPageTopAppBar(
                title = title,
                pinned = pinned,
                titleSize = titleSize,
                scrollBehavior = rememberGlassTopAppBarScrollBehavior(),
                navigationIcon = { BackButton(onClick = {}) },
                actions = { Spacer(Modifier.width(actionsWidth.dp)) },
            )
        }
    }) {
        val node = assertNotNull(findNode(title))
        // Text 语义始终保留原文，必须分别检查内容描述和实际绘制的文本布局。
        assertEquals(listOf(title), node.config.getOrNull(SemanticsProperties.ContentDescription))
        val readLayout = assertNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        val results = mutableListOf<TextLayoutResult>()
        assertTrue(readLayout(results))
        val layout = results.single()
        assertEquals(1, layout.lineCount)
        assertEquals(ellipsized, layout.isLineEllipsized(0), "$title ($width dp, titleSize=$titleSize)")
        if (!ellipsized) assertEquals(title.length, layout.getLineEnd(0, visibleEnd = true))
    }
}

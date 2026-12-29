package io.github.dzhz.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.DecoratedText
import io.github.dzhz.ui.controls.LocalTextDecorator
import io.github.dzhz.ui.controls.TextDecorator
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 场景 400×800。 */
class RoundDialogTest {
    private var show by mutableStateOf(true)
    private var deleted = 0

    @Test fun sitsInTheMiddleSlightlyLow() = scene {
        val top = assertNotNull(find("删除待办")).y
        val bottom = assertNotNull(find("删除")).y
        assertTrue((top + bottom) / 2f in 400f..470f, "中心在 ${(top + bottom) / 2f}")
    }

    @Test fun tapOutsideCloses() = scene {
        tap(Offset(200f, 60f))
        assertEquals(false, show)
        assertNull(find("删除待办"))
    }

    @Test fun tapInsideDoesNot() = scene {
        tap(assertNotNull(find("删除待办")))
        assertEquals(true, show)
        tap(assertNotNull(find("删除")))
        assertEquals(1, deleted)
    }

    @Test fun lockedDialogIgnoresOutside() = scene(allowDismiss = false) {
        tap(Offset(200f, 60f))
        assertEquals(true, show)
    }

    @Test fun largeActionsBorrowWidthThenStackAndWrap() {
        var width by mutableStateOf(300.dp)
        var label by mutableStateOf("同意并切换")
        var confirm: TextLayoutResult? = null
        val observer = object : TextDecorator {
            override fun decorate(text: String) = DecoratedText(AnnotatedString(text), drawOverlay = { layout, _ ->
                if (text == label) confirm = layout
            })
        }
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f), LocalTextDecorator provides observer) {
                Box(Modifier.width(width)) {
                    DialogButtons(label, { deleted++ }, cancel = "取消")
                }
            }
        }) {
            assertEquals(assertNotNull(find("取消")).y, assertNotNull(find(label)).y)
            assertEquals(1, assertNotNull(confirm).lineCount)
            assertFalse(assertNotNull(confirm).hasVisualOverflow)
            width = 180.dp
            advance(400)
            assertTrue(assertNotNull(find(label)).y - assertNotNull(find("取消")).y >= 52f)
            label = "同意并切换到新的检测模式"
            advance(400)
            assertTrue(assertNotNull(confirm).lineCount > 1)
            assertFalse(assertNotNull(confirm).hasVisualOverflow)
            tap(assertNotNull(find(label)))
            assertEquals(1, deleted)
        }
    }

    @Test fun stackedActionsStayReachableInShortWindows() {
        val label = "同意并切换到新的检测模式"
        for (outerScroll in listOf(false, true)) {
            var confirmed = 0
            var cancelled = 0
            InputScene.run(InputProfile.Touch, {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val viewport = Modifier.size(180.dp, 80.dp)
                        Column(if (outerScroll) viewport.verticalScroll(rememberScrollState()) else viewport) {
                            DialogButtons(label, { confirmed++ }, cancel = "取消", onCancel = { cancelled++ })
                        }
                    }
                }
            }) {
                tap(assertNotNull(find("取消")))
                assertEquals(1, cancelled)
                drag(Offset(200f, 410f), Offset(200f, 250f), PointerType.Touch)
                assertEquals(0, confirmed)
                val target = assertNotNull(find(label))
                // 按钮区位于 y = 360..440，确认文字应已滚入可见范围。
                assertTrue(target.y in 360f..440f, "确认按钮中心在 ${target.y}")
                tap(target)
                assertEquals(1, confirmed)
                assertEquals(1, cancelled)
            }
        }
    }

    private fun InputScene.tap(at: Offset) { touchDown(at); touchUp(at); advance(600) }

    private fun scene(allowDismiss: Boolean = true, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        OverlayHost {
            Box(Modifier.fillMaxSize())
            RoundDialog(show, { show = false }, "删除待办", "删除后无法恢复", allowDismiss) {
                DialogButtons("删除", { deleted++ }, cancel = "取消", onCancel = { show = false }, danger = true)
            }
        }
    }) { advance(600); test() }
}

package io.github.dzhz.ui.nav

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

/** 页面外壳：转场途中的页不接触摸，被盖住的页算看不见。 */
class PageHostTest {
    private val stack = navBackStackOf(TestPage.Main)
    private var pressed = 0
    private var rootVisible = PageSignal.False
    private var pageVisible = PageSignal.False

    @AfterTest fun reset() = ExpandOrigins.clear()

    private fun open(page: TestPage) { ExpandOrigins.onPush(page, stack.size == 1); stack.add(page) }

    private fun scene(test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        PageHost(stack, { if (stack.size > 1) stack.removeAt(stack.lastIndex) }) { expand ->
            rootPage<TestPage.Main>(stack) { rootVisible = LocalPageVisible.current; Box(Modifier.fillMaxSize()) }
            page<TestPage.Library>(expand(TestPage.Library::class)) {
                pageVisible = LocalPageVisible.current
                Box(Modifier.fillMaxSize()) { Box(Modifier.offset(100.dp, 300.dp).size(200.dp).clickable { pressed++ }) }
            }
            page<TestPage.Settings>(expand(TestPage.Settings::class)) { Box(Modifier.fillMaxSize()) }
        }
    }, { advance(200); test() })

    private fun InputScene.tap() { touchDown(Offset(200f, 400f)); touchUp(Offset(200f, 400f)) }

    @Test fun pagesInMotionTakeNoTouches() = scene {
        open(TestPage.Library)
        frame(); frame()
        tap()
        assertEquals(0, pressed, "还在进来就点中了")
        advance(1500)
        tap()
        assertEquals(1, pressed)
        stack.removeAt(stack.lastIndex)
        frame(); frame()
        tap()
        assertEquals(1, pressed, "正在退出还点得中")
    }

    @Test fun coveredPagesAreNotVisible() = scene {
        assertEquals(true, rootVisible.value)
        open(TestPage.Library)
        advance(1500)
        assertEquals(false to true, rootVisible.value to pageVisible.value)
        open(TestPage.Settings)
        advance(1500)
        assertEquals(false, pageVisible.value)
        stack.removeAt(stack.lastIndex)
        advance(1500)
        assertEquals(true, pageVisible.value)
        stack.removeAt(stack.lastIndex)
        advance(1500)
        assertEquals(true, rootVisible.value)
    }
}

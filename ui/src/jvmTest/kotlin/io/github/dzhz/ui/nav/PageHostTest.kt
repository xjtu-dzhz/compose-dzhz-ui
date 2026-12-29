package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import io.github.dzhz.ui.platform.LocalWindowCornerRadiusPx
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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

    @Test fun nestedHostDrawsOneCoverAndHandsItBack() {
        val outer = navBackStackOf(TestPage.Main)
        var covers = 0
        var launch: (() -> Unit)? = null
        val corner = mutableStateOf(42f)
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalWindowCornerRadiusPx provides corner.value) {
                PageHost(outer, {}) {
                    rootPage<TestPage.Main>(outer) {
                        PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                            rootPage<TestPage.Main>(stack) {
                                val origin = rememberHeaderZoomOrigin(RoundedCornerShape(26.dp), 320.dp) { modifier, _ ->
                                    DisposableEffect(Unit) {
                                        covers++
                                        onDispose { covers-- }
                                    }
                                    Box(modifier)
                                }
                                Box(Modifier.size(160.dp).then(origin.modifier))
                                launch = { origin.open(TestPage.Library) { open(TestPage.Library) } }
                            }
                            page<TestPage.Library>(expand(TestPage.Library::class)) { Box(Modifier.fillMaxSize()) }
                        }
                    }
                }
            }
        }) {
            advance(200)
            assertNotNull(launch)()
            advance(96)
            assertEquals(1, covers)
            advance(1500)
            corner.value = 0f
            advance(100)
            assertEquals(2, stack.size)
            stack.removeAt(stack.lastIndex)
            advance(96)
            assertEquals(1, covers)
            advance(1500)
            assertEquals(0, covers)
            assertNull(ExpandOrigins.contentTransition.value)
        }
    }

    @Test fun reducedMotionSkipsTheOriginButStillOpensThePage() {
        val reduced = mutableStateOf(true)
        lateinit var origin: ZoomOrigin
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalReducedEffects provides reduced.value) {
                origin = rememberZoomOrigin(18.dp)
                Box(Modifier.size(120.dp).then(origin.modifier))
            }
        }) {
            advance(100)
            origin.open(TestPage.Library) { open(TestPage.Library) }
            assertEquals(2, stack.size)
            assertNull(ExpandOrigins.originOf(TestPage.Library::class))
            stack.removeAt(stack.lastIndex)
            reduced.value = false
            advance(100)
            origin.open(TestPage.Library) { open(TestPage.Library) }
            assertNotNull(ExpandOrigins.originOf(TestPage.Library::class))
        }
    }

    @Test fun pushingDuringCancelledBackKeepsTheCardPageVisibleAndInteractive() {
        val dispatcher = NavigationEventDispatcher()
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        val input = DirectNavigationEventInput().also(dispatcher::addInput)
        lateinit var card: ZoomOrigin
        try {
            InputScene.run(InputProfile.Touch, {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                    PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                        rootPage<TestPage.Main>(stack) {
                            card = rememberZoomOrigin(24.dp)
                            Box(Modifier.offset(16.dp, 120.dp).size(174.dp).then(card.modifier).background(Color.Blue))
                        }
                        page<TestPage.Library>(expand(TestPage.Library::class)) {
                            Box(Modifier.fillMaxSize().background(Color.Green).clickable { pressed++ })
                        }
                        page<TestPage.Settings>(expand(TestPage.Settings::class)) {
                            Box(Modifier.fillMaxSize().background(Color.Red))
                        }
                    }
                }
            }) {
                card.open(TestPage.Library) { open(TestPage.Library) }
                advance(1200)
                input.backStarted(NavigationEvent(touchY = 400f))
                for (step in 1..12) {
                    input.backProgressed(NavigationEvent(progress = 0.82f * step / 12, touchY = 400f))
                    frame()
                }
                repeat(3) { frame() }
                assertEquals(true, ExpandOrigins.contentTransition.value?.held)
                input.backCancelled()
                repeat(12) { frame() }
                open(TestPage.Settings)
                advance(950)
                stack.removeAt(stack.lastIndex)
                advance(1200)
                assertEquals(TestPage.Library, stack.last())
                // 栈顶没变也可能一片空白，核对屏幕中心的实际像素（BGRA）和点击。
                val center = (400 * 400 + 200) * 4
                val pixels = framePixels()
                assertEquals(listOf(0, 255, 0, 255), List(4) { pixels[center + it].toInt() and 255 })
                tap()
                assertEquals(1, pressed)
            }
        } finally {
            dispatcher.dispose()
        }
    }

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

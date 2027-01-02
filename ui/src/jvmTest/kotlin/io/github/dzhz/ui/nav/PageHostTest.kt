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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.overlay.OverlayHost
import io.github.dzhz.ui.overlay.OverlayHostState
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.overlay.rememberOverlayHost
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import io.github.dzhz.ui.platform.LocalWindowCornerRadiusPx
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope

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

    @Test fun cardUsesAnimatedCornersWithoutHostClip() {
        lateinit var origin: ZoomOrigin
        var clipChecks = 0
        var sample: Rect? = null
        val transition = object : PageTransition by expandFromOrigin(TestPage.Library::class, 40f) {
            override fun handlesCornerClip(scope: NavTransitionScope): Boolean {
                clipChecks++
                return false
            }
        }
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, { stack.removeAt(stack.lastIndex) }, Modifier.drawBehind {
                sample = ExpandOrigins.contentTransition.value?.takeIf { it.grown in 0.45f..0.8f }?.window
            }, screenCornerPx = 40f) {
                rootPage<TestPage.Main>(stack) {
                    origin = rememberZoomOrigin(24.dp)
                    Box(Modifier.fillMaxSize().background(Color.Red)) {
                        Box(Modifier.offset(64.dp, 160.dp).size(160.dp).then(origin.modifier))
                    }
                }
                page<TestPage.Library>(transition) { Box(Modifier.fillMaxSize().background(Color.Green)) }
            }
        }) {
            advance(100)
            origin.open(TestPage.Library) { open(TestPage.Library) }
            var sampled = false
            repeat(35) {
                val pixels = framePixels()
                val window = sample ?: return@repeat
                val center = (window.center.y.toInt() * 400 + window.center.x.toInt()) * 4
                val corner = ((window.top.toInt() + 2) * 400 + window.left.toInt() + 2) * 4
                assertTrue((pixels[center + 1].toInt() and 255) > 240, "详情页中间应为绿色")
                assertTrue((pixels[corner + 1].toInt() and 255) < 32, "窗口圆角外应透出底页")
                sampled = true
            }
            assertTrue(sampled)
            advance(600)
            stack.removeAt(stack.lastIndex)
            advance(1000)
            assertEquals(0, clipChecks, "卡片自带动画圆角，无需宿主再次检查静态裁剪")
        }
    }

    @Test fun transparentHeaderStopsLayoutAndComesBackOnReversal() {
        lateinit var origin: ZoomOrigin
        var compositions = 0
        var measures = 0
        var sample: Offset? = null
        var grown = 0f
        InputScene.run(InputProfile.Touch, {
            // framePixels 在取回像素之后还会推进协程，按实际画这一帧时的位置取色。
            PageHost(stack, { stack.removeAt(stack.lastIndex) }, Modifier.drawBehind {
                val live = ExpandOrigins.contentTransition.value
                sample = if (live != null && live.popping && !live.ending && live.overlayReady) {
                    grown = live.grown
                    Offset(live.window.center.x, live.window.top + 32f)
                } else null
            }) { expand ->
                rootPage<TestPage.Main>(stack) {
                    origin = rememberHeaderZoomOrigin(RoundedCornerShape(26.dp), 320.dp) { modifier, _ ->
                        SideEffect { compositions++ }
                        // 在头图的尺寸变换外计数，内层文字即使约束没变也能看见重复测量。
                        Box(Modifier.layout { measurable, constraints ->
                            measures++
                            val child = measurable.measure(constraints)
                            layout(child.width, child.height) { child.place(0, 0) }
                        }.then(modifier).background(Color.Red))
                    }
                    // 根页面把整屏最小约束传给直接子项，先用容器接住，封面才是 160 × 160。
                    Box(Modifier.fillMaxSize()) { Box(Modifier.size(160.dp).then(origin.modifier)) }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Black))
                }
            }
        }) {
            origin.open(TestPage.Library) { open(TestPage.Library) }
            for (i in 1..30) {
                frame()
                if ((ExpandOrigins.contentTransition.value?.grown ?: 0f) >= 0.7f) break
            }
            val opening = assertNotNull(ExpandOrigins.contentTransition.value)
            assertEquals(0f, CardZoom.headerAlpha(opening.grown))
            assertTrue(measures > 0 && compositions > 0)
            val measured = measures
            val composed = compositions
            repeat(6) { frame() }
            assertTrue(!opening.ending && opening === ExpandOrigins.contentTransition.value)
            val extraMeasures = measures - measured
            val extraCompositions = compositions - composed

            stack.removeAt(stack.lastIndex)
            var seen = 0
            repeat(36) {
                val pixels = framePixels()
                val at = sample ?: return@repeat
                if (grown < 0.18f || CardZoom.headerAlpha(grown) < 0.04f) return@repeat
                // 转向后的每个可见帧都应在黑色详情上看到红色封面，包括刚恢复测量的第一帧。
                val pixel = (at.y.toInt() * 400 + at.x.toInt()) * 4
                val red = pixels[pixel + 2].toInt() and 255
                val green = pixels[pixel + 1].toInt() and 255
                assertTrue(red > green, "头图未恢复，进度 $grown，坐标 $at，红 $red 绿 $green")
                seen++
            }
            assertTrue(seen > 0)
            assertEquals(0, extraMeasures, "透明期间不应继续测量头图")
            assertEquals(0, extraCompositions, "头图进度停在 1 时不应继续重组")
        }
    }

    @Test fun landingSpringDoesNotRemeasureAnInvisibleCoverAfterHandoff() {
        lateinit var origin: ZoomOrigin
        var measures = 0
        InputScene.run(InputProfile.Touch, {
            PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                rootPage<TestPage.Main>(stack) {
                    origin = rememberHeaderZoomOrigin(RoundedCornerShape(24.dp), 300.dp) { modifier, _ ->
                        Box(Modifier.layout { measurable, constraints ->
                            measures++
                            val child = measurable.measure(constraints)
                            layout(child.width, child.height) { child.place(0, 0) }
                        }.then(modifier).background(Color.Red))
                    }
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.offset(24.dp, 160.dp).size(160.dp).then(origin.modifier).background(Color.Red))
                    }
                }
                page<TestPage.Library>(expand(TestPage.Library::class)) {
                    Box(Modifier.fillMaxSize().background(Color.Black))
                }
            }
        }) {
            advance(100)
            origin.open(TestPage.Library) { open(TestPage.Library) }
            advance(700)
            measures = 0
            stack.removeAt(stack.lastIndex)
            var quietFrames = 0
            var baseline = 0
            repeat(85) {
                frame(8)
                val live = ExpandOrigins.contentTransition.value
                if (live != null && live.returningToCard && live.moving && !live.ending &&
                    live.origin.landing != null && live.standIn == 0f && CardZoom.headerAlpha(live.grown) > 0f
                ) {
                    if (++quietFrames <= 2) baseline = measures else assertEquals(baseline, measures)
                }
            }
            assertTrue(baseline > 0, "返回时封面应当显示过")
            assertTrue(quietFrames >= 4, "原卡接手后弹簧仍应继续收尾")
            assertEquals(1, stack.size)
        }
    }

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

    /** 弹窗里点「退出」：弹窗和页面一起走，不等页面演完退场才开始淡。 */
    @Test fun dialogLeavesTogetherWithItsPage() {
        lateinit var host: OverlayHostState
        var present = false
        InputScene.run(InputProfile.Touch, {
            OverlayHost {
                host = checkNotNull(rememberOverlayHost())
                PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                    rootPage<TestPage.Main>(stack) { Box(Modifier.fillMaxSize()) }
                    page<TestPage.Library>(expand(TestPage.Library::class)) {
                        DisposableEffect(Unit) { present = true; onDispose { present = false } }
                        RoundDialog(show = true, {}, "暂停") { Box(Modifier.size(80.dp)) }
                    }
                }
            }
        }) {
            advance(200)
            open(TestPage.Library)
            advance(1500)
            assertTrue(host.blocking)
            stack.removeAt(stack.lastIndex)
            repeat(4) { frame() }
            assertTrue(present, "页面还在退场")
            assertEquals(false, host.blocking, "弹窗还完整地开着")
            advance(1500)
            assertEquals(false, host.hasVisibleOverlayLayer)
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

    @Test fun coveredRootIgnoresChangesHigherInTheStack() = scene {
        open(TestPage.Library)
        advance(1500)
        val observer = SnapshotStateObserver { it() }
        observer.start()
        try {
            var invalidations = 0
            observer.observeReads(Unit, { invalidations++ }) {
                assertEquals(false, rootVisible.value)
            }
            open(TestPage.Settings)
            advance(1500)
            assertEquals(0, invalidations)
        } finally {
            observer.stop()
            observer.clear()
        }
        stack.removeAt(stack.lastIndex)
        advance(1500)
        stack.removeAt(stack.lastIndex)
        frame()
        assertEquals(false, rootVisible.value)
        advance(1500)
        assertEquals(true, rootVisible.value)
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

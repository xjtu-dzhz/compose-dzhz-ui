package io.github.dzhz.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.overlay.OverlayHost
import io.github.dzhz.ui.overlay.OverlayLayer
import io.github.dzhz.ui.page.AppPageScaffold
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 往后退：标了要退的内容绕页面中心一起缩，其余不动；回来以后原样。页面 400×800。 */
@OptIn(ExperimentalComposeUiApi::class)
class PageRecedeTest {
    @Test fun aRepeatedFrameReusesItsClipAndMatrixWithoutSnappingSubpixels() {
        val layers = CardLayers()
        val rect = Rect(0.1f, 0.2f, 1279.9f, 2831.8f)
        val clip = layers.clipAt(rect, 96f)
        val transform = assertNotNull(layers.transform(0.9999f, rect.topLeft))
        assertNull(layers.transform(1f, Offset.Zero))
        assertSame(clip, layers.clipAt(rect, 96f))
        assertSame(transform, layers.transform(0.9999f, rect.topLeft))
        assertNotSame(clip, layers.clipAt(rect, 95.999f))
        val moved = rect.translate(Offset(0.01f, 0f))
        assertNotSame(layers.clipAt(rect, 96f), layers.clipAt(moved, 96f))
        assertNotSame(transform, layers.transform(0.9999f, moved.topLeft))
        assertNotSame(layers.transform(0.9999f, moved.topLeft), layers.transform(0.99999f, moved.topLeft))
    }

    @Test fun pageAndBackdropRetainOnlyTheirExactBlur() {
        val layers = CardLayers()
        val behind = layers.behindBlur(32f)
        val page = layers.pageBlur(26f)
        assertSame(behind, layers.behindBlur(32f))
        assertNotSame(behind, layers.behindBlur(32.0001f))
        assertSame(page, layers.pageBlur(26f))
        assertNotSame(page, layers.pageBlur(26.0001f))
        assertNotSame(behind, layers.behindBlur(32f))
    }

    @Test fun quantizedBlurUsesFixedBucketsMonotonically() {
        val allowed = (listOf(0.dp) + Recede.BLUR_BUCKETS).toSet()
        assertEquals(0.dp, Recede.quantizedBlur(0f))
        assertEquals(24.dp, Recede.quantizedBlur(1f))
        var prev = -1f
        val seen = mutableSetOf<androidx.compose.ui.unit.Dp>()
        for (step in 0..200) {
            val behind = step / 200f
            val q = Recede.quantizedBlur(behind)
            assertTrue(q in allowed, "Unexpected bucket $q at behind=$behind")
            assertTrue(q.value >= prev, "Non-monotonic $q < $prev at behind=$behind")
            prev = q.value
            seen += q
        }
        assertTrue(seen.containsAll(Recede.BLUR_BUCKETS), "Expected all buckets to be reachable, saw=$seen")
    }

    @Test fun popBehindCacheActivatesOnlyDuringNonHeldOpaquePopAwayFromOrigin() {
        val prev = ExpandOrigins.cachePopBehindLayer
        try {
            ExpandOrigins.clear()
            ExpandOrigins.cachePopBehindLayer = false
            val origin = ExpandOrigins.Origin(armedBounds = Rect(16f, 200f, 216f, 400f), cornerPx = 24f)
            val full = androidx.compose.ui.geometry.Size(1080f, 2400f)
            val popTx = ExpandOrigins.ContentTransition(origin, 0.8f, full, popping = true, motion = CardMotion(Rect(0f, 0f, 1080f, 2400f)))
            assertEquals(false, ExpandOrigins.shouldCachePopBehind(origin, popTx, transparent = false))

            ExpandOrigins.cachePopBehindLayer = true
            val openTx = ExpandOrigins.ContentTransition(origin, 0.5f, full, popping = false, motion = CardMotion(Rect(0f, 0f, 1080f, 2400f)))
            assertEquals(false, ExpandOrigins.shouldCachePopBehind(origin, openTx, transparent = false))
            assertTrue(ExpandOrigins.shouldCachePopBehind(origin, popTx, transparent = false))

            // 手指按住拖动时不启用静态缓存
            popTx.held = true
            assertEquals(false, ExpandOrigins.shouldCachePopBehind(origin, popTx, transparent = false))
            popTx.held = false
            assertTrue(ExpandOrigins.shouldCachePopBehind(origin, popTx, transparent = false))

            // 透明详情页永不启用静态底页缓存
            assertEquals(false, ExpandOrigins.shouldCachePopBehind(origin, popTx, transparent = true))

            // 进入落位交接区（away < 1f）时切回实时渲染
            popTx.motion.advance(100_000_000L, Rect(16f, 200f, 216f, 400f), CardMotion.Mode.Pop, scale = 0f)
            assertEquals(false, ExpandOrigins.shouldCachePopBehind(origin, popTx, transparent = false))
        } finally {
            ExpandOrigins.cachePopBehindLayer = prev
            ExpandOrigins.clear()
        }
    }

    @Test fun blurCrossfadeAlphaIsMonotonicAndBounded() {
        assertEquals(0f, Recede.blurCrossfadeAlpha(0f))
        assertEquals(0f, Recede.blurCrossfadeAlpha(0.04f))
        assertEquals(1f, Recede.blurCrossfadeAlpha(0.92f))
        assertEquals(1f, Recede.blurCrossfadeAlpha(1f))
        var prev = -1f
        var sawMid = false
        for (step in 0..200) {
            val behind = step / 200f
            val a = Recede.blurCrossfadeAlpha(behind)
            assertTrue(a in 0f..1f, "Out of bounds alpha=$a at behind=$behind")
            assertTrue(a >= prev, "Non-monotonic alpha=$a < $prev at behind=$behind")
            if (a > 0f && a < 1f) sawMid = true
            prev = a
        }
        assertTrue(sawMid, "Expected intermediate crossfade alphas in (0, 1)")
    }

    @Test fun preblurBehindActivatesOnlyForRootNonTransparentTransitions() {
        val prev = ExpandOrigins.preblurBehindEnabled
        try {
            ExpandOrigins.clear()
            val origin = ExpandOrigins.Origin(armedBounds = Rect(16f, 200f, 216f, 400f), cornerPx = 24f)
            val full = androidx.compose.ui.geometry.Size(1080f, 2400f)
            val openTx = ExpandOrigins.ContentTransition(origin, 0.5f, full, popping = false, motion = CardMotion(Rect(0f, 0f, 1080f, 2400f)))
            val popTx = ExpandOrigins.ContentTransition(origin, 0.8f, full, popping = true, motion = CardMotion(Rect(0f, 0f, 1080f, 2400f)))

            // 开关关闭时永不启用
            ExpandOrigins.preblurBehindEnabled = false
            origin.fromRoot = true
            assertEquals(false, ExpandOrigins.shouldPreblurBehind(origin, openTx, transparent = false, supported = true))

            // 开关打开后：非根页、不支持平台、透明详情、ending 均不启用
            ExpandOrigins.preblurBehindEnabled = true
            origin.fromRoot = false
            assertEquals(false, ExpandOrigins.shouldPreblurBehind(origin, openTx, transparent = false, supported = true))
            origin.fromRoot = true
            assertEquals(false, ExpandOrigins.shouldPreblurBehind(origin, openTx, transparent = false, supported = false))
            assertEquals(false, ExpandOrigins.shouldPreblurBehind(origin, openTx, transparent = true, supported = true))
            openTx.ending = true
            assertEquals(false, ExpandOrigins.shouldPreblurBehind(origin, openTx, transparent = false, supported = true))
            openTx.ending = false

            // 根页打开、按住拖动、关闭均启用
            assertTrue(ExpandOrigins.shouldPreblurBehind(origin, openTx, transparent = false, supported = true))
            popTx.held = true
            assertTrue(ExpandOrigins.shouldPreblurBehind(origin, popTx, transparent = false, supported = true))
            popTx.held = false
            assertTrue(ExpandOrigins.shouldPreblurBehind(origin, popTx, transparent = false, supported = true))

            // 根页非圆钮非头图带快照卡片：关闭全程保持静态底页与替身至 ending
            val route = object : PageRoute { override val id = "preblur-card" }
            val snapOrigin = ExpandOrigins.Origin(
                armedBounds = Rect(16f, 200f, 216f, 400f),
                cornerPx = 24f,
                snapshot = {},
                round = false,
            )
            ExpandOrigins.updateViewportSize(full)
            ExpandOrigins.arm(route.id, snapOrigin)
            ExpandOrigins.onPush(route, aboveRoot = true)
            val activeOpen = assertNotNull(ExpandOrigins.contentTransition.value)
            assertTrue(ExpandOrigins.keepStaticUntilEnding(activeOpen))
            assertEquals(1f, activeOpen.standIn)

            // 模拟关闭飞到原位附近（away < 1f），替身仍保持 1f 不提前撤退
            ExpandOrigins.report(snapOrigin, 0.2f, full, popping = true, running = true, held = false)
            val activePop = assertNotNull(ExpandOrigins.contentTransition.value)
            activePop.overlayReady = true
            activePop.motion.advance(100_000_000L, Rect(16f, 200f, 216f, 400f), CardMotion.Mode.Pop, scale = 0f)
            assertTrue(ExpandOrigins.keepStaticUntilEnding(activePop))
            assertEquals(1f, activePop.standIn)

            // 无快照或圆钮或开关关闭时不走 keepStaticUntilEnding
            val roundOrigin = ExpandOrigins.Origin(armedBounds = Rect(16f, 200f, 116f, 300f), cornerPx = 50f, snapshot = {}, round = true)
            val roundTx = ExpandOrigins.ContentTransition(roundOrigin, 0.5f, full, popping = true, motion = CardMotion(Rect(0f, 0f, 1080f, 2400f)))
            assertEquals(false, ExpandOrigins.keepStaticUntilEnding(roundTx))
            val noSnapOrigin = ExpandOrigins.Origin(armedBounds = Rect(16f, 200f, 216f, 400f), cornerPx = 24f, snapshot = null, round = false)
            val noSnapTx = ExpandOrigins.ContentTransition(noSnapOrigin, 0.5f, full, popping = true, motion = CardMotion(Rect(0f, 0f, 1080f, 2400f)))
            assertEquals(false, ExpandOrigins.keepStaticUntilEnding(noSnapTx))
            ExpandOrigins.preblurBehindEnabled = false
            assertEquals(false, ExpandOrigins.keepStaticUntilEnding(activePop))
        } finally {
            ExpandOrigins.preblurBehindEnabled = prev
            ExpandOrigins.clear()
        }
    }

    @Test fun preblurredBackdropBakesQuarterResAndCrossfadesWithoutRedrawingContent() {
        var blurAlpha by mutableFloatStateOf(0f)
        var draws = 0
        var backdropRef: PreblurredBackdrop? = null
        val scene = ImageComposeScene(400, 800, Density(1f)) {
            val backdrop = rememberPreblurredBackdrop()
            backdropRef = backdrop
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    val intSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    val baked = backdrop.ensureBaked(this, intSize, Color.Black, Recede.MAX_BLUR.toPx(), Recede.PREBLUR_DOWNSCALE) {
                        draws++
                        this@drawWithContent.drawContent()
                    }
                    assertTrue(baked)
                    if (blurAlpha < 0.999f) backdrop.drawSharp(this)
                    if (blurAlpha > 0.001f) backdrop.drawBlurred(this, blurAlpha)
                },
            ) {
                Box(Modifier.fillMaxSize().background(Color.Black))
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.5f).height(800.dp).background(Color.White))
            }
        }
        var now = 0L
        fun pixelLum(x: Int, y: Int): Float {
            val image = scene.render(now)
            now += 16_000_000L
            val map = org.jetbrains.skia.Bitmap.makeFromImage(image).asComposeImageBitmap().toPixelMap()
            val c = map[x, y]
            return (c.red + c.green + c.blue) / 3f
        }
        try {
            // Frame 1: alpha = 0f (pure sharp)
            blurAlpha = 0f
            val leftSharp = pixelLum(198, 400)
            val rightSharp = pixelLum(202, 400)
            val backdrop = assertNotNull(backdropRef)
            assertTrue(backdrop.isReady)
            assertEquals(100, backdrop.blurredWidth)
            assertEquals(200, backdrop.blurredHeight)
            assertTrue(leftSharp <= 0.01f, "Expected pure black leftSharp=$leftSharp")
            assertTrue(rightSharp >= 0.99f, "Expected pure white rightSharp=$rightSharp")
            assertEquals(1, draws)

            // Frame 2: alpha = 0.5f (crossfade)
            blurAlpha = 0.5f
            val leftMid = pixelLum(198, 400)
            assertTrue(leftMid > 0.05f, "Expected blended leftMid=$leftMid")
            assertEquals(1, draws)

            // Frame 3: alpha = 1f (pure blurred)
            blurAlpha = 1f
            val leftBlur = pixelLum(198, 400)
            assertTrue(leftBlur in 0.15f..0.85f, "Expected blurred gray leftBlur=$leftBlur")
            assertEquals(1, draws)

            backdrop.release()
            assertEquals(false, backdrop.isReady)
        } finally {
            backdropRef?.release()
            scene.close()
        }
    }

    @Test fun fastFaceOverlayBakesOnceAndReusesAcrossOpenAndPop() {
        val prev = ExpandOrigins.preblurBehindEnabled
        var draws = 0
        var cacheRef: OriginFaceCache? = null
        val full = androidx.compose.ui.geometry.Size(400f, 800f)
        val route = object : PageRoute { override val id = "fast-face-card" }
        val origin = ExpandOrigins.Origin(
            armedBounds = Rect(20f, 100f, 180f, 260f),
            cornerPx = 16f,
            snapshot = { mod ->
                Box(
                    mod.drawWithContent {
                        draws++
                        drawRect(Color.Red)
                        drawContent()
                    },
                )
            },
            round = false,
        )
        val scene = ImageComposeScene(400, 800, Density(1f)) {
            val layer = rememberGraphicsLayer()
            val cache = remember(layer) { OriginFaceCache(layer).also { cacheRef = it } }
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                OriginContentOverlay(screenCornerPx = 24f, windowColor = Color.White, faceCache = cache)
            }
        }
        var now = 0L
        fun pixelAt(x: Int, y: Int): Color {
            val image = scene.render(now)
            now += 16_000_000L
            return org.jetbrains.skia.Bitmap.makeFromImage(image).asComposeImageBitmap().toPixelMap()[x, y]
        }
        try {
            ExpandOrigins.clear()
            ExpandOrigins.preblurBehindEnabled = true
            ExpandOrigins.updateViewportSize(full)
            ExpandOrigins.arm(route.id, origin)
            ExpandOrigins.onPush(route, aboveRoot = true)
            val openTx = assertNotNull(ExpandOrigins.contentTransition.value)
            openTx.overlayReady = true

            // Frame 1: bake once at origin.size during UP1
            openTx.motion.advance(16_000_000L, Rect(0f, 0f, 400f, 800f), CardMotion.Mode.Open, scale = 1f)
            val pOpen1 = pixelAt(openTx.window.center.x.roundToInt(), openTx.window.center.y.roundToInt())
            assertEquals(1, draws)
            assertTrue(pOpen1.red > 0.5f, "Expected visible face during open, got $pOpen1")
            assertTrue(assertNotNull(cacheRef).isReadyFor(origin, IntSize(160, 160)))

            // Frame 2: grow window during UP1 — must reuse baked layer (no redraw)
            openTx.motion.advance(48_000_000L, Rect(0f, 0f, 400f, 800f), CardMotion.Mode.Open, scale = 1f)
            val pOpen2 = pixelAt(openTx.window.center.x.roundToInt(), openTx.window.center.y.roundToInt())
            assertEquals(1, draws)
            assertTrue(pOpen2.red > 0.3f, "Expected visible face while growing, got $pOpen2")

            // Transition to closing (BACK1) — must reuse same baked layer without invoking snapshot
            ExpandOrigins.report(origin, 0.5f, full, popping = true, running = true, held = false)
            val popTx = assertNotNull(ExpandOrigins.contentTransition.value)
            popTx.overlayReady = true
            popTx.motion.advance(64_000_000L, Rect(20f, 100f, 180f, 260f), CardMotion.Mode.Pop, scale = 1f)
            val pPop = pixelAt(popTx.window.center.x.roundToInt(), popTx.window.center.y.roundToInt())
            assertEquals(1, draws)
            assertTrue(pPop.red > 0.3f, "Expected visible face during pop, got $pPop")

            assertNotNull(cacheRef).clear()
            assertEquals(false, assertNotNull(cacheRef).isReadyFor(origin, IntSize(160, 160)))
        } finally {
            ExpandOrigins.preblurBehindEnabled = prev
            ExpandOrigins.clear()
            scene.close()
        }
    }

    @Test fun movingShadeDoesNotRerecordTheUnderlyingPageOrFreezeItsContent() {
        var depth by mutableFloatStateOf(0f)
        var white by mutableFloatStateOf(1f)
        var draws = 0
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize().graphicsLayer()) {
                Box(Modifier.fillMaxSize().drawWithContent {
                    draws++
                    drawRect(Color(white, white, white))
                    drawContent()
                })
                RootPageShade { depth }
            }
        }) {
            advance(160)
            val baseline = draws
            for (step in (0..12) + (11 downTo 0)) {
                depth = step / 12f
                val actual = (framePixels()[0].toInt() and 255) / 255f
                assertEquals(1f - Recede.dim(depth), actual, 0.005f)
            }
            assertEquals(baseline, draws)
            white = 0f
            assertEquals(0f, luminance(100, 100), 0.005f)
            assertTrue(draws > baseline)
        }
    }

    @Test fun changingNavigationDepthWithoutRecedingDoesNotRedrawContent() {
        var depth by mutableFloatStateOf(-1f)
        var draws = 0
        InputScene.run(InputProfile.Touch, {
            RecedePage({ depth.coerceIn(0f, 1f) }) {
                RecedingContent(Modifier.fillMaxSize(), Color.White) {
                    Box(Modifier.fillMaxSize().drawWithContent {
                        draws++
                        drawContent()
                    }.background(Color.Black))
                }
            }
        }) {
            advance(500)
            fun checkFlat() {
                val baseline = draws
                repeat(16) {
                    depth = -1f + it / 16f
                    frame()
                }
                assertEquals(baseline, draws)
                assertEquals(0f, luminance(1, 1), 0.01f)
            }
            checkFlat()
            depth = 1f
            advance(64)
            assertEquals(1f, luminance(1, 1), 0.01f)
            assertEquals(0f, luminance(200, 400), 0.01f)
            depth = 0f
            advance(64)
            checkFlat()
        }
    }

    /** 页面用了骨架：只有正文往后退，顶栏、底部操作区和悬浮按钮留在原处。 */
    @Test fun barsOfAScaffoldPageStayPut() {
        for (glassScaffold in listOf(true, false)) {
            val seen = mutableMapOf<String, LayoutCoordinates>()
            val mark: @Composable (String) -> Unit = { name -> Box(Modifier.size(48.dp).onGloballyPositioned { seen[name] = it }) }
            recedes({ depth ->
                RecedePage(depth) {
                    RecedingPage(Modifier.fillMaxSize()) {
                        if (glassScaffold) PageScaffold("标题", navigationIcon = { mark("顶栏") }, bottomBar = { mark("底部") }, floatingActionButton = { mark("悬浮") }) { mark("正文") }
                        else AppPageScaffold(topBar = { mark("顶栏") }, bottomBar = { mark("底部") }, floatingActionButton = { mark("悬浮") }) { mark("正文") }
                    }
                }
            }, seen) { rest, back ->
                for (bar in listOf("顶栏", "底部", "悬浮")) assertEquals(rest[bar], back[bar], "$bar 应留在原处，新骨架=$glassScaffold")
                assertReceded(rest.getValue("正文"), back.getValue("正文"))
            }
        }
    }

    /** 没用骨架的全屏页整页退。底栏上的页面外面还有一层，里外都认得出来，不会退两次。 */
    @Test fun pagesWithoutAScaffoldRecedeAsAWholeAndOnlyOnce() {
        for (nested in listOf(false, true)) {
            val seen = mutableMapOf<String, LayoutCoordinates>()
            val page: @Composable () -> Unit = { Box(Modifier.size(48.dp).onGloballyPositioned { seen["整页"] = it }) }
            recedes({ depth ->
                RecedePage(depth) {
                    RecedingPage(Modifier.fillMaxSize()) {
                        if (nested) RecedePage({ 0f }) { RecedingPage(Modifier.fillMaxSize()) { page() } } else page()
                    }
                }
            }, seen) { rest, back -> assertReceded(rest.getValue("整页"), back.getValue("整页")) }
        }
    }

    /** 弹层从页面里打开，却不在那一页里：自己不退，里面用了骨架也不改变那一页怎么退。 */
    @Test fun overlaysDoNotRecedeWithThePageThatOpenedThem() {
        val seen = mutableMapOf<String, LayoutCoordinates>()
        val mark: @Composable (String) -> Unit = { name -> Box(Modifier.size(48.dp).onGloballyPositioned { seen[name] = it }) }
        recedes({ depth ->
            OverlayHost {
                RecedePage(depth) {
                    RecedingPage(Modifier.fillMaxSize()) {
                        mark("整页")
                        OverlayLayer(interactive = true) { AppPageScaffold { mark("弹层") } }
                    }
                }
            }
        }, seen) { rest, back ->
            assertEquals(rest["弹层"], back["弹层"])
            assertReceded(rest.getValue("整页"), back.getValue("整页"))
        }
    }

    private fun assertReceded(rest: Offset, back: Offset) {
        assertEquals(200 + (rest.x - 200) * Recede.SCALE, back.x, 0.5f)
        assertEquals(400 + (rest.y - 400) * Recede.SCALE, back.y, 0.5f)
    }

    /** 退之前、退到底时各个标记在屏幕上的位置，退回来要和原来一样。 */
    private fun recedes(content: @Composable (() -> Float) -> Unit, seen: Map<String, LayoutCoordinates>, check: (Map<String, Offset>, Map<String, Offset>) -> Unit) {
        var depth by mutableFloatStateOf(0f)
        InputScene.run(InputProfile.Touch, { content { depth } }) {
            fun places() = seen.mapValues { it.value.localToRoot(Offset.Zero) }
            advance(500)
            val rest = places()
            depth = 1f
            advance(64)
            check(rest, places())
            depth = 0f
            advance(64)
            assertEquals(rest, places())
        }
    }

    @Test
    fun onlyContentRecedes() {
        var depth by mutableFloatStateOf(0f)
        var card: LayoutCoordinates? = null
        val scene = ImageComposeScene(400, 800, Density(1f)) {
            RecedePage({ depth }) {
                Box(Modifier.fillMaxSize().background(Color.Red)) {
                    RecedingContent(Modifier.matchParentSize()) {
                        Box(Modifier.fillMaxSize().background(Color.Blue)) {
                            Box(Modifier.offset(100.dp, 200.dp).size(80.dp).onGloballyPositioned { card = it })
                        }
                    }
                    RecedingContent(Modifier.align(Alignment.BottomCenter)) {
                        // 里面再包一次也只退一次
                        RecedingContent { Box(Modifier.fillMaxWidth().height(56.dp).background(Color.Green)) }
                    }
                }
            }
        }
        var now = 0L
        fun pixels(): (Int, Int) -> Color {
            var image = scene.render(now)
            repeat(3) { now += 16_000_000; image = scene.render(now) }
            val map = org.jetbrains.skia.Bitmap.makeFromImage(image).asComposeImageBitmap().toPixelMap()
            return { x, y -> map[x, y] }
        }
        fun rest(at: (Int, Int) -> Color) {
            assertEquals(Color.Blue, at(1, 1))
            assertEquals(Color.Green, at(1, 798))
            assertEquals(Offset(100f, 200f), card!!.localToRoot(Offset.Zero))
        }
        try {
            rest(pixels())

            depth = 1f
            val at = pixels()
            // 绕页面中心缩：原来在 (x, y) 的点现在画在哪
            fun x(v: Int) = (200 + (v - 200) * Recede.SCALE).toInt()
            fun y(v: Int) = (400 + (v - 400) * Recede.SCALE).toInt()
            for ((px, py) in listOf(1 to 1, 398 to 798, x(0) - 3 to 400, 200 to y(0) - 3, 200 to y(800) + 3)) {
                assertEquals(Color.Red, at(px, py), "背景应铺满：$px,$py")
            }
            assertEquals(Color.Blue, at(x(0) + 3, y(0) + 3))
            assertEquals(Color.Blue, at(200, y(744) - 3), "标了的几块一起往中间收")
            assertEquals(Color.Green, at(x(0) + 3, y(744) + 3))
            assertEquals(Color.Green, at(x(400) - 3, y(800) - 3))
            // 返回时卡片落到哪，读的就是退着的位置
            val moved = card!!.localToRoot(Offset.Zero)
            assertEquals(200 - 100 * Recede.SCALE, moved.x, 0.5f)
            assertEquals(400 - 200 * Recede.SCALE, moved.y, 0.5f)

            depth = 0f
            rest(pixels())
        } finally {
            scene.close()
        }
    }
}

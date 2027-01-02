@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)

package io.github.dzhz.ui.demo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.dzhz.ui.board.BoardGroup
import io.github.dzhz.ui.board.BoardLayout
import io.github.dzhz.ui.board.BoardLook
import io.github.dzhz.ui.board.BoardScaffold
import io.github.dzhz.ui.board.BoardTile
import io.github.dzhz.ui.board.rememberBoard
import io.github.dzhz.ui.demo.app.FacePage
import io.github.dzhz.ui.demo.app.LocalWeatherPressStore
import io.github.dzhz.ui.demo.app.ShowRoute
import io.github.dzhz.ui.demo.app.WeatherPressHost
import io.github.dzhz.ui.demo.app.WeatherPressStore
import io.github.dzhz.ui.demo.app.WeatherPressTicket
import io.github.dzhz.ui.demo.app.WithWeatherPress
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.PageHost
import io.github.dzhz.ui.nav.page
import io.github.dzhz.ui.nav.pageStackOf
import io.github.dzhz.ui.nav.rootPage
import io.github.dzhz.ui.platform.LocalMemoryPressure
import io.github.dzhz.ui.theme.DzhzTheme
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.jetbrains.skia.Image

private class FocusWindowInfo(private val delegate: WindowInfo, private val focused: Boolean) : WindowInfo by delegate {
    override val isWindowFocused: Boolean get() = focused
}

class WeatherPressTest {
    @Test fun waitsOneFrameAndDrawsTheCommittedLayer() = tap("one", hold = 2, readyAt = 2)
    @Test fun immediateComparisonRecordsInFirstDraw() = tap("now", hold = 2, readyAt = 1)
    @Test fun oldDelayMissesTwoWindowPress() = tap("two", hold = 2, readyAt = null)
    @Test fun oldDelayStillHandlesNormalPress() = tap("two", hold = 6, readyAt = 3)
    @Test fun noDrawBeforeReleaseNeverBlocksOpening() = tap("one", hold = 0, readyAt = null)
    @Test fun disabledByDefault() = tap("off", hold = 3, readyAt = null)
    @Test fun yieldsToMemoryPressure() = tap("one", hold = 3, readyAt = null, low = true)
    @Test fun yieldsWhenWindowUnfocused() = tap("one", hold = 3, readyAt = null, focused = false)

    @Test fun slideCancelNeverCommitsOrDraws() = SwingUtilities.invokeAndWait {
        val scheduler = StandardTestDispatcher()
        val stack = pageStackOf(ShowRoute.Root)
        val tile = BoardTile("one", "weather", 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("home", tiles = listOf(tile))))
        val events = mutableListOf<String>()
        val scene = ImageComposeScene(400, 360, Density(1f), coroutineContext = scheduler) {
            DzhzTheme(dark = false, inputProfile = InputProfile.Touch) {
                GlassWindow(false) {
                    WithWeatherPress("one", { events.add(it.substringBefore(' ')) }) {
                        WeatherPressHost {
                            val preview = LocalWeatherPressStore.current
                            PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                                rootPage<ShowRoute.Root>(stack) {
                                    val face = lifeFace("weather", onOpen = {
                                        preview?.commit(it)
                                        val route = ShowRoute.Face(it)
                                        ExpandOrigins.onPush(route, aboveRoot = true)
                                        stack.add(route)
                                    })
                                    BoardScaffold(rememberBoard(layout, {}), mapOf(face.key to face), BoardLook())
                                }
                                page<ShowRoute.Face>(expand(ShowRoute.Face::class)) {
                                    FacePage(it.key) { stack.removeAt(stack.lastIndex) }
                                }
                            }
                        }
                    }
                }
            }
        }
        var now = 0L
        fun frame() {
            now += 16
            scheduler.scheduler.advanceTimeBy(16)
            scene.render(now * 1_000_000L).close()
            scheduler.scheduler.runCurrent()
        }
        try {
            repeat(45) { frame() }
            scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = true))
            repeat(2) { frame() }
            assertTrue("record" in events, events.toString())
            // 移出卡片后抬手，不应提交或导航。
            scene.sendPointerEvent(PointerEventType.Move, Offset(360f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = true))
            scene.sendPointerEvent(PointerEventType.Release, Offset(360f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = false))
            repeat(4) { frame() }
            assertEquals(1, stack.size)
            assertTrue("cancel" in events, events.toString())
            assertFalse("commit" in events, events.toString())
            assertFalse("draw" in events, events.toString())
        } finally {
            scene.close()
            ExpandOrigins.clear()
        }
    }

    @Test fun fingerprintMismatchFallsBackWithoutDrawingStaleLayer() = SwingUtilities.invokeAndWait {
        val scheduler = StandardTestDispatcher()
        val stack = pageStackOf(ShowRoute.Root)
        val tile = BoardTile("one", "weather", 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("home", tiles = listOf(tile))))
        val events = mutableListOf<String>()
        val dark = mutableStateOf(false)
        val scene = ImageComposeScene(400, 360, Density(1f), coroutineContext = scheduler) {
            DzhzTheme(dark = dark.value, inputProfile = InputProfile.Touch) {
                GlassWindow(false) {
                    WithWeatherPress("one", { events.add(it.substringBefore(' ')) }) {
                        WeatherPressHost {
                            val preview = LocalWeatherPressStore.current
                            PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                                rootPage<ShowRoute.Root>(stack) {
                                    val face = lifeFace("weather", onOpen = {
                                        preview?.commit(it)
                                        val route = ShowRoute.Face(it)
                                        ExpandOrigins.onPush(route, aboveRoot = true)
                                        stack.add(route)
                                    })
                                    BoardScaffold(rememberBoard(layout, {}), mapOf(face.key to face), BoardLook())
                                }
                                page<ShowRoute.Face>(expand(ShowRoute.Face::class)) {
                                    FacePage(it.key) { stack.removeAt(stack.lastIndex) }
                                }
                            }
                        }
                    }
                }
            }
        }
        var now = 0L
        fun frame() {
            now += 16
            scheduler.scheduler.advanceTimeBy(16)
            scene.render(now * 1_000_000L).close()
            scheduler.scheduler.runCurrent()
        }
        try {
            repeat(45) { frame() }
            scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = true))
            repeat(2) { frame() }
            assertTrue("record" in events, events.toString())
            // 抬手后在打开详情前切换深浅主题，使指纹失效。
            dark.value = true
            scene.sendPointerEvent(PointerEventType.Release, Offset(100f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = false))
            repeat(15) { frame() }
            assertEquals(2, stack.size)
            assertFalse("draw" in events, events.toString())
        } finally {
            scene.close()
            ExpandOrigins.clear()
        }
    }

    @Test fun rejectsOversizedLayerAndDropsOnDispose() = SwingUtilities.invokeAndWait {
        val scheduler = StandardTestDispatcher()
        val events = mutableListOf<String>()
        val mounted = mutableStateOf(true)
        var captured: WeatherPressStore? = null
        var layerRef: androidx.compose.ui.graphics.layer.GraphicsLayer? = null
        val scene = ImageComposeScene(64, 64, Density(1f), coroutineContext = scheduler) {
            DzhzTheme(dark = false, inputProfile = InputProfile.Touch) {
                GlassWindow(false) {
                    layerRef = rememberGraphicsLayer()
                    if (mounted.value) {
                        WithWeatherPress("now", { events.add(it.substringBefore(' ')) }) {
                            WeatherPressHost { captured = LocalWeatherPressStore.current }
                        }
                    }
                }
            }
        }
        try {
            scene.render(16_000_000L).close()
            scheduler.scheduler.runCurrent()
            val store = assertNotNull(captured)
            val layer = assertNotNull(layerRef)
            store.start("weather")
            val ticket = assertNotNull(store.pending)
            var drew = false
            store.record(ticket, layer, listOf("k"), 2L * 1024 * 1024 + 4) { drew = true }
            assertFalse(drew)
            assertNull(store.pending)
            assertTrue("size" in events, events.toString())

            store.start("weather")
            assertNotNull(store.pending)
            mounted.value = false
            scene.render(32_000_000L).close()
            scheduler.scheduler.runCurrent()
            assertNull(store.pending)
            assertTrue("dispose" in events, events.toString())
        } finally {
            scene.close()
            ExpandOrigins.clear()
        }
    }

    @Test fun cachedLayerMatchesFallbackFaceSummaryPixels() {
        fun renderPixels(mode: String): ByteArray {
            lateinit var bytes: ByteArray
            val events = mutableListOf<String>()
            SwingUtilities.invokeAndWait {
                val scheduler = StandardTestDispatcher()
                val stack = pageStackOf(ShowRoute.Root)
                val tile = BoardTile("one", "weather", 0f, 0f, 2f, 2f)
                val layout = BoardLayout(listOf(BoardGroup("home", tiles = listOf(tile))))
                val scene = ImageComposeScene(400, 360, Density(1f), coroutineContext = scheduler) {
                    DzhzTheme(dark = false, inputProfile = InputProfile.Touch) {
                        GlassWindow(false) {
                            WithWeatherPress(mode, { events.add(it.substringBefore(' ')) }) {
                                WeatherPressHost {
                                    val preview = LocalWeatherPressStore.current
                                    PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                                        rootPage<ShowRoute.Root>(stack) {
                                            val face = lifeFace("weather", onOpen = {
                                                preview?.commit(it)
                                                val route = ShowRoute.Face(it)
                                                ExpandOrigins.onPush(route, aboveRoot = true)
                                                stack.add(route)
                                            })
                                            BoardScaffold(rememberBoard(layout, {}), mapOf(face.key to face), BoardLook())
                                        }
                                        page<ShowRoute.Face>(expand(ShowRoute.Face::class)) {
                                            FacePage(it.key) { stack.removeAt(stack.lastIndex) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                var now = 0L
                fun frame(capture: Boolean = false) {
                    now += 16
                    scheduler.scheduler.advanceTimeBy(16)
                    val img: Image = scene.render(now * 1_000_000L)
                    try {
                        if (capture) bytes = img.encodeToData()!!.bytes
                    } finally {
                        img.close()
                    }
                    scheduler.scheduler.runCurrent()
                }
                try {
                    repeat(45) { frame() }
                    scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = true))
                    repeat(2) { frame() }
                    scene.sendPointerEvent(PointerEventType.Release, Offset(100f, 90f), timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = false))
                    repeat(6) { frame() }
                    frame(capture = true)
                    if (mode == "one") assertTrue("draw" in events, "Expected cached layer draw by frame 7: $events")
                } finally {
                    scene.close()
                    ExpandOrigins.clear()
                }
            }
            return bytes
        }

        val fallback = renderPixels("off")
        val cached = renderPixels("one")
        assertContentEquals(fallback, cached)
    }

    private fun tap(
        mode: String,
        hold: Int,
        readyAt: Int?,
        low: Boolean = false,
        focused: Boolean = true,
    ) = SwingUtilities.invokeAndWait {
        val scheduler = StandardTestDispatcher()
        val stack = pageStackOf(ShowRoute.Root)
        val tile = BoardTile("one", "weather", 0f, 0f, 2f, 2f)
        val layout = BoardLayout(listOf(BoardGroup("home", tiles = listOf(tile))))
        val events = mutableListOf<String>()
        var store: WeatherPressStore? = null
        val scene = ImageComposeScene(400, 360, Density(1f), coroutineContext = scheduler) {
            DzhzTheme(dark = false, inputProfile = InputProfile.Touch) {
                GlassWindow(false) {
                    val info = LocalWindowInfo.current
                    CompositionLocalProvider(
                        LocalMemoryPressure provides low,
                        LocalWindowInfo provides FocusWindowInfo(info, focused),
                    ) {
                        WithWeatherPress(mode, { events.add(it.substringBefore(' ')) }) {
                            WeatherPressHost {
                                val preview = LocalWeatherPressStore.current
                                store = preview
                                PageHost(stack, { stack.removeAt(stack.lastIndex) }) { expand ->
                                    rootPage<ShowRoute.Root>(stack) {
                                        val face = lifeFace("weather", onOpen = {
                                            preview?.commit(it)
                                            val route = ShowRoute.Face(it)
                                            ExpandOrigins.onPush(route, aboveRoot = true)
                                            stack.add(route)
                                        })
                                        BoardScaffold(rememberBoard(layout, {}), mapOf(face.key to face), BoardLook())
                                    }
                                    page<ShowRoute.Face>(expand(ShowRoute.Face::class)) {
                                        FacePage(it.key) { stack.removeAt(stack.lastIndex) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        var now = 0L
        fun frame() {
            now += 16
            scheduler.scheduler.advanceTimeBy(16)
            scene.render(now * 1_000_000L).close()
            scheduler.scheduler.runCurrent()
        }
        fun touch(down: Boolean) {
            scene.sendPointerEvent(
                if (down) PointerEventType.Press else PointerEventType.Release, Offset(100f, 90f),
                timeMillis = now, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = down),
            )
        }
        try {
            repeat(45) { frame() }
            val active = mode != "off" && !low && focused
            assertEquals(active, store != null)
            touch(true)
            repeat(hold) { i ->
                frame()
                assertEquals(readyAt != null && i + 1 >= readyAt, "record" in events, events.toString())
            }
            touch(false)
            repeat(15) { frame() }
            assertEquals(2, stack.size)
            if (!active) assertTrue(events.isEmpty(), events.toString())
            else if (readyAt == null) {
                assertTrue("miss" in events, events.toString())
                assertFalse("draw" in events)
            } else {
                assertEquals(1, events.count { it == "commit" }, events.toString())
                assertEquals(1, events.count { it == "draw" }, events.toString())
            }
        } finally {
            scene.close()
            ExpandOrigins.clear()
        }
    }
}

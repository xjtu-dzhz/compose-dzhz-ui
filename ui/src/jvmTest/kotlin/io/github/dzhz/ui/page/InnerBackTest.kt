@file:OptIn(ExperimentalComposeUiApi::class)

package io.github.dzhz.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dzhz.ui.motion.AppDrillContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 页面里自己管的上一级：拉着返回手势时跟手，松手退一级，放弃就弹回去。场景 400×800。 */
class InnerBackTest {
    private class Stage(private val scene: ImageComposeScene, val input: DirectNavigationEventInput) {
        private var now = 0L

        fun frames(count: Int) = repeat(count) {
            now += 16_000_000L
            scene.render(now).close()
        }

        fun pull(to: Float) {
            input.backStarted(NavigationEvent(progress = 0f, touchY = 400f))
            for (step in 1..8) {
                input.backProgressed(NavigationEvent(progress = to * step / 8, touchY = 400f))
                frames(1)
            }
            frames(4)
        }
    }

    private fun play(onLeave: () -> Unit = {}, content: @Composable () -> Unit, test: Stage.() -> Unit) {
        val dispatcher = NavigationEventDispatcher(onBackCompletedFallback = onLeave)
        val owner = object : NavigationEventDispatcherOwner { override val navigationEventDispatcher = dispatcher }
        val scene = ImageComposeScene(400, 800, Density(1f)) {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) { content() }
        }
        try {
            Stage(scene, DirectNavigationEventInput().also(dispatcher::addInput)).apply { frames(5) }.test()
        } finally {
            scene.close()
        }
    }

    @Test fun drillFollowsTheFingerAndGoesUpOneLevel() {
        var path by mutableStateOf(listOf("a", "b"))
        var shown: LayoutCoordinates? = null
        fun width() = checkNotNull(shown).boundsInRoot().width
        var left = 0
        play({ left++ }, {
            AppDrillContent(path, { it.size }, Modifier.fillMaxSize(), onBack = if (path.isEmpty()) null else { { path = path.dropLast(1) } }) {
                Box(Modifier.fillMaxSize().onGloballyPositioned { at -> if (it == path) shown = at }.background(Color.White))
            }
        }) {
            pull(0.6f)
            assertEquals(2, path.size, "按住时还没退")
            assertTrue(width() < 399f, "没有跟着手指缩小：${width()}")
            input.backCancelled()
            frames(60)
            assertEquals(2, path.size)
            assertEquals(400f, width(), 0.5f)

            for (rest in listOf(1, 0)) {
                pull(0.6f)
                input.backCompleted()
                frames(60)
                assertEquals(rest, path.size, "一次退一层")
            }
            assertEquals(0, left)
            pull(0.6f)
            input.backCompleted()
            frames(10)
            assertEquals(0 to 1, path.size to left, "在根上交给外面")
        }
    }

    @Test fun pageLevelSlidesBackWhenTheAppKeepsItOpen() {
        var open by mutableStateOf(true)
        var refuse = true
        lateinit var level: PageLevel
        play(content = {
            level = rememberPageLevel(open)
            PageLevelContent(level, onBack = { if (!refuse) open = false }) { Box(Modifier.fillMaxSize().background(Color.White)) }
        }) {
            pull(0.5f)
            assertEquals(0.5f, level.cover, 0.01f, "跟着手指走")
            input.backCompleted()
            frames(60)
            assertEquals(1f, level.cover, 0.001f, "没有关，要滑回去盖满")

            refuse = false
            pull(0.5f)
            input.backCompleted()
            frames(60)
            assertEquals(0f, level.cover, 0.001f)
        }
    }
}

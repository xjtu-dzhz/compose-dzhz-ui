package io.github.dzhz.ui.board

import io.github.dzhz.ui.controls.SoftIcons
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.head.HeadContent
import io.github.dzhz.ui.head.HeadImage
import io.github.dzhz.ui.head.rememberHead
import io.github.dzhz.ui.skin.SkinArt
import io.github.dzhz.ui.skin.SkinHero
import io.github.dzhz.ui.skin.SkinPattern
import io.github.dzhz.ui.skin.SkinShape
import io.github.dzhz.ui.theme.DzhzTheme
import javax.swing.SwingUtilities
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.jetbrains.skia.Bitmap

/**
 * 头图上的玻璃卡片：蓝色头图盖在红色壁纸上，卡片里透出来的要和旁边空隙里看到的一起渐隐。
 * 问题和验法来自 xjtu-dzhz/dzhz#1314（JimmyWang0417）。
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class HeadGlassTest {
    @Test fun skinBehindLightTextIsVisibleOnTheFirstFrame() {
        val sky = listOf(Color(0xff2b3a67), Color(0xffb5577a), Color(0xfff2a65a))
        checkFirstFrame(HeadImage.Skin(SkinHero(sky, lightText = true)))
    }

    @Test fun solidBehindLightTextIsVisibleOnTheFirstFrame() = checkFirstFrame(HeadImage.Solid(Color.Blue))

    @Test fun patternedHeroDrawsItsGradientBeforeThePattern() {
        val square = SkinArt(Rect(0f, 0f, 1f, 1f), listOf(SkinShape("M0,0 L1,0 L1,1 L0,1 Z", fill = Color.Red)))
        val pattern = SkinPattern(square, size = 32.dp, gapX = 32.dp, gapY = 32.dp)
        val hero = SkinHero(listOf(Color.Blue, Color.Blue), pattern = pattern)
        sampleHead(HeadImage.Skin(hero)) { first, next ->
            assertEquals(Color.Blue, Color(first.first()))
            assertEquals(Color.Red, Color(next.first()))
        }
    }

    private fun checkFirstFrame(image: HeadImage) = sampleHead(image) { first, next ->
        assertEquals(Color.White, Color(first.last()))
        for (pixel in first.take(3)) {
            val color = Color(pixel)
            assertTrue(minOf(color.red, color.green, color.blue) < 0.7f, "实色区不应露出白底 $color")
        }
        assertNotEquals(first.last(), first[3])
        assertEquals(next, first)
    }

    private fun sampleHead(image: HeadImage, check: (List<Int>, List<Int>) -> Unit) = SwingUtilities.invokeAndWait {
        val clock = StandardTestDispatcher()
        val scroll = ScrollState(0)
        val scene = ImageComposeScene(360, 720, Density(1f), coroutineContext = clock) {
            DzhzTheme(dark = false) {
                val head = rememberHead(scroll, image)
                BoardScaffold(
                    rememberBoard(BoardLayout(emptyList()), {}, scroll = scroll), emptyMap(), BoardLook(),
                    background = { Box(Modifier.matchParentSize().background(Color.White)) },
                    head = head,
                    headContent = { width -> HeadContent(head, width) { Spacer(Modifier.height(160.dp)) } },
                )
            }
        }
        try {
            val frames = List(2) { index ->
                clock.scheduler.advanceTimeBy(16)
                scene.render((index + 1L) * 16_000_000L).use { frame ->
                    Bitmap.makeFromImage(frame).use { bitmap ->
                        // 问候、大卡、第一组标题、渐隐段和头图之外。
                        listOf(48, 130, 204, 268, 390).map { bitmap.getColor(40, it) }
                    }
                }.also { clock.scheduler.runCurrent() }
            }
            check(frames.first(), frames.last())
        } finally {
            scene.close()
        }
    }

    @Test fun frostedCardsShowTheHeadBehindThem() = check(refraction = false)
    @Test fun refractingCardsShowTheHeadBehindThem() = check(refraction = true)

    private fun check(refraction: Boolean) = SwingUtilities.invokeAndWait {
        val clock = StandardTestDispatcher()
        val scroll = ScrollState(0)
        val image = mutableStateOf<HeadImage>(HeadImage.Solid(Color.Blue))
        val layout = BoardLayout(listOf(BoardGroup("g", tiles = listOf(BoardTile("a", "a", 0f, 0f, 2f, 4f))), BoardGroup("h", "下面", tiles = List(8) { BoardTile("b$it", "b", 0f, it * 2f, 4f, 2f) })))
        val faces = listOf("a", "b").associateWith { CardFace(it, SoftIcons.Add.outline, it, colors = CardColors.of(Color.Gray), onClick = {}) }
        var timeout = 0L
        val scene = ImageComposeScene(400, 800, Density(1f), coroutineContext = clock) {
            DzhzTheme(dark = true) {
                timeout = LocalViewConfiguration.current.longPressTimeoutMillis
                val look = rememberBoardLook(wallpaper = true, detail = true, refraction = refraction)
                val head = rememberHead(scroll, image.value, refraction, look)
                BoardScaffold(
                    rememberBoard(layout, {}, scroll = scroll), faces, look,
                    background = { Box(Modifier.matchParentSize().background(Color.Red)) },
                    head = head,
                    headContent = { width -> HeadContent(head, width) { Spacer(Modifier.height(160.dp)) } },
                )
            }
        }
        var now = 0L
        fun frames(count: Int) = repeat(count) {
            clock.scheduler.advanceTimeBy(16); now += 16
            scene.render(now * 1_000_000).close()
            clock.scheduler.runCurrent()
        }
        fun card(): Rect {
            fun SemanticsNode.look(): SemanticsNode? =
                if (config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "a" }) this else children.firstNotNullOfOrNull { it.look() }
            return assertNotNull(scene.semanticsOwners.first().rootSemanticsNode.look()).boundsInRoot
        }
        /** 蓝比红多多少。 */
        fun blue(points: List<Offset>): List<Int> = scene.render(now * 1_000_000).use { image ->
            Bitmap.makeFromImage(image).use { bitmap -> points.map { p -> bitmap.getColor(p.x.toInt(), p.y.toInt()).let { (it and 255) - (it shr 16 and 255) } } }
        }
        fun send(type: PointerEventType, at: Offset) = scene.sendPointerEvent(type, at, timeMillis = now, type = PointerType.Touch)
        /** 离左边 28 的一竖列，避开折射带和字；下面隔壁那一列是空着的，直接看到头图。 */
        fun compare(what: String) {
            val at = card()
            val ys = listOf(0.2f, 0.45f, 0.7f).map { at.top + at.height * it }.filter { it > 100f }
            val inside = blue(ys.map { Offset(at.left + 40f, it) })
            val beside = blue(ys.map { Offset(at.right + 60f, it) })
            for (i in ys.indices) assertTrue(
                abs(inside[i] - beside[i]) < 90 && (abs(beside[i]) < 60 || inside[i] * beside[i] > 0),
                "$what 折射=$refraction：卡里 $inside，旁边 $beside",
            )
        }
        try {
            frames(120)
            assertTrue(blue(listOf(card().topLeft + Offset(40f, 40f))).single() > 60, "卡片顶上没有透出头图")
            compare("停着")
            scroll.dispatchRawDelta(70f); frames(10)
            compare("滚过一截")
            scroll.dispatchRawDelta(-70f); frames(10)
            // 拿起来拖出头图：离开了就只透出壁纸
            val from = card().center
            send(PointerEventType.Press, from); frames((timeout / 16 + 3).toInt())
            for (i in 1..20) { send(PointerEventType.Move, from + Offset(0f, 14f * i)); frames(1) }
            assertTrue(blue(listOf(from + Offset(-40f, 280f))).single() < -60, "拖出头图后还是蓝的")
            for (i in 19 downTo 0) { send(PointerEventType.Move, from + Offset(0f, 14f * i)); frames(1) }
            assertTrue(blue(listOf(card().topLeft + Offset(40f, 40f))).single() > 60, "拖回头图上没有透出来")
            send(PointerEventType.Release, from); frames(60)
            image.value = HeadImage.None; frames(120)
            assertTrue(blue(listOf(card().topLeft + Offset(40f, 60f))).single() < -60, "关掉头图还是蓝的")
        } finally {
            scene.close()
        }
    }
}

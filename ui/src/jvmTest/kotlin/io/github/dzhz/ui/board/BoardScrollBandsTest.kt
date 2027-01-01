package io.github.dzhz.ui.board

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardScrollBandsTest {
    @Test fun slowScrollChecksFewerCoordinatesAndResizeResetsTheStep() {
        val scroll = ScrollState(0)
        val height = mutableIntStateOf(800)
        val checked = mutableListOf<Int>()
        var previous = 0
        InputScene.run(InputProfile.Touch, {
            Spacer(Modifier.verticalScroll(scroll).height(3000.dp))
            LaunchedEffect(scroll) { snapshotFlow { scroll.value }.collect { previous++ } }
            rememberBoardScrollBands(scroll, height.intValue).Register { checked += scroll.value }
        }) {
            repeat(34) {
                scroll.dispatchRawDelta(4f)
                frame()
            }
            assertEquals(35, previous)
            assertEquals(listOf(0, 52, 100), checked)

            // 旋转时即使还没滚动也要复查，之后每 25 px 一档。
            height.intValue = 400
            advance(48)
            assertEquals(136, checked.last())
            for (delta in listOf(14f, -1f, 1200f, -1200f)) {
                scroll.dispatchRawDelta(delta)
                frame()
            }
            assertEquals(listOf(136, 150, 149, 1349, 149), checked.drop(3))
        }
    }

    @Test fun eachGroupChecksOnceAndDisposedGroupsStopChecking() {
        val scroll = ScrollState(0)
        val count = mutableIntStateOf(3)
        val checks = List(3) { mutableListOf<Int>() }
        InputScene.run(InputProfile.Touch, {
            Spacer(Modifier.verticalScroll(scroll).height(3000.dp))
            val bands = rememberBoardScrollBands(scroll, 800)
            repeat(count.intValue) { index ->
                bands.Register { checks[index] += scroll.value }
            }
        }) {
            scroll.dispatchRawDelta(100f)
            frame()
            count.intValue = 1
            advance(48)
            scroll.dispatchRawDelta(600f)
            frame()
            count.intValue = 3
            advance(48)
            scroll.dispatchRawDelta(-700f)
            frame()
            assertEquals(listOf(0, 100, 700, 0), checks[0])
            assertEquals(listOf(0, 100, 0), checks[1])
            assertEquals(checks[1], checks[2])
        }
    }

    @Test fun consecutiveLargeReversalsDrawTheDestinationOnTheFirstFrame() {
        val scroll = ScrollState(0)
        val layout = BoardLayout(List(12) { i ->
            BoardGroup("g$i", tiles = listOf(BoardTile("t$i", "p$i", 0f, 0f, 4f, 2f)))
        })
        val faces = layout.groups.associate {
            val key = it.tiles.single().faceKey
            key to CardFace(key, SoftIcons.Add.outline, key, colors = CardColors.of(Color.Blue), onClick = {})
        }
        InputScene.run(InputProfile.Touch, {
            BoardScaffold(rememberBoard(layout, {}, scroll = scroll), faces, BoardLook(), overlay = { face, _, _, _ ->
                val color = if (face.key.removePrefix("p").toInt() < 6) Color.Red else Color.Green
                Spacer(Modifier.fillMaxSize().background(color))
            })
        }) {
            // 先让两端都完成分帧组合，隔离绘制裁剪与首次加载。
            advance(900)
            assertTrue(scroll.maxValue > 800)
            scroll.dispatchRawDelta(scroll.maxValue.toFloat())
            advance(900)
            repeat(4) { index ->
                val top = index % 2 == 0
                scroll.dispatchRawDelta(if (top) -scroll.value.toFloat() else scroll.maxValue.toFloat())
                val pixels = framePixels()
                val colored = (0 until 800).count { y ->
                    val at = (y * 400 + 200) * 4
                    val red = pixels[at + 2].toInt() and 255
                    val green = pixels[at + 1].toInt() and 255
                    if (top) red - green > 150 else green - red > 150
                }
                assertTrue(colored > 200, "第 $index 次跳转只有 $colored 行显示目标组")
            }
        }
    }
}

package io.github.dzhz.ui.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StepSwapTest {
    /** 右滑够了退回上一步，不够就留在原地；退完只剩一层。 */
    @Test fun swipeGoesBackOneStep() {
        var step by mutableIntStateOf(1)
        var forward by mutableStateOf(true)
        InputScene.run(InputProfile.Touch, {
            StepSwap(step, Modifier.fillMaxWidth(), forward, (step - 1).takeIf { it >= 0 }, { forward = false; step-- }) { Box(Modifier.fillMaxWidth().height(200.dp)) { androidx.compose.foundation.text.BasicText("第 $it 步") } }
        }) {
            touchDown(Offset(100f, 100f))
            for (x in 110..170 step 20) touchMove(Offset(x.toFloat(), 100f))
            advance(200)
            touchUp(Offset(170f, 100f)); advance(900)
            assertEquals(1, step)
            drag(Offset(60f, 100f), Offset(360f, 100f), PointerType.Touch)
            advance(900)
            assertEquals(0, step)
            assertNotNull(find("第 0 步"))
            assertNull(find("第 1 步"))
        }
    }

    /** 右滑一点又滑回原处松手，马上再碰一下：退完的那层已经划掉、界面还没重新组合，不能崩（真机闪退过）。 */
    @Test fun touchRightAfterAStepIsDropped() {
        InputScene.run(InputProfile.Touch, {
            StepSwap(1, Modifier.fillMaxWidth(), previous = 0) { Box(Modifier.fillMaxWidth().height(200.dp + 40.dp * it)) { androidx.compose.foundation.text.BasicText("第 $it 步") } }
        }) {
            touchDown(Offset(60f, 100f))
            touchMove(Offset(120f, 100f)); touchMove(Offset(160f, 100f))
            touchMove(Offset(60f, 100f)); touchMove(Offset(40f, 100f)); advance(200)
            touchBurst(listOf(Offset(40f, 100f), Offset(39f, 100f)), lift = true)
            advance(600)
            assertNotNull(find("第 1 步"))
            assertNull(find("第 0 步"))
        }
    }
}

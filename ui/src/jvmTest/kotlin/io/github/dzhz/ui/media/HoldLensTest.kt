package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.surface.Touch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HoldLensTest {
    /** 按住才出放大镜，拖着一直报手指指着哪，松手算选中；轻点不算。 */
    @Test fun lensPicksWhatTheFingerIsOn() {
        val seen = mutableListOf<Offset>()
        var picked = 0
        InputScene.run(InputProfile.Touch, {
            HoldLens({ seen += it }, { picked++ }, Modifier.fillMaxWidth().height(500.dp)) { Box(Modifier.fillMaxSize()) }
        }) {
            touchDown(Offset(200f, 300f)); advance(100); touchUp(Offset(200f, 300f)); advance(300)
            assertEquals(0, picked)
            assertTrue(seen.isEmpty())
            touchDown(Offset(200f, 300f)); advance(700)
            touchMove(Offset(230f, 260f)); advance(100)
            touchUp(Offset(230f, 260f)); advance(600)
            assertEquals(1, picked)
            assertEquals(Offset(230f, 260f), seen.last())
        }
    }

    /** 没另外给大小时，和里面的内容一样大（地图曾经整个不见）；镜冒出来也不撑大它。 */
    @Test fun lensIsAsBigAsItsContent() {
        var size = IntSize.Zero
        InputScene.run(InputProfile.Touch, {
            Column { HoldLens({}, {}, Modifier.onSizeChanged { size = it }) { Box(Modifier.fillMaxWidth().height(90.dp)) } }
        }) {
            assertEquals(IntSize(400, 90), size)
            touchDown(Offset(200f, 60f)); advance(800)
            assertEquals(IntSize(400, 90), size)
        }
    }

    /** 上面放不下时挪到旁边，不压在手指上，也不出界。 */
    @Test fun lensStaysClearOfTheFinger() {
        val area = IntSize(400, 500)
        for (finger in listOf(Offset(200f, 400f), Offset(10f, 20f), Offset(390f, 60f), Offset(200f, 90f))) {
            val at = lensPlace(finger, area, 132f, 28f)
            assertTrue((at - finger).getDistance() >= 66f, "$finger")
            assertTrue(at.x in 66f..334f && at.y in 66f..434f, "$finger")
        }
    }
}

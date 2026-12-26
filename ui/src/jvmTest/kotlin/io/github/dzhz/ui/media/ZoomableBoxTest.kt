package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ZoomableBoxTest {
    /** 双击哪儿就以哪儿为中心放大：点中的东西还在手指底下；再双击回到原样。 */
    @Test fun doubleTapZoomsWhereItWasTapped() = InputScene.run(InputProfile.Touch, {
        ZoomableBox(Modifier.fillMaxSize()) { zoom ->
            Box(zoom) { Box(Modifier.offset(80.dp, 200.dp).size(20.dp).semantics { contentDescription = "船" }) }
        }
    }) {
        val boat = assertNotNull(find("船"))
        repeat(2) {
            repeat(2) { touchDown(boat); touchUp(boat); advance(60) }
            advance(1500)
            val now = assertNotNull(find("船"))
            assertTrue((now - boat).getDistance() < 3f, "点在 $boat，放大后跑到 $now")
        }
    }
}

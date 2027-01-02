package io.github.dzhz.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.overlay.OverlayHost
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PictureViewerCloseTest {
    /** 点叉号：叉号先消失，图片再往回收。 */
    @Test fun closeButtonLeavesBeforeThePicture() {
        var open by mutableStateOf(true)
        var closed = false
        var label = ""
        InputScene.run(InputProfile.Touch, {
            label = LocalUiWords.current.close
            OverlayHost {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    PictureViewer(open, { open = false }, "图片", onClosed = { closed = true }) { _, zoom -> Box(zoom.background(Color.White)) }
                }
            }
        }) {
            advance(1500)
            assertTrue(luminance(200, 300) > 0.98f)
            val close = assertNotNull(find(label))
            touchDown(close)
            touchUp(close)
            var sawPictureLeaving = false
            repeat(100) {
                if (!closed && luminance(200, 300) < 0.9f) {
                    sawPictureLeaving = true
                    assertTrue(find(label) == null, "图片已经在收，叉号还在")
                }
                frame()
            }
            assertTrue(sawPictureLeaving && closed)
        }
    }
}

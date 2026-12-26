package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** 点哪颗按钮，当场打开的对话框就从哪颗长出来；不是它当场打开的不算。 */
class TapOriginTest {
    private var show by mutableStateOf(false)
    private var host: OverlayHostState? = null
    private var tapped: ElementAnchor? = null

    private fun scene(anchor: ElementAnchor? = null, onClick: () -> Unit, test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        OverlayHost {
            host = rememberOverlayHost()
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.offset(20.dp, 60.dp)) { PillButton("删除相册", { tapped = host?.tapped; onClick() }) }
            }
            RoundDialog(show, { show = false }, "删除相册", "删除后无法恢复。", anchor = anchor) { Text("内容") }
        }
    }) {
        advance(200)
        val at = assertNotNull(find("删除相册"))
        touchDown(at); advance(60); touchUp(at)
        test()
    }

    @Test fun growsOutOfTheButtonThatOpenedIt() = scene(onClick = { show = true }) {
        advance(60)
        assertEquals(0f, assertNotNull(tapped).presence, "对话框没有从按钮长出来")
        advance(1500)
        assertNotNull(find("内容"))
        show = false
        advance(1500)
        assertNull(find("内容"))
        assertEquals(1f, tapped?.presence)
    }

    @Test fun aDialogOpenedLaterDoesNot() = scene(onClick = {}) {
        advance(500)
        assertNull(host?.tapped)
        show = true
        advance(60)
        assertEquals(1f, assertNotNull(tapped).presence)
    }

    @Test fun canBeTurnedOff() = scene(ElementAnchor.None, { show = true }) {
        advance(60)
        assertEquals(1f, assertNotNull(tapped).presence)
    }
}

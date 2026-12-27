package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.lists.CoverCard
import io.github.dzhz.ui.motion.LocalReducedEffects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawWithContent
import io.github.dzhz.ui.platform.WindowPrivacy
import kotlin.test.assertTrue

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

    @Test fun changingReducedMotionDoesNotReplaceAnOpenDialog() {
        var reduced by mutableStateOf(false)
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalReducedEffects provides reduced) {
                OverlayHost {
                    host = rememberOverlayHost()
                    CoverCard("相册", { tapped = host?.tapped; show = true }, background = {})
                    RoundDialog(show, { show = false }, "相册") { Text("详情") }
                }
            }
        }) {
            advance(200)
            val at = assertNotNull(find("相册"))
            touchDown(at); advance(60); touchUp(at)
            advance(80)
            assertEquals(0f, assertNotNull(tapped).presence)
            reduced = true
            advance(1200)
            assertNotNull(find("详情"))
            assertEquals(0f, assertNotNull(tapped).presence)
            show = false
            advance(1200)
            assertNull(find("详情"))
            assertEquals(1f, tapped?.presence)
            touchDown(at); advance(60); touchUp(at)
            advance(80)
            assertEquals(1f, tapped?.presence)
        }
    }

    @Test fun movieCoverReturnsAfterClosing() = cover(reduced = false)

    @Test fun reducedMotionKeepsTheCoverInPlace() = cover(reduced = true)

    private fun cover(reduced: Boolean) = InputScene.run(InputProfile.Touch, {
        CompositionLocalProvider(LocalReducedEffects provides reduced) {
            OverlayHost {
                host = rememberOverlayHost()
                CoverCard("末班车", { tapped = host?.tapped; show = true }, background = {})
                RoundDialog(show, { show = false }, "末班车") { Text("还没排片") }
            }
        }
    }) {
        advance(200)
        val at = assertNotNull(find("末班车"))
        touchDown(at); advance(60); touchUp(at)
        advance(80)
        assertEquals(if (reduced) 1f else 0f, assertNotNull(tapped).presence)
        advance(1200)
        assertNotNull(find("还没排片"))
        show = false
        advance(1200)
        assertEquals(1f, tapped?.presence)
        assertNull(find("还没排片"))
    }
}

class OverlayPrivacyTest {
    @Test fun siblingOverlayWaitsForProtection() = dialog(ownWindow = false)

    @Test fun separateDialogWaitsForProtection() = dialog(ownWindow = true)

    private fun dialog(ownWindow: Boolean) {
        var active = false
        var allowed = false
        var draws = 0
        val privacy = WindowPrivacy({ active }) {
            if (allowed) active = it
            allowed
        }
        val release = privacy.acquire()
        val visible = mutableStateOf(true)
        InputScene.run(InputProfile.Touch, {
            val body: @androidx.compose.runtime.Composable () -> Unit = {
                CompositionLocalProvider(LocalOverlayPrivacy provides privacy) {
                    RoundDialog(visible.value, {}, "敏感弹层") {
                        Box(Modifier.size(42.dp).drawWithContent { draws++; drawContent() })
                    }
                }
            }
            if (ownWindow) body() else OverlayHost { body() }
        }) {
            advance(900)
            framePixels()
            assertEquals(0, draws)
            allowed = true
            privacy.sync()
            advance(300)
            framePixels()
            assertTrue(draws > 0)
            active = false
            allowed = false
            privacy.sync()
            draws = 0
            advance(100)
            framePixels()
            assertEquals(0, draws)
            visible.value = false
            advance(900)
        }
        release()
    }
}

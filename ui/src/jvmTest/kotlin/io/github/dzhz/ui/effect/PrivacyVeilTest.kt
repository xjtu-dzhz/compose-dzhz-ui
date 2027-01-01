package io.github.dzhz.ui.effect

import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.glass.live.DesktopGraphics
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.platform.UiStore
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image

private val Amounts = PrivacyKind("amounts")

/** 隐私遮罩：默认关；遮住时原内容一次都不画，读屏念「已隐藏」。 */
@OptIn(ExperimentalComposeUiApi::class)
class PrivacyVeilTest {
    @BeforeTest fun on() { PrivacyVeilPrefs.setHides(Amounts, true) }
    @AfterTest fun reset() { PrivacyVeilPrefs.setHides(Amounts, false); DesktopGraphics.accelerated = false }

    private var draws = 0

    @Test fun offMeansUntouched() {
        PrivacyVeilPrefs.setHides(Amounts, false)
        InputScene.run(InputProfile.Touch, { PrivateContent(Amounts, "余额") { Text("12.34") } }) { assertNotNull(find("12.34")) }
    }

    @Test fun hiddenContentIsNeverDrawnOrRead() = InputScene.run(InputProfile.Touch, {
        PrivateContent(Amounts, "余额") { Text("12.34", Modifier.drawBehind { draws++ }) }
    }) {
        advance(500)
        assertEquals(0, draws)
        assertNull(find("12.34")); assertNotNull(find("余额，已隐藏"))
        val at = find("余额，已隐藏")!!
        touchDown(at); touchUp(at); advance(1000)
        assertTrue(draws > 0); assertNotNull(find("12.34")); assertNull(find("余额，已隐藏"))
    }

    /** 同步、导入直接改存储：已经打开的页面马上遮住，这次运行里改过的开关也以存储为准，都不写回去。 */
    @Test fun reloadCoversAnOpenPageWithoutWritingBack() {
        val previous = UiStore.open
        val saved = mutableMapOf<String, Boolean>()
        var writes = 0
        val store = object : UiStore {
            override fun getBoolean(key: String, default: Boolean) = saved[key] ?: default
            override fun putBoolean(key: String, value: Boolean) { saved[key] = value; writes++ }
        }
        UiStore.open = { store }
        try {
            val untouched = PrivacyKind("untouched")
            PrivacyVeilPrefs.setHides(Amounts, false)
            writes = 0
            InputScene.run(InputProfile.Touch, {
                Box(Modifier.size(300.dp)) {
                    PrivateContent(Amounts, "余额") { Text("12.34") }
                    PrivateContent(untouched, "证件号", Modifier.padding(top = 100.dp)) { Text("6101") }
                }
            }) {
                assertNotNull(find("12.34")); assertNotNull(find("6101"))
                saved["amounts"] = true
                saved["untouched"] = true
                PrivacyVeilPrefs.reload()
                advance(100)
                assertNotNull(find("余额，已隐藏")); assertNotNull(find("证件号，已隐藏"))
                assertNull(find("12.34")); assertNull(find("6101"))
            }
            assertEquals(0, writes)
        } finally {
            UiStore.open = previous
            PrivacyVeilPrefs.reload()
        }
    }

    /** 这次运行里一个开关都没改过，画面只从存储读过：改了存储再重读，同样马上遮住。 */
    @Test fun reloadCoversAnOpenPageWhenNoSwitchWasTouched() {
        val previous = UiStore.open
        val saved = mutableMapOf<String, Boolean>()
        UiStore.open = {
            object : UiStore {
                override fun getBoolean(key: String, default: Boolean) = saved[key] ?: default
                override fun putBoolean(key: String, value: Boolean) { saved[key] = value }
            }
        }
        // 丢掉别的用例在内存里留下的开关
        PrivacyVeilPrefs.reload()
        try {
            InputScene.run(InputProfile.Touch, { PrivateContent(Amounts, "余额") { Text("12.34") } }) {
                assertNotNull(find("12.34"))
                saved["amounts"] = true
                PrivacyVeilPrefs.reload()
                advance(100)
                assertNotNull(find("余额，已隐藏")); assertNull(find("12.34"))
            }
        } finally {
            UiStore.open = previous
            PrivacyVeilPrefs.reload()
        }
    }

    /** 成绩行：按在遮住的分数上，长按归那一行（多选），轻点只揭开、不打开那一行。 */
    @Test fun longPressStillReachesTheRow() {
        val events = mutableListOf<String>()
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.size(300.dp, 60.dp).appCombinedClickable(onLongClick = { events += "长按" }) { events += "点" }) {
                PrivateContent(Amounts, "成绩") { Text("91") }
            }
        }) {
            // 语义并进了整行，读到的中心不在分数上
            val at = Offset(8f, 10f)
            touchDown(at); advance(700); touchUp(at); advance(100)
            assertEquals(listOf("长按"), events); assertNotNull(find("成绩，已隐藏"))
            touchDown(at); touchUp(at); advance(600)
            assertEquals(listOf("长按"), events); assertNotNull(find("91"))
        }
    }

    @Test fun aGroupOpensTogether() = InputScene.run(InputProfile.Touch, {
        PrivacyGroup { Box(Modifier.size(300.dp)) {
            PrivateContent(Amounts, "绩点") { Text("3.9") }
            PrivateContent(Amounts, "均分", Modifier.padding(top = 100.dp)) { Text("91") }
        } }
    }) {
        val at = find("绩点，已隐藏")!!
        touchDown(at); touchUp(at); advance(1000)
        assertNotNull(find("3.9")); assertNotNull(find("91"))
    }

    /** 换一个数字，遮住时画出来的必须一模一样。 */
    @Test fun screenshotsLeakNothing() {
        for (accelerated in listOf(true, false)) {
            DesktopGraphics.accelerated = accelerated
            fun shot(number: String): ByteArray {
                val scene = ImageComposeScene(200, 60, Density(2f)) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        PrivateContent(Amounts, "余额", Modifier.size(90.dp, 24.dp), color = Color.Black) { Text(number, fontSize = 20.sp) }
                    }
                }
                return try {
                    scene.render(0).close()
                    scene.render(320_000_000).use { save(it, "veil-$accelerated"); pixels(it) }
                } finally { scene.close() }
            }
            val one = shot("12.34"); val other = shot("98.76")
            assertContentEquals(one, other)
            assertTrue(one.any { it.toInt() and 0xFF < 200 }, "颗粒没画出来")
        }
    }

    @Test fun revealSpreadsFromTheFinger() {
        DesktopGraphics.accelerated = true
        val scene = ImageComposeScene(240, 60, Density(2f)) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                PrivateContent(Amounts, "余额", color = Color.Black) { Text("1234567890", color = Color.Black, fontSize = 20.sp) }
            }
        }
        try {
            scene.render(0).close()
            val at = Offset(10f, 20f)
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
            for (i in 1..40) scene.render(i * 16_000_000L).use { if (i % 4 == 0) save(it, "veil-open-$i") }
        } finally { scene.close() }
    }

    private fun pixels(image: Image) = Bitmap.makeFromImage(image).use { checkNotNull(it.readPixels()) }
    private fun save(image: Image, name: String) {
        System.getenv("COUI_SCENE_DIR")?.let { File(it, "$name.png").writeBytes(checkNotNull(image.encodeToData()).bytes) }
    }
}

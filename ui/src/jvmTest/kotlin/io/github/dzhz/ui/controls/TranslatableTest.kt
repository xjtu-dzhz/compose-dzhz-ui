package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.UiWords
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.motion.LocalReducedEffects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TranslatableTest {
    @Test
    fun requestRetryAndToggleOnlyDispatchTwoRequests() {
        var state by mutableStateOf<TranslationState<String>>(TranslationState.Idle)
        var requests = 0
        InputScene.run(InputProfile.Touch, {
            TranslatableText("Platform 6", state, onTranslate = {
                requests++
                state = TranslationState.Translating
            })
        }) {
            val button = assertNotNull(findNode("翻译"))
            assertEquals(Role.Button, button.config[SemanticsProperties.Role])
            assertTrue(button.boundsInRoot.height >= 48f)
            val at = button.boundsInRoot.center
            touchDown(at)
            touchBurst(listOf(at), lift = true)
            advance(300)
            assertEquals(1, requests)
            assertNotNull(find("Platform 6"))
            assertNull(find("翻译"))
            val busy = assertNotNull(findNode("正在翻译…"))
            assertEquals(LiveRegionMode.Polite, busy.config[SemanticsProperties.LiveRegion])
            assertEquals(ProgressBarRangeInfo.Indeterminate, busy.config[SemanticsProperties.ProgressBarRangeInfo])
            click(busy.boundsInRoot.center)
            assertEquals(1, requests)

            state = TranslationState.Error("翻译超时")
            advance(300)
            assertNotNull(find("Platform 6"))
            assertEquals(LiveRegionMode.Polite, assertNotNull(findNode("翻译超时")).config[SemanticsProperties.LiveRegion])
            click(assertNotNull(find("重试")))
            assertEquals(2, requests)
            assertNull(find("重试"))
            state = TranslationState.Translated("6 号站台", "本地词典")
            advance(300)
            assertNotNull(find("6 号站台"))
            assertNotNull(find("由本地词典翻译"))
            assertNull(find("Platform 6"))
            val translation = framePixels()
            click(assertNotNull(find("查看原文")))
            assertNotNull(find("Platform 6"))
            assertNull(find("6 号站台"))
            assertNull(find("由本地词典翻译"))
            assertFalse(translation.contentEquals(framePixels()))
            click(assertNotNull(find("查看译文")))
            assertNotNull(find("6 号站台"))
            assertEquals(2, requests)
        }
    }

    @Test
    fun richContentUsesEnglishLabelsAndReducedMotion() {
        var state by mutableStateOf<TranslationState<Pair<String, String>>>(TranslationState.Error("  "))
        InputScene.run(InputProfile.Pointer, {
            CompositionLocalProvider(LocalUiWords provides UiWords.English, LocalReducedEffects provides true) {
                TranslatableBlock(
                    state = state,
                    onTranslate = { state = TranslationState.Translating },
                    modifier = Modifier.fillMaxWidth(),
                    original = {
                        Text("出发")
                        Text("南门")
                    },
                ) { (title, body) ->
                    Text(title)
                    Text(body)
                }
            }
        }) {
            assertNotNull(find("Translation failed"))
            click(assertNotNull(find("Retry")))
            assertNotNull(find("Translating…"))
            val still = framePixels()
            advance(240)
            assertTrue(still.contentEquals(framePixels()))
            state = TranslationState.Translated("Departure" to "South entrance", "Dictionary")
            frame()
            assertNull(find("南门"))
            assertNotNull(find("Departure"))
            assertNotNull(find("South entrance"))
            assertNotNull(find("Translated by Dictionary"))
            val action = assertNotNull(find("Show original"))
            advance(240)
            assertEquals(action, find("Show original"))
            click(action)
            assertNotNull(find("南门"))
            assertNull(find("Departure"))
            assertNotNull(find("Show translation"))
            state = TranslationState.Translated("Arrival" to "West entrance", " ")
            frame()
            assertNotNull(find("West entrance"))
            assertNull(find("Translated by  "))
        }
    }

    @Test
    fun originalSlotStaysMountedUntilTranslationIsShown() {
        var state by mutableStateOf<TranslationState<String>>(TranslationState.Idle)
        var mounts = 0
        InputScene.run(InputProfile.Touch, {
            TranslatableBlock(
                state = state,
                onTranslate = { state = TranslationState.Translating },
                original = { Text("Item " + remember { ++mounts }) },
            ) { Text(it) }
        }) {
            click(assertNotNull(find("翻译")))
            state = TranslationState.Error()
            frame()
            assertNotNull(find("Item 1"))
            assertEquals(1, mounts)
            click(assertNotNull(find("重试")))
            assertEquals(1, mounts)
            state = TranslationState.Translated("译文")
            frame()
            assertNull(find("Item 1"))
            assertNotNull(find("译文"))
            assertNull(find("重试"))
        }
    }

    @Test
    fun replacingTextResetsTheToggleEvenWithTheSameTranslation() {
        var original by mutableStateOf("Good evening")
        InputScene.run(InputProfile.Touch, {
            TranslatableText(original, TranslationState.Translated("晚上好"), onTranslate = { error("Already translated") })
        }) {
            click(assertNotNull(find("查看原文")))
            assertNotNull(find("Good evening"))
            original = "Bonsoir"
            frame()
            assertNotNull(find("晚上好"))
            assertNull(find("Good evening"))
            assertNull(find("Bonsoir"))
        }
    }

    @Test
    fun coalescesTapsBeforeRecompositionAndRecoversIfHostDeclines() {
        var requests = 0
        InputScene.run(InputProfile.Touch, {
            TranslatableText("Good evening", TranslationState.Idle, onTranslate = { requests++ })
        }) {
            val at = assertNotNull(find("翻译"))
            touchDown(at)
            touchBurst(listOf(at), lift = true)
            assertEquals(1, requests)
            advance(100)
            click(at)
            assertEquals(2, requests)
        }
    }

    @Test
    fun idleAcceptsAnotherRequestEveryFrame() = verifyRepeatedRequests(TranslationState.Idle, "翻译")

    @Test
    fun unchangedErrorAcceptsAnotherRetryEveryFrame() = verifyRepeatedRequests(TranslationState.Error(), "重试")

    private fun verifyRepeatedRequests(state: TranslationState<String>, label: String) {
        var requests = 0
        InputScene.run(InputProfile.Touch, {
            TranslatableText("Good evening", state, onTranslate = { requests++ })
        }) {
            // 读屏可以连续触发同一动作，期间没有按下、抬起之间的渲染帧。
            repeat(5) { round ->
                val action = assertNotNull(findNode(label)).config[SemanticsActions.OnClick]
                val activate = assertNotNull(action.action)
                repeat(3) { activate() }
                assertEquals(round + 1, requests, "第 ${round + 1} 帧的$label")
                frame()
            }
        }
    }
}

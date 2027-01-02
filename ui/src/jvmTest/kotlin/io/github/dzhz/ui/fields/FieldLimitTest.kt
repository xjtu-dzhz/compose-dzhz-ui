@file:OptIn(ExperimentalComposeUiApi::class)

package io.github.dzhz.ui.fields

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.text.input.CommitTextCommand
import androidx.compose.ui.text.input.EditCommand
import androidx.compose.ui.text.input.SetComposingTextCommand
import androidx.compose.ui.text.input.SetSelectionCommand
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertEquals

/** 限字数的输入框，按输入法实际发来的指令试。 */
class FieldLimitTest {
    private var text by mutableStateOf("一二三四五六七八")
    private lateinit var input: PlatformTextInputMethodRequest
    private val keyboard = PlatformTextInputInterceptor { request, _ ->
        input = request
        awaitCancellation()
    }

    private fun scene(test: InputScene.() -> Unit) = InputScene.run(InputProfile.Touch, {
        InterceptPlatformTextInput(keyboard) { TextField(text, { text = it }, maxCount = 12, singleLine = true) }
    }) {
        click(Offset(200f, 26f))
        send(SetSelectionCommand(text.length, text.length))
        test()
    }

    private fun InputScene.send(vararg commands: EditCommand) {
        input.onEditCommand(commands.toList())
        advance(50)
    }

    @Test fun pinyinMayRunPastTheLimitUntilItIsPicked() = scene {
        send(SetComposingTextCommand("zhong", 1))
        send(SetComposingTextCommand("zhongguo", 1))
        assertEquals("一二三四五六七八zhongguo", fieldText)
        assertEquals("一二三四五六七八zhon", text, "报出去的不能超")
        send(CommitTextCommand("中国", 1))
        assertEquals("一二三四五六七八中国", fieldText)
        assertEquals("一二三四五六七八中国", text)
    }

    @Test fun pickedWordsAreCutAtTheLimit() = scene {
        send(SetComposingTextCommand("zhongguorenmin", 1))
        send(CommitTextCommand("中国人民大学", 1))
        assertEquals("一二三四五六七八中国人民", fieldText)
        assertEquals("一二三四五六七八中国人民", text)
    }

    @Test fun emojiIsNeverCutInHalf() = scene {
        send(CommitTextCommand("九十一😀", 1))
        assertEquals("一二三四五六七八九十一", text)
        assertEquals(text, fieldText)
    }
}

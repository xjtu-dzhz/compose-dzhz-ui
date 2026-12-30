package io.github.dzhz.ui.controls

import io.github.dzhz.ui.UiWords
import kotlin.test.Test
import kotlin.test.assertEquals

class TranslationWordsTest {
    @Test
    fun attributionUsesTheLocaleAndCanBeReplacedIndependently() {
        val english = UiWords.English
        val custom = english.copy(translation = english.translation.copy(source = { "Credit · $it" }))
        assertEquals("由词典翻译", UiWords.Chinese.translation.source("词典"))
        assertEquals("Translated by ABC", english.translation.source("ABC"))
        assertEquals("Credit · ABC", custom.translation.source("ABC"))
        assertEquals("Translate", custom.translation.translate)
        assertEquals("Retry", custom.retry)
    }
}

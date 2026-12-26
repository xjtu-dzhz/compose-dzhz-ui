package io.github.dzhz.ui.lists

import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.effect.PrivacyVeilPrefs
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** 遮着的号码不会被念出来、也复制不走；揭开以后复制的是原文，不是打了码的那份。 */
class FieldRowTest {
    private val ids = PrivacyKind("field_row_test")
    private val copied = mutableListOf<String>()

    @AfterTest fun reset() = PrivacyVeilPrefs.setHides(ids, false)

    private fun InputScene.hold(at: Offset) { touchDown(at); advance(700); touchUp(at); advance(100) }
    private fun InputScene.tap(at: Offset) { touchDown(at); touchUp(at); advance(900) }

    @Test fun longPressCopiesTheValue() = InputScene.run(InputProfile.Touch, { FieldRow("取件码", "8-2-3017", copy = { copied += it }) }) {
        hold(find("8-2-3017")!!)
        assertEquals(listOf("8-2-3017"), copied)
    }

    @Test fun veiledValueIsNeitherReadNorCopied() {
        PrivacyVeilPrefs.setHides(ids, true)
        InputScene.run(InputProfile.Touch, { FieldRow("证件号", "A1234567", copy = { copied += it }, veil = ids, masked = "A••••567") }) {
            assertNull(find("A1234567")); assertNull(find("A••••567"))
            val at = assertNotNull(find("证件号，已隐藏"))
            hold(at)
            assertEquals(emptyList(), copied)
            assertNull(find("A1234567"))
            tap(at)
            assertNotNull(find("A1234567"))
            hold(at)
            assertEquals(listOf("A1234567"), copied)
        }
    }

    @Test fun maskedValueOpensThenCopiesTheOriginal() = InputScene.run(InputProfile.Touch, { FieldRow("手机号", "13800005678", copy = { copied += it }, masked = "138••••5678") }) {
        assertNull(find("13800005678"))
        val at = Offset(200f, 12f)
        hold(at)
        assertEquals(emptyList(), copied)
        if (find("13800005678") == null) tap(at)
        assertNotNull(find("13800005678"))
        hold(at)
        assertEquals(listOf("13800005678"), copied)
        tap(at)
        assertNull(find("13800005678")); assertNotNull(find("138••••5678"))
    }
}

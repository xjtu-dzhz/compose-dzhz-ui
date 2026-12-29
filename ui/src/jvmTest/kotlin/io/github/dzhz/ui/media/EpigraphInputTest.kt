package io.github.dzhz.ui.media

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EpigraphInputTest {
    @Test fun changingQuotePreservesCaptionWithoutAnnouncingOrReservingTheDecoration() {
        val quote = mutableStateOf<String?>("山高，水长。")
        InputScene.run(InputProfile.Touch, {
            Epigraph(quote.value, caption = "盒子 v1")
        }) {
            advance(1000)
            assertNull(find("“"))
            val verse = assertNotNull(find("山高，\n水长。"))
            val full = assertNotNull(find("盒子 v1"))
            assertTrue(verse.y < full.y)

            quote.value = null
            advance(100)
            assertNull(find("山高，\n水长。"))
            val captionOnly = assertNotNull(find("盒子 v1"))
            assertTrue(captionOnly.y < full.y)

            quote.value = "  "
            advance(100)
            assertNull(find("  "))
            assertEquals(captionOnly, find("盒子 v1"))
        }
    }

    @Test fun emptyContentDoesNotLeaveAnEmptyNode() = InputScene.run(InputProfile.Touch, {
        Epigraph(null, caption = " ", modifier = Modifier.semantics { contentDescription = "题记" })
    }) {
        assertNull(find("题记"))
    }
}

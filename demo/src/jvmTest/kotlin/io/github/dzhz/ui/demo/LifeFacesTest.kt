package io.github.dzhz.ui.demo

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.board.CardFace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@OptIn(ExperimentalComposeUiApi::class)
class LifeFacesTest {
    @Test fun detailUsesTheSameLocalizedContentAndIconWithoutRetainingBoardActions() {
        val english = mutableStateOf(false)
        val key = mutableStateOf("weather")
        val done = mutableStateOf(emptySet<String>())
        val actions = mutableListOf<String>()
        lateinit var home: Map<String, CardFace>
        lateinit var detail: CardFace
        val scene = ImageComposeScene(100, 100, Density(1f)) {
            DemoLocale(english.value) {
                val locale = if (english.value) "en" else "zh"
                val faces = lifeFaces(done.value, 3, { done.value += it }, { actions += "drink" }, { actions += "$locale/$it" })
                val current = lifeFace(key.value)
                SideEffect {
                    home = faces
                    detail = current
                }
            }
        }
        try {
            var now = 0L
            fun frame() {
                now += 16_000_000
                scene.render(now).close()
            }
            val keys = firstLayout(listOf("A", "B", "C")).groups.flatMap { group -> group.tiles.map { it.faceKey } }
            for (language in listOf(false, true)) {
                english.value = language
                for (id in keys) {
                    key.value = id
                    frame()
                    assertEquals(keys, home.keys.toList())
                    val card = home.getValue(id)
                    assertSame(card.icon, detail.icon)
                    assertEquals(card, detail.copy(onClick = card.onClick, onLink = card.onLink))
                    detail.onClick()
                }
                home.getValue("weather").onClick()
            }
            home.getValue("water").onClick()
            assertEquals(listOf("zh/weather", "en/weather", "drink"), actions)
            key.value = "todo"
            home.getValue("todo").onLink!!("rent")
            frame()
            assertEquals("Done", home.getValue("todo").lines.first().detail)
            assertEquals("Morning", detail.lines.first().detail)
        } finally {
            scene.close()
        }
    }
}

package io.github.dzhz.ui.media

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RouteMapInputTest {
    @Test fun readsInRouteOrderAndKeepsAttributionOutsideMap() = InputScene.run(InputProfile.Touch, {
        RouteMap(
            listOf(RouteMark(0f, 0f, "北门", 3), RouteMark(1f, 1f, "南门", 1)),
            attribution = "示意图",
        ) {
            Spacer(Modifier.fillMaxSize().semantics { contentDescription = "底图" })
        }
    }) {
        val center = assertNotNull(find("底图"))
        assertEquals(center, find("3 北门，1 南门"))
        assertTrue(assertNotNull(find("示意图")).y > center.y * 2)
    }
}

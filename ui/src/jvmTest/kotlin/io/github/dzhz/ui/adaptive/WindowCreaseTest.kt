package io.github.dzhz.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import io.github.dzhz.ui.theme.DzhzTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowCreaseTest {
    private val origin = IntOffset(100, 30)
    private val size = IntSize(900, 600)

    @Test fun splitAccountsForDockAndRightToLeft() {
        val fold = IntRect(500, 0, 524, 660)
        val left = IntRect(0, 0, 400, 600)
        val right = IntRect(424, 0, 900, 600)
        assertEquals(left to right, splitAtCrease(fold, origin, size, 180, false))
        assertEquals(right to left, splitAtCrease(fold, origin, size, 180, true))
    }

    @Test fun horizontalFoldOnlySplitsWhenItSpansBothEdges() {
        val fold = IntRect(0, 325, 1000, 335)
        assertEquals(
            IntRect(0, 0, 900, 295) to IntRect(0, 305, 900, 600),
            splitAtCrease(fold, origin, size, 180, true),
        )
        assertNull(splitAtCrease(IntRect(150, 325, 1000, 335), origin, size, 180, false))
        assertNull(splitAtCrease(IntRect(0, 99, 1000, 109), origin, size, 180, false))
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun twoPaneAvoidsHingeAndKeepsDividerWhenHeightIsUnbounded() {
        for (scrollable in listOf(false, true)) {
            var at = IntOffset.Zero
            var measured = IntSize.Zero
            val scene = ImageComposeScene(600, 400) {
                DzhzTheme(dark = false) {
                    CompositionLocalProvider(LocalWindowCreasePx provides IntRect(270, 0, 290, 400)) {
                        val scroll = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
                        TwoPane(
                            twoPane = true,
                            modifier = scroll,
                            listWidth = 210.dp,
                            list = { Box(Modifier.height(450.dp)) },
                            detail = {
                                Box(Modifier.fillMaxSize().height(470.dp).onGloballyPositioned {
                                    at = it.positionInRoot().round()
                                    measured = it.size
                                })
                            },
                        )
                    }
                }
            }
            try {
                scene.render(0).close()
                assertEquals(IntOffset(if (scrollable) 211 else 290, 0), at)
                assertEquals(if (scrollable) IntSize(389, 470) else IntSize(310, 400), measured)
            } finally {
                scene.close()
            }
        }
    }
}

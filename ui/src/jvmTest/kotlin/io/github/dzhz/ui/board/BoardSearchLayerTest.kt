package io.github.dzhz.ui.board

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardSearchLayerTest {
    @Test fun fadingResultsBlockBothTheOldActionAndTheCardUnderneath() {
        var visible by mutableStateOf(true)
        val clicks = mutableListOf<String>()
        InputScene.run(InputProfile.Touch, {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().clickable { clicks += "卡片" })
                BoardSearchLayer(visible, 0.dp) {
                    Box(Modifier.fillMaxSize().clickable { clicks += "结果" })
                }
            }
        }) {
            val at = Offset(200f, 400f)
            touchDown(at); touchUp(at)
            assertEquals(listOf("结果"), clicks)
            visible = false
            repeat(7) { frame() }
            touchDown(at); touchUp(at)
            assertEquals(listOf("结果"), clicks)
            advance(180)
            touchDown(at); touchUp(at)
            assertEquals(listOf("结果", "卡片"), clicks)
        }
    }
}

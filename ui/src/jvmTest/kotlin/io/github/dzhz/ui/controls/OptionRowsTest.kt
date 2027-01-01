package io.github.dzhz.ui.controls

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class OptionRowsTest {
    /** 单选的一组：读屏念成单选，点了只换选中的那项，用不了的点不动。 */
    @Test fun singleChoiceRowsAreRadioButtons() {
        var picked by mutableIntStateOf(0)
        InputScene.run(InputProfile.Touch, {
            AppOptionGroup(Modifier.selectableGroup()) {
                listOf("本机", "家庭", "节假日").forEachIndexed { i, name ->
                    AppCheckRow(name, i == picked, note = "说明", multiple = false, enabled = i != 2) { picked = i }
                }
            }
        }) {
            frame()
            val row = assertNotNull(findNode("家庭"))
            assertEquals(Role.RadioButton, row.config.getOrNull(SemanticsProperties.Role))
            assertEquals(false, row.config.getOrNull(SemanticsProperties.Selected))
            val at = row.boundsInRoot.center
            touchDown(at); touchUp(at); frame()
            assertEquals(1, picked)
            assertEquals(true, assertNotNull(findNode("家庭")).config.getOrNull(SemanticsProperties.Selected))
            val off = assertNotNull(find("节假日"))
            touchDown(off); touchUp(off); frame()
            assertEquals(1, picked)
        }
    }
}

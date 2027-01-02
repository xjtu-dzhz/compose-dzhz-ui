package io.github.dzhz.ui.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.DesktopGraphics
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.InputScene
import io.github.dzhz.ui.overlay.OverlayHost
import io.github.dzhz.ui.surface.Touch
import kotlin.math.roundToInt
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class AppDatePickerDialogTest {
    private var picked: LocalDate? = null
    private var dismissed = 0

    @AfterTest fun off() { DesktopGraphics.accelerated = false }

    @Test fun tapADayThenConfirm() = scene {
        shot("calendar")
        tap("12月24日 周四")
        tap("确定")
        assertEquals(LocalDate(2026, 12, 24), picked)
    }

    @Test fun arrowsOnlyBrowse() = scene {
        tap("下个月")
        assertNotNull(find("2027年1月"))
        tap("确定")
        assertEquals(LocalDate(2026, 12, 17), picked)
    }

    /** 退远挑月份也只是看，不改已经选的那天。 */
    @Test fun monthGridOnlyBrowses() = scene {
        tap("选择年月")
        tap("下一年")
        shot("calendar-months")
        tap("2027年3月")
        assertNotNull(find("2027年3月"))
        assertNotNull(find("3月31日 周三"))
        tap("确定")
        assertEquals(LocalDate(2026, 12, 17), picked)
    }

    @Test fun keyboardMovesTheDay() = scene {
        press(Key.DirectionDown)
        press(Key.DirectionLeft)
        tap("确定")
        assertEquals(LocalDate(2026, 12, 23), picked)
    }

    /** 取消只有一颗小圆钮，按了就关，不交日期。 */
    @Test fun cancelClosesWithoutPicking() = scene {
        tap("取消")
        assertEquals(1, dismissed)
        assertEquals(null, picked)
    }

    /** 窄屏上一列比圆还窄：周一那格的圆不能碰到边，碰到就会被翻页的边裁成平的。 */
    @Test fun theMarkStaysInsideANarrowColumn() = scene(width = 320) {
        tap("12月14日 周一")
        shot("calendar-320")
        val chosen = assertNotNull(findNode("12月14日 周一")).boundsInRoot
        val other = assertNotNull(findNode("12月21日 周一")).boundsInRoot
        val x = chosen.left.roundToInt()
        assertEquals(luminance(x, other.center.y.roundToInt()), luminance(x, chosen.center.y.roundToInt()), 0.03f)
    }

    /** 翻走以后「今天」出来，年月、箭头仍然一个挨一个，谁也不压着谁。 */
    @Test fun theMonthRowFitsANarrowDialog() = scene(width = 320) {
        tap("下个月")
        shot("calendar-320-away")
        val month = assertNotNull(findNode("选择年月")).boundsInRoot
        val back = assertNotNull(findNode("上个月")).boundsInRoot
        val next = assertNotNull(findNode("下个月")).boundsInRoot
        assertTrue(month.right <= back.left && back.right <= next.left, "$month $back $next")
        assertEquals(36f, next.width, 0.5f)
        // 「今天」不再来抢地方，年月那颗胶囊放得下整行字
        assertTrue(month.width >= 100f, "$month")
    }

    /** 系统字号放大一倍，月历和两颗按钮都还在原位，照常能选。 */
    @Test fun largeTextStillPicks() = scene(width = 360, fontScale = 2f) {
        tap("12月14日 周一")
        shot("calendar-large-text")
        tap("确定")
        assertEquals(LocalDate(2026, 12, 14), picked)
    }

    private fun InputScene.tap(label: String) {
        val at = assertNotNull(find(label), label)
        touchDown(at); touchUp(at); advance(800)
    }

    private fun scene(width: Int = 400, fontScale: Float = 1f, test: InputScene.() -> Unit) {
        DesktopGraphics.accelerated = true
        InputScene.run(InputProfile.Touch, {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                Box(Modifier.width(width.dp)) {
                    OverlayHost {
                        Box(Modifier.fillMaxSize())
                        AppDatePickerDialog(
                            true, "截止日期", LocalDate(2026, 12, 17), LocalDate(2026, 1, 1), LocalDate(2028, 12, 31), { dismissed++ }, { picked = it },
                            today = { LocalDate(2026, 12, 3) },
                        )
                    }
                }
            }
        }, { advance(600); test() })
    }
}

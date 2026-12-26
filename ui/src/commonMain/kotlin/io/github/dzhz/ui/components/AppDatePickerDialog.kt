package io.github.dzhz.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import io.github.dzhz.ui.glass.coui.CouiCalendarDefaults
import io.github.dzhz.ui.glass.coui.CouiCalendarPicker
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.util.todayOnCampus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 选一个日期：月历，点上面的年月换成年月日滚轮。各端同一个样子。
 *
 * 键盘：方向键挪一天、一周，Home / End 到这周的头尾，PageUp / PageDown 翻月（按住 Shift 翻年），回车确定，Esc 关掉。
 */
@Composable
fun AppDatePickerDialog(
    show: Boolean,
    title: String,
    date: LocalDate,
    minDate: LocalDate,
    maxDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    var chosen by remember(show) { mutableStateOf(date) }
    // 开着跨过零点时上下界会变：每次都按当前的界限收住
    val picked = chosen.coerceIn(minDate, maxDate)
    RoundDialog(show, onDismiss, title.ifBlank { "选择日期" }) {
        val scheme = MiuixTheme.colorScheme
        val dark = LocalIsDarkTheme.current
        val focus = remember { FocusRequester() }
        // 弹窗内容第一帧才挂上焦点树，早一帧要不到
        LaunchedEffect(Unit) { withFrameNanos { }; runCatching { focus.requestFocus() } }
        Column {
            CouiCalendarPicker(
                value = picked,
                onValueChange = { chosen = it },
                minDate = minDate,
                maxDate = maxDate,
                today = remember { todayOnCampus() },
                modifier = Modifier.focusRequester(focus)
                    .calendarKeys(onMove = { chosen = it(picked).coerceIn(minDate, maxDate) }, onEnter = { onConfirm(picked) })
                    .focusable(),
                dark = dark,
                accent = scheme.primary,
                colors = CouiCalendarDefaults.colors(scheme.onSurface, scheme.onPrimary, dark),
            )
            DialogButtons("确定", { onConfirm(picked) }, cancel = "取消", onCancel = onDismiss)
        }
    }
}

private fun Modifier.calendarKeys(onMove: ((LocalDate) -> LocalDate) -> Unit, onEnter: () -> Unit): Modifier = onKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
        onEnter()
        return@onKeyEvent true
    }
    val move = calendarMove(event.key, event.isShiftPressed) ?: return@onKeyEvent false
    onMove(move)
    true
}

/** 这个键把选中的日期挪到哪；和月历无关的键是 null。 */
internal fun calendarMove(key: Key, shift: Boolean): ((LocalDate) -> LocalDate)? {
    val page = if (shift) DateTimeUnit.YEAR else DateTimeUnit.MONTH
    return when (key) {
        Key.DirectionLeft -> { { it.minus(1, DateTimeUnit.DAY) } }
        Key.DirectionRight -> { { it.plus(1, DateTimeUnit.DAY) } }
        Key.DirectionUp -> { { it.minus(1, DateTimeUnit.WEEK) } }
        Key.DirectionDown -> { { it.plus(1, DateTimeUnit.WEEK) } }
        Key.MoveHome -> { { it.minus(it.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY) } }
        Key.MoveEnd -> { { it.plus(7 - it.dayOfWeek.isoDayNumber, DateTimeUnit.DAY) } }
        Key.PageUp -> { { it.minus(1, page) } }
        Key.PageDown -> { { it.plus(1, page) } }
        else -> null
    }
}

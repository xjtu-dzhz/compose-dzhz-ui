package io.github.dzhz.ui.controls

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.theme.TextSizes
import io.github.dzhz.ui.util.todayHere
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * 选一个日期，月历见 [DayCalendar]。各端同一个样子。取消、确定是标题右边的两颗小圆钮，不另占一行。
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
    /** 今天是哪天，默认按手机的时区。 */
    today: () -> LocalDate = ::todayHere,
) {
    val words = LocalUiWords.current
    RoundDialog(show, onDismiss) {
        // 跟着弹窗的内容走：收起途中不跳回原来那天，下次打开再从头来
        var chosen by remember { mutableStateOf(date) }
        // 开着跨过零点时上下界会变：每次都按当前的界限收住
        val picked = chosen.coerceIn(minDate, maxDate)
        val focus = remember { FocusRequester() }
        // 弹窗内容第一帧才挂上焦点树，早一帧要不到
        LaunchedEffect(Unit) { withFrameNanos { }; runCatching { focus.requestFocus() } }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Text(
                    title.ifBlank { words.dates.pick }, Modifier.weight(1f).padding(start = 4.dp), fontSize = TextSizes.Body, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                RoundTap(words.cancel, onDismiss, Modifier.size(40.dp)) { Icon(Glyphs.Close, null, Modifier.size(20.dp), tint = it) }
                RoundTap(words.ok, { onConfirm(picked) }, Modifier.size(40.dp), primary = true) { Icon(Glyphs.Check, null, Modifier.size(20.dp), tint = it) }
            }
            DayCalendar(
                value = picked,
                onValueChange = { chosen = it },
                minDate = minDate,
                maxDate = maxDate,
                today = remember { today() },
                // 横屏、分屏放不下时月历自己滚，标题和按钮一直露着
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).focusRequester(focus)
                    .calendarKeys(onMove = { chosen = it(picked).coerceIn(minDate, maxDate) }, onEnter = { onConfirm(picked) })
                    .focusable(),
            )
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

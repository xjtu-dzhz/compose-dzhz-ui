package io.github.dzhz.ui.demo.app

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.demo.tr
import io.github.dzhz.ui.feedback.Bubble
import io.github.dzhz.ui.feedback.TypingDots
import io.github.dzhz.ui.fields.MessageField
import io.github.dzhz.ui.fields.SendKey
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.overlay.DockDetent
import io.github.dzhz.ui.overlay.DockSheet
import io.github.dzhz.ui.overlay.DockSheetState
import io.github.dzhz.ui.overlay.ElementAnchor
import io.github.dzhz.ui.overlay.OverlayLayer
import io.github.dzhz.ui.overlay.dockMarkFrom
import io.github.dzhz.ui.overlay.dockMarkTo
import io.github.dzhz.ui.surface.BubbleTail
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
/** 随手记：栏上站着的那颗按钮，点开后整条栏长成输入条，记下第一句再长成一页。 */
@Stable
internal class NoteState {
    val sheet = DockSheetState()
    var open by mutableStateOf(false)
    val lines = mutableStateListOf<String>()
}

@Composable
internal fun NoteKey(note: NoteState, modifier: Modifier = Modifier) {
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall2, follow = false)
    Box(
        modifier.graphicsLayer { alpha = if (note.sheet.holdsDock) 0f else 1f }.size(48.dp).touchable(touch)
            .solidSurface(touch, ContinuousCapsule, DzhzTheme.colors.accent, solid = true, raised = { 1f })
            .clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { note.open = true },
        Alignment.Center,
    ) { Icon(SoftIcons.Spark.duo, tr("随手记", "Quick note"), Modifier.size(24.dp).dockMarkFrom(note.sheet), tint = DzhzTheme.colors.onAccent) }
}

@Composable
internal fun NoteSheet(note: NoteState, dock: ElementAnchor?) {
    val state = note.sheet
    val scope = rememberCoroutineScope()
    var shown by remember { mutableStateOf(false) }
    if (note.open) shown = true
    if (!shown) return
    var text by remember { mutableStateOf("") }
    val height = remember { mutableFloatStateOf(0f) }
    val focus = remember { FocusRequester() }
    val replies = listOf(
        tr("记下了，放进今天的待办。", "Noted. It is on today's list."),
        tr("好，出门前提醒你。", "Sure, I will remind you before you leave."),
        tr("收好了，在「我的」里能找到。", "Saved. You will find it under Me."),
    )
    OverlayLayer(interactive = note.open, zIndex = 4f) {
        DockSheet(
            state, note.open, { note.open = false }, dock, { height.floatValue }, onClosed = { shown = false }, onOpen = { runCatching { focus.requestFocus() } },
            floor = if (note.lines.isEmpty()) DockDetent.Bar else DockDetent.Half,
            mark = { Icon(SoftIcons.Spark.duo, null, Modifier.size(24.dp), tint = DzhzTheme.colors.accent) },
        ) { small ->
            Column(Modifier.fillMaxSize()) {
                if (small) Spacer(Modifier.weight(1f)) else LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 36.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                ) {
                    itemsIndexed(note.lines) { index, line ->
                        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                            Bubble(Modifier.align(Alignment.End), BubbleTail.TopEnd, DzhzTheme.colors.accent) { Text(line, color = DzhzTheme.colors.onAccent) }
                            Reply(replies[index % replies.size])
                        }
                    }
                }
                Box(Modifier.onSizeChanged { height.floatValue = it.height.toFloat() }.padding(if (small) 0.dp else 10.dp)) {
                    MessageField(
                        text, { text = it }, tr("记一句，例如：六点去取花", "Jot something down, e.g. flowers at six"), focusRequester = focus,
                        fill = if (small) Color.Transparent else Color.Unspecified,
                        leading = { Box(Modifier.size(42.dp), Alignment.Center) { Icon(SoftIcons.Spark.duo, null, Modifier.size(24.dp).dockMarkTo(state), tint = DzhzTheme.colors.accent) } },
                        trailing = { SendKey({ note.lines += text.trim(); text = ""; scope.launch { state.moveTo(DockDetent.Half) } }, enabled = text.isNotBlank()) },
                    )
                }
            }
        }
    }
}

/** 先是三个点，想一会儿再变成那句话。 */
@Composable
private fun ColumnScope.Reply(text: String) {
    var ready by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(900); ready = true }
    Bubble(Modifier.align(Alignment.Start).animateContentSize(), BubbleTail.TopStart) { SoftSwap(ready) { if (it) Text(text) else TypingDots() } }
}

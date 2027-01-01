package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import io.github.dzhz.ui.motion.LocalReducedEffects
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.OnSheet
import io.github.dzhz.ui.theme.Corners
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 屏幕中间的小对话框：要用户回答是或否、填一两项时用。看内容、挑选项、填长表单用底部的 [RoundSheet]。
 * 放在正中略偏下，拇指够得着；键盘弹出时整体上移。点外部、返回键关闭，返回手势跟手缩小。
 *
 * 给了 [anchor]（点出它的那个按钮、卡片、列表行），而且元素挂了 [morphSource] / [morphAnchor]，就从元素那里长出来、收起时缩回去；
 * 元素里那一行字挂 [rememberMorphSharedText]，会一路飞成对话框标题。没给、或打开那一刻元素不在屏上，就在中间弹出。
 * 要看到收起的过程，得让它留在组合里、改 [show]。[onClosed] 在收起演完时调；[zIndex] 大的压在上面。
 *
 * [content] 是说明下面的内容，按钮用 [DialogButtons]。平时画在主窗口的 [OverlayHost] 里；主窗口上面压着自带窗口的抽屉，
 * 或调用处没有宿主（桌面端、别的窗口里）时，自己另开一个透明窗口来画，样子一样。
 */
@Composable
fun RoundDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    summary: String? = null,
    allowDismiss: Boolean = true,
    backgroundColor: Color = LayerColors.sheet,
    anchor: ElementAnchor? = null,
    zIndex: Float = 0f,
    onClosed: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismissRequest)
    val closed by rememberUpdatedState(onClosed)
    val host = rememberOverlayHost()
    // 打开着、或收起还没演完。收完就整个移出，下面记着的东西每次打开都是新的
    var present by remember { mutableStateOf(false) }
    SideEffect { if (show) present = true }
    if (!show && !present) return
    val state = remember { RoundDialogState() }
    val growth = remember { ElementGrowth() }
    // 没指定从哪儿长出来，就是刚点的那个按钮（见 TapOrigin）；只在打开那一刻认一次
    val reduced = LocalReducedEffects.current
    val origin = remember {
        if (anchor === ElementAnchor.None || reduced) null
        else anchor ?: Snapshot.withoutReadObservation { host?.tapped }
    }
    // 只在打开那一刻定，开着的时候不换：画在哪个窗口、从哪儿出来。不订阅元素位置，它每次排版都在变
    val ownWindow = remember { host == null || host.sheets.anyWindowOpen }
    var growing by remember {
        mutableStateOf(!ownWindow && Snapshot.withoutReadObservation { origin?.appearance is MorphAppearance && origin.boundsInWindow != null })
    }
    LaunchedEffect(show) {
        if (show) {
            if (growing) growth.open() else state.open()
        } else {
            if (growing && !growth.close { host?.let { h -> origin?.startIn(h) } }) {
                state.show()
                growing = false
            }
            state.close()
            present = false
            closed()
        }
    }
    // 覆盖层在窗口根部，页面切走了它不会跟着走
    if (!LocalPageVisible.current.value) return

    val pane = title ?: LocalUiWords.current.dialog
    val body: @Composable (Modifier, (TextLayoutResult) -> Unit) -> Unit = { titleModifier, onTitle -> DialogBody(title, summary, titleModifier, onTitle, content) }
    if (growing && host != null && origin != null) {
        // 覆盖层替元素画着的这段时间，元素藏起来（一次硬切，不淡）
        origin.CoverWhile { growth.coversElement && !growth.lost }
        ElementDialogLayer(growth, host, origin, show, pane, allowDismiss, { dismiss() }, backgroundColor, zIndex, body)
        return
    }
    if (ownWindow) {
        val privacy = LocalOverlayPrivacy.current
        Dialog({ if (allowDismiss) dismiss() }, DialogProperties(usePlatformDefaultWidth = false)) {
            OverlayHost(Modifier.guardOverlay(privacy)) { DialogLayer(state, show, { dismiss() }, pane, allowDismiss, backgroundColor, Color.Transparent, zIndex, body) }
        }
    } else {
        DialogLayer(state, show, { dismiss() }, pane, allowDismiss, backgroundColor, DzhzTheme.colors.scrim, zIndex, body)
    }
}

/** 问的是「某一项」时用这一种：[item] 给了就打开，变成 null 就收起，收完之前标题、说明和内容一直是刚才那一项。其余参数同上面那种。 */
@Composable
fun <T : Any> RoundDialog(
    item: T?,
    onDismissRequest: () -> Unit,
    title: (T) -> String? = { null },
    summary: (T) -> String? = { null },
    allowDismiss: Boolean = true,
    backgroundColor: Color = LayerColors.sheet,
    anchor: ElementAnchor? = null,
    zIndex: Float = 0f,
    onClosed: () -> Unit = {},
    content: @Composable (T) -> Unit,
) {
    val shown = rememberShownItem(item)
    RoundDialog(
        show = item != null, onDismissRequest = onDismissRequest, title = shown?.let(title), summary = shown?.let(summary), allowDismiss = allowDismiss,
        backgroundColor = backgroundColor, anchor = anchor, zIndex = zIndex, onClosed = onClosed,
    ) { if (shown != null) content(shown) }
}

/** 对话框能占的地方：让开系统栏和键盘，四周再空一圈。 */
@Composable
internal fun Modifier.dialogRoom(): Modifier = fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
    .padding(horizontal = RoundDialogDefaults.OutsideHorizontal, vertical = RoundDialogDefaults.OutsideVertical)

/** 标题、说明和内容。弹出来的、从元素长出来的都用这一份，两种画法才换得了手。 */
@Composable
private fun DialogBody(title: String?, summary: String?, titleModifier: Modifier, onTitle: (TextLayoutResult) -> Unit, content: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().padding(RoundDialogDefaults.Inside),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    if (title != null) {
        Text(
            title, titleModifier.fillMaxWidth(), style = DzhzTheme.type.title, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, onTextLayout = onTitle,
        )
    }
    if (summary != null) {
        Text(
            // 说明太长时它自己滚，下面的按钮一直露着
            summary, Modifier.padding(top = 8.dp).weight(1f, fill = false).verticalScroll(rememberScrollState()), textAlign = TextAlign.Center,
            style = DzhzTheme.type.small, color = DzhzTheme.colors.muted,
        )
    }
    Column((if (summary == null) Modifier.weight(1f, fill = false) else Modifier).fillMaxWidth().padding(top = if (title != null || summary != null) 20.dp else 0.dp)) {
        CompositionLocalProvider(LocalTapOrigins provides false) { OnSheet { content() } }
    }
}

/** [scrim] 是遮罩；自己另开窗口时系统已经压暗了后面，给透明。 */
@Composable
private fun DialogLayer(
    state: RoundDialogState,
    show: Boolean,
    dismiss: () -> Unit,
    pane: String,
    allowDismiss: Boolean,
    backgroundColor: Color,
    scrim: Color,
    zIndex: Float,
    body: @Composable (Modifier, (TextLayoutResult) -> Unit) -> Unit,
) {
    state.back.Answer(show)
    OverlayLayer(
        interactive = show, panelTop = null, shrinks = true,
        zIndex = zIndex,
        scrim = { scrim.copy(alpha = scrim.alpha * state.alpha) },
        onOutsideTap = { if (allowDismiss) dismiss() },
        onBack = { if (allowDismiss) dismiss() },
        backGesture = state.back.takeIf { allowDismiss },
    ) {
        Box(Modifier.dialogRoom(), contentAlignment = RoundDialogDefaults.Position) {
            Box(
                Modifier
                    .widthIn(max = RoundDialogDefaults.MaxWidth)
                    .graphicsLayer {
                        alpha = state.alpha
                        scaleX = state.scale
                        scaleY = state.scale
                        shape = DialogShape
                        clip = true
                    }
                    .background(backgroundColor)
                    .closingInert(show)
                    .semantics { paneTitle = pane }
                    .overlayInitialFocus(show)
                    // 按在框里空白处不算点外部
                    .pointerInput(Unit) { detectTapGestures {} },
            ) { body(Modifier) {} }
        }
    }
}

/** 对话框底部的一两颗胶囊按钮，确认在右，横排放不下时在下。[danger] 时确认是红色。没给 [cancel] 就只有一颗。 */
@Composable
fun DialogButtons(
    confirm: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    cancel: String? = null,
    onCancel: () -> Unit = {},
    danger: Boolean = false,
    enabled: Boolean = true,
) = BoxWithConstraints(modifier.fillMaxWidth(), propagateMinConstraints = true) {
    // 高度有限时按完整内容测量，放不下就滚动。外层已经纵向滚动时，由外层负责。
    val scroll = if (constraints.hasBoundedHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier
    DialogButtonLayout(scroll) {
        if (cancel != null) PillButton(onCancel) {
            Text(cancel, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
        PillButton(onConfirm, primary = true, danger = danger, enabled = enabled) {
            Text(confirm, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun DialogButtonLayout(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { buttons, constraints ->
        if (buttons.size == 1) {
            val only = buttons.single().measure(constraints)
            return@Layout layout(only.width, only.height) { only.placeRelative(0, 0) }
        }
        // 按钮本身的自然宽度已算上内边距、最小热区以及文字装饰。能等分就等分，长的先借用短的余量。
        val (cancelButton, confirmButton) = buttons
        val gap = 12.dp.roundToPx()
        val cancelWidth = cancelButton.maxIntrinsicWidth(Constraints.Infinity)
        val confirmWidth = confirmButton.maxIntrinsicWidth(Constraints.Infinity)
        val wanted = cancelWidth + gap + confirmWidth
        val width = constraints.constrainWidth(wanted)
        val stacked = wanted > width
        val available = width - gap
        val firstWidth = if (stacked) width else (available / 2).coerceIn(cancelWidth, available - confirmWidth)
        val first = cancelButton.measure(Constraints.fixedWidth(firstWidth))
        val last = confirmButton.measure(Constraints.fixedWidth(if (stacked) width else available - firstWidth))
        val height = if (stacked) first.height + gap + last.height else maxOf(first.height, last.height)
        layout(width, constraints.constrainHeight(height)) {
            first.placeRelative(0, 0)
            if (stacked) last.placeRelative(0, first.height + gap) else last.placeRelative(firstWidth + gap, 0)
        }
    }
}

private val DialogShape = ContinuousRoundedShape(RoundDialogDefaults.Corner)

/** 居中对话框的尺寸。 */
internal object RoundDialogDefaults {
    val Corner = Corners.Dialog
    val MaxWidth = 340.dp
    val OutsideHorizontal = 32.dp
    val OutsideVertical = 16.dp
    val Inside = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp)

    /** 正中略偏下，拇指够得着。 */
    val Position = BiasAlignment(horizontalBias = 0f, verticalBias = 0.12f)

    /** 从这么大弹出来。 */
    const val StartScale = 0.88f
}

@Stable
private class RoundDialogState {
    private val shown = Animatable(0f)
    private val fade = Animatable(0f)

    /** 还在组合里：收起演完才为 false。 */
    var present by mutableStateOf(false)
        private set

    val alpha: Float get() = fade.value.coerceIn(0f, 1f)
    val scale: Float get() = (RoundDialogDefaults.StartScale + (1f - RoundDialogDefaults.StartScale) * shown.value) * back.factor

    suspend fun open() {
        present = true
        back.reset()
        coroutineScope {
            launch { fade.animateTo(1f, tween(120, easing = LinearEasing)) }
            launch { shown.animateTo(1f, spring(0.8f, 380f, 0.001f)) }
        }
    }

    /** 一下子就是开着的样子：从元素长出来的那种画法半路交过来时用。 */
    suspend fun show() {
        present = true
        back.reset()
        fade.snapTo(1f)
        shown.snapTo(1f)
    }

    /** 收得比弹出轻：只缩一点点就淡掉。 */
    suspend fun close() {
        if (!present) return
        coroutineScope {
            launch { fade.animateTo(0f, tween(140, easing = LinearEasing)) }
            launch { shown.animateTo(0.5f, tween(140)) }
        }
        shown.snapTo(0f)
        back.reset()
        present = false
    }

    val back = PullBack(reach = BACK_SHRINK)

    private companion object {
        const val BACK_SHRINK = 0.08f
    }
}

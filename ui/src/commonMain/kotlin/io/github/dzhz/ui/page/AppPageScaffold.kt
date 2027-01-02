package io.github.dzhz.ui.page

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.dzhz.ui.background.pageBackgroundColor
import io.github.dzhz.ui.nav.RecedingBody
import io.github.dzhz.ui.nav.TakeOverReceding

/**
 * 一页的骨架：正文铺满，顶栏、底栏、悬浮按钮、提示条盖在上面。正文从参数里拿到要让开多少：
 * 有顶栏让顶栏，没有就让状态栏，底下同理。外层已经让过的不再让一遍。
 * 上面打开下一页时只有正文往后退，顶栏、底栏、悬浮按钮留在原处。正文里再套一层骨架时，里层的栏算外层的正文，会跟着退；外层只当容器的传 `recedeBody = false`。
 *
 * @param recedeBody 正文由骨架来退；正文里自己用 `RecedingBody` 包了的、外层只当容器的给 `false`
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppPageScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    containerColor: Color = pageBackgroundColor,
    recedeBody: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) = AppPageScaffoldContent(
    modifier = modifier,
    topBar = topBar,
    bottomBar = bottomBar,
    floatingActionButton = floatingActionButton,
    snackbarHost = snackbarHost,
    contentWindowInsets = contentWindowInsets,
    containerColor = containerColor,
    recedeBody = recedeBody,
    content = content,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppPageScaffoldContent(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    snackbarHost: (@Composable () -> Unit)? = null,
    contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    containerColor: Color = pageBackgroundColor,
    recedeBody: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    val taken = remember { MutableWindowInsets() }
    val insets = remember(contentWindowInsets) { contentWindowInsets.exclude(taken) }
    val onTaken = remember { { now: WindowInsets -> taken.insets = now } }
    // 量完顶栏底栏才知道正文让多少，正文却先拿到这一份：同一份对象，量的时候换里面的数，不必多等一帧
    val room = remember { ScaffoldPadding() }
    TakeOverReceding()
    Box(
        modifier
            .onConsumedWindowInsetsChanged(onTaken)
            .background(containerColor)
            // 点在空白处也归这一页，不漏给底下那页
            .pointerInput(Unit) {},
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(LocalContentColor provides DzhzTheme.colors.ink) {
            SubcomposeLayout { constraints ->
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val left = insets.getLeft(this, layoutDirection)
                val right = insets.getRight(this, layoutDirection)
                val bottom = insets.getBottom(this)
                val inside = loose.offset(-left - right, -bottom)
                fun slot(name: ScaffoldSlot, body: @Composable () -> Unit): Measurable = subcompose(name) { Box { body() } }.first()

                val top = topBar?.let { slot(ScaffoldSlot.Top, it).measure(loose) }
                val dock = bottomBar?.let { slot(ScaffoldSlot.Bottom, it).measure(loose) }
                val action = floatingActionButton?.let { slot(ScaffoldSlot.Action, it).measure(inside) }
                val note = snackbarHost?.let { slot(ScaffoldSlot.Note, it).measure(inside) }

                val topHeight = top?.height ?: 0
                val dockHeight = dock?.height ?: 0
                val actionHeight = action?.height ?: 0

                // 悬浮按钮在底栏上面，提示条又在它上面
                val floor = if (dockHeight > 0) dockHeight else bottom
                val gap = 12.dp.roundToPx()
                val actionTop = floor + if (actionHeight > 0) actionHeight + gap else 0

                val bare = insets.asPaddingValues(this)
                room.now = PaddingValues.Absolute(
                    left = bare.calculateLeftPadding(layoutDirection),
                    top = if (topHeight > 0) topHeight.toDp() else bare.calculateTopPadding(),
                    right = bare.calculateRightPadding(layoutDirection),
                    bottom = if (dockHeight > 0) dockHeight.toDp() else bare.calculateBottomPadding(),
                )
                val body = slot(ScaffoldSlot.Body) { if (recedeBody) RecedingBody { content(room) } else content(room) }.measure(loose)

                layout(width, height) {
                    body.place(0, 0)
                    top?.place(0, 0)
                    note?.place((width - note.width + left - right) / 2, height - actionTop - note.height)
                    dock?.place(0, height - dockHeight)
                    if (action != null) {
                        val end = layoutDirection == LayoutDirection.Ltr
                        action.place(if (end) width - right - gap - action.width else left + gap, height - actionTop)
                    }
                }
            }
        }
    }
}

private enum class ScaffoldSlot { Top, Bottom, Action, Note, Body }

private class ScaffoldPadding : PaddingValues {
    var now by mutableStateOf(PaddingValues(0.dp))
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = now.calculateLeftPadding(layoutDirection)
    override fun calculateTopPadding(): Dp = now.calculateTopPadding()
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = now.calculateRightPadding(layoutDirection)
    override fun calculateBottomPadding(): Dp = now.calculateBottomPadding()
}

/** 保留退到下层的页面状态，屏蔽被覆盖内容的触摸和无障碍焦点。 */
fun Modifier.coveredPage(covered: Boolean): Modifier = if (!covered) this else this
    .semantics { hideFromAccessibility() }
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }

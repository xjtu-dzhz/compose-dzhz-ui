package io.github.dzhz.ui.page

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 侧栏离可用区域边上多远。 */
val SideDockGap = 12.dp

/**
 * 停在一侧下角的导航栏，宽屏用，里面放 [io.github.dzhz.ui.glass.GlassSideBar]。铺满整个窗口、盖在页面上面，空的地方不接触摸。
 *
 * 进出和 [SinkingDock] 是同一套，只是往自己那一侧退：先收短一截再退出去，回来时边进边舒展。[state] 同样只报停稳后的位置。
 * 正文用 [sideDockInsets] 给它让位，背景可以照样铺满。
 *
 * @param away 有别的页盖在上面
 * @param onRight 停在右侧，否则左侧
 * @param fold 把屏幕隔开或挡住一条的折痕、铰链，窗口坐标；栏只停在它的一边，不压在上面
 * @param peek 返回手势拖着时露出来几成，见 [SinkingDock]
 * @param perch 站在栏边上的东西：贴着栏朝里的那条边，和栏一样高，自己不占地方。越过那条边的部分不画，可以从栏后面探出来
 */
@Composable
fun SideDock(
    away: Boolean,
    onRight: Boolean,
    modifier: Modifier = Modifier,
    state: DockState = rememberDockState(),
    fold: Rect? = null,
    insets: WindowInsets = sideDockSafeInsets(),
    peek: () -> Float = { 0f },
    perch: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = rememberDockMotion(away, state, peek)
    Layout(
        content = {
            Box(Modifier.layoutId(DockPart.Perch).clipBehindDock(onRight), content = perch)
            if (motion.present) DockBar(state, content)
        },
        modifier = modifier.fillMaxSize().onGloballyPositioned { state.slot = it },
    ) { measurables, constraints ->
        val whole = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val pane = sideDockPane(whole.inside(insets, this, layoutDirection), fold, onRight, this).deflate(SideDockGap.toPx())
        val bar = measurables.firstOrNull { it.layoutId == DockPart.Bar }?.measure(
            Constraints(maxWidth = pane.width.roundToInt().coerceAtLeast(0), maxHeight = pane.height.roundToInt().coerceAtLeast(0)),
        )
        state.slotSize = IntSize(constraints.maxWidth, constraints.maxHeight)
        if (bar != null) state.measured(IntSize(bar.width, bar.height))
        val full = state.full
        state.rest = Offset(if (onRight) pane.right - full.width else pane.left, pane.bottom - full.height)
        val body = state.body ?: Rect.Zero
        val standing = measurables.first { it.layoutId == DockPart.Perch }.measure(Constraints.fixedHeight(body.height.roundToInt()))
        layout(constraints.maxWidth, constraints.maxHeight) {
            if (bar != null) {
                val rest = state.rest
                // 影子比栏宽出一截，退到底时一起出屏
                val out = (if (onRight) whole.right - rest.x else rest.x + bar.width) + 24.dp.toPx()
                bar.place(
                    (rest.x + out * motion.sunk.value * if (onRight) 1f else -1f).roundToInt(),
                    // 收短时往自己的中间收
                    (rest.y + (full.height - bar.height) / 2f).roundToInt(),
                )
            }
            standing.place((if (onRight) body.left - standing.width else body.right).roundToInt(), body.top.roundToInt(), -1f)
        }
    }
}

/** 正文给 [SideDock] 让出的左右和底边。[width] 是栏宽，[beside] 是栏边上还要留多少（站着东西时）。参数和 [SideDock] 给成一样的。 */
@Composable
fun sideDockInsets(
    onRight: Boolean,
    width: Dp,
    beside: Dp = 0.dp,
    fold: Rect? = null,
    insets: WindowInsets = sideDockSafeInsets(),
    /** 不放侧栏时正文本来就要让开的。 */
    content: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
): PaddingValues {
    val window = LocalWindowInfo.current.containerSize
    val direction = LocalLayoutDirection.current
    return with(LocalDensity.current) {
        val whole = Rect(0f, 0f, window.width.toFloat(), window.height.toFloat())
        val pane = sideDockPane(whole.inside(insets, this, direction), fold, onRight, this)
        val taken = (if (onRight) whole.right - pane.right else pane.left) + (SideDockGap + width + beside).toPx()
        PaddingValues.Absolute(
            left = maxOf(content.getLeft(this, direction).toFloat(), if (onRight) 0f else taken).toDp(),
            right = maxOf(content.getRight(this, direction).toFloat(), if (onRight) taken else 0f).toDp(),
            bottom = content.getBottom(this).toDp(),
        )
    }
}

/** 侧栏避开系统栏、挖孔，也避开两侧的返回手势区。键盘弹出时它不动。 */
@Composable
fun sideDockSafeInsets(): WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.systemGestures)

private fun Rect.inside(insets: WindowInsets, density: Density, direction: LayoutDirection): Rect {
    val left = insets.getLeft(density, direction).toFloat().coerceIn(0f, width)
    val top = insets.getTop(density).toFloat().coerceIn(0f, height)
    return Rect(
        left, top,
        (width - insets.getRight(density, direction)).coerceAtLeast(left),
        (height - insets.getBottom(density)).coerceAtLeast(top),
    )
}

/** 靠栏的那条边以外不画，上下和另一边不限。 */
private fun Modifier.clipBehindDock(onRight: Boolean) = drawWithContent {
    val far = size.width + size.height
    clipRect(left = if (onRight) -far else 0f, top = -far, right = if (onRight) size.width else size.width + far, bottom = size.height + far) {
        this@drawWithContent.drawContent()
    }
}

private fun sideDockPane(safe: Rect, fold: Rect?, onRight: Boolean, density: Density): Rect =
    with(density) { sideDockPane(safe, fold, 226.dp.toPx(), 104.dp.toPx(), onRight) }

/**
 * 折痕把 [safe] 分成两块时栏停在哪一块：横的折痕优先下面那块，竖的优先栏自己那一侧；那一块小于 [minWidth]、[minHeight]、
 * 另一块又更大时才换过去。
 */
internal fun sideDockPane(safe: Rect, fold: Rect?, minWidth: Float, minHeight: Float, onRight: Boolean): Rect {
    if (fold == null) return safe
    if (fold.width > fold.height && fold.top < safe.bottom && fold.bottom > safe.top) {
        val above = fold.top.coerceIn(safe.top, safe.bottom)
        val below = fold.bottom.coerceIn(safe.top, safe.bottom)
        val room = safe.bottom - below
        return if (room >= minHeight || room >= above - safe.top) safe.copy(top = below) else safe.copy(bottom = above)
    }
    if (fold.height > fold.width && fold.left < safe.right && fold.right > safe.left) {
        val left = fold.left.coerceIn(safe.left, safe.right)
        val right = fold.right.coerceIn(safe.left, safe.right)
        val before = left - safe.left
        val after = safe.right - right
        val useRight = if (onRight) after >= minWidth || after >= before else before < minWidth && after > before
        return if (useRight) safe.copy(left = right) else safe.copy(right = left)
    }
    return safe
}

package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.motion.responseSpring
import io.github.dzhz.ui.motion.smooth
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/*
 * 对话框从点它的那个元素长出来、收起时缩回去（容器变形）。入口在 [RoundDialog]，元素交出了 [MorphAppearance]
 * （挂了 [morphSource] / [morphAnchor]，见 MorphSource.kt）才走到这里。
 *
 * 覆盖层在元素那一端照元素交出来的样子画（录下来的那一层，或它的「底 + 内容」），和元素逐像素一样；
 * 覆盖层替它画着的这段时间元素藏起来（[CoverWhile]），「元素藏」和「覆盖层画」读同一份状态，同一帧切换——
 * 整段只有打开、收起落定两次硬切。中途：元素里挂了共享字的那一行（消息标题、按钮文字）一路飞成对话框标题，
 * 两份换手时透明度之和恒为 1；元素的其余部分淡出和对话框内容淡入有一段重叠，任何一帧都有东西看得见。
 */

/** 元素表面此刻在覆盖层里的位置（不含按压缩放）：元素滚动、跟手时跟着动。 */
internal fun ElementAnchor.startIn(host: OverlayHostState): Rect? =
    (surfaceBoundsInWindow ?: boundsInWindow)?.translate(-host.originInWindow)

/**
 * [body] 是对话框里的内容，和普通对话框同一份；标题那一行挂上传进去的修饰符，才能由元素里的那行字飞过来。
 */
@Composable
internal fun ElementDialogLayer(
    motion: ElementGrowth,
    host: OverlayHostState,
    element: ElementAnchor,
    show: Boolean,
    pane: String,
    allowDismiss: Boolean,
    dismiss: () -> Unit,
    backgroundColor: Color,
    zIndex: Float,
    body: @Composable (titleModifier: Modifier, onTitleLayout: (TextLayoutResult) -> Unit) -> Unit,
) {
    motion.back.Answer(show)
    val appearance = element.appearance as? MorphAppearance
    val density = LocalDensity.current
    val rawStart: () -> Rect? = { element.startIn(host) }
    val endRadiusPx = with(density) { RoundDialogDefaults.Corner.toPx() }
    val dimColor = DzhzTheme.colors.scrim
    // 元素那一端的共享字（组合层模式登记在这里；录层模式在元素自己那里，见 faceText）、对话框标题那一端
    val overlayElementTitle = remember { MorphTextSlot() }
    val dialogTitle = remember { MorphTextSlot() }
    val titleMatcher = remember { SharedTextMatcher() }
    // 退场的末段只剩来源元素。透明的表单如果仍参与命中，closingInert 会吃掉再次点来源按钮的按下。
    // 继续测量，保持标题和回弹的终点，重新打开时立即恢复放置。
    val formVisible by remember(motion) { derivedStateOf { dialogContentAlpha(motion.sizeProgress) > 0f } }

    // 元素那一端的排版尺寸（元素原尺寸，取整）：覆盖层在那一端按它排元素的样子
    fun faceSize(): Pair<Int, Int>? {
        val raw = rawStart() ?: motion.lastStart ?: return null
        return raw.width.roundToInt().coerceAtLeast(1) to raw.height.roundToInt().coerceAtLeast(1)
    }

    // 变形的这一帧：容器矩形、圆角、尺寸进度。只在绘制 / 图层阶段调用，不触发重组
    fun geometry(): MorphGeometry? {
        val end = motion.end ?: return null
        val raw = rawStart()?.also { motion.lastStart = it } ?: motion.lastStart ?: end
        val s = motion.sizeProgress
        val t = s.coerceIn(0f, 1f)
        // 元素此刻的按压形变只在元素那一端起作用，长开时按尺寸进度减到零
        val press = appearance?.transform?.invoke() ?: ElementTransform.Identity
        val w = 1f - t
        val kx = 1f + (press.scaleX - 1f) * w
        val ky = 1f + (press.scaleY - 1f) * w
        val c = raw.center + press.translation * w
        val start = Rect(c.x - raw.width * kx / 2f, c.y - raw.height * ky / 2f, c.x + raw.width * kx / 2f, c.y + raw.height * ky / 2f)
        val top = with(density) { (appearance?.topCornerRadius ?: 0.dp).toPx() }
        val bottom = with(density) { (appearance?.bottomCornerRadius ?: 0.dp).toPx() }
        val elementSmooth = if (appearance?.smoothCorners == true) 1f else 0f
        return MorphGeometry(
            motion.frame(start, end), end, lerp(top, endRadiusPx, t), lerp(bottom, endRadiusPx, t), s,
            smooth = lerp(elementSmooth, 1f, t),
        )
    }

    // 共享字此刻是不是由覆盖层统一画（对话框标题那一行自己不画）：替元素画着、还没落定、元素那一端有共享字
    fun flying(): Boolean {
        if (appearance == null || !motion.coversElement || motion.lost || motion.settled) return false
        val slot = appearance.faceText(overlayElementTitle) ?: return false
        return slot.layout != null && slot.inkInRoot() != null
    }

    fun DrawScope.drawFlight() {
        val g = geometry() ?: return
        if (!flying()) return
        val slot = appearance?.faceText(overlayElementTitle) ?: return
        val (fw, _) = faceSize() ?: return
        val k = g.rect.width / fw
        val from = run {
            val layout = slot.layout ?: return@run null
            val local = slot.inkLocal() ?: return@run null
            val ink = slot.inkInRoot() ?: return@run null
            SharedTextEnd(layout, local, g.rect.topLeft + ink.center * k, k, k, slot.alpha)
        }
        val to = run {
            val layout = dialogTitle.layout ?: return@run null
            val local = dialogTitle.inkLocal() ?: return@run null
            val ink = dialogTitle.inkInRoot() ?: return@run null
            val k2 = (g.rect.width / g.end.width).takeIf { it.isFinite() && it > 0f } ?: 1f
            SharedTextEnd(layout, local, g.rect.topLeft + ink.center * k2, k2, k2)
        }
        clipPath(morphCornerPath(g.rect, g.top, g.bottom, g.smooth)) {
            drawSharedTextFlight(
                from, to, g.size.coerceIn(0f, 1f), sharedTitleSwap(g.size),
                toAlone = dialogContentAlpha(g.size), matcher = titleMatcher, fromAlone = dialogFaceAlpha(g.size),
            )
        }
    }

    OverlayLayer(
        interactive = show, panelTop = null, shrinks = true,
        zIndex = zIndex,
        scrim = {
            val fraction = when {
                motion.lost -> motion.fade.value
                motion.coversElement -> motion.sizeProgress
                else -> 0f
            }
            dimColor.copy(alpha = dimColor.alpha * fraction.coerceIn(0f, 1f))
        },
        // 不许关时点外部、返回键也由它吃掉，不漏给下面的页面
        onOutsideTap = { if (allowDismiss) dismiss() },
        onBack = { if (allowDismiss) dismiss() },
        backGesture = motion.back.takeIf { allowDismiss },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                // 只在「激活」期画：打开前（还在排版）不画，收起落定的同一帧停画——和元素藏 / 显读同一份状态
                .graphicsLayer { alpha = if (motion.lost) motion.fade.value else if (motion.coversElement) 1f else 0f }
                .drawBehind {
                    // 面板：从元素的轮廓、元素那块底的颜色长成对话框的圆角与底色
                    val g = geometry() ?: return@drawBehind
                    val panelAlpha = smooth(g.size / PanelFadeIn)
                    if (panelAlpha <= 0f) return@drawBehind
                    val from = appearance?.containerColor?.takeIf { it != Color.Unspecified } ?: backgroundColor
                    val color = lerp(from, backgroundColor, smooth(g.size / ColorBlend))
                    drawPath(morphCornerPath(g.rect, g.top, g.bottom, g.smooth), color.copy(alpha = color.alpha * panelAlpha))
                },
        ) {
            Box(Modifier.dialogRoom(), contentAlignment = RoundDialogDefaults.Position) {
                Box(
                    Modifier
                        .widthIn(max = RoundDialogDefaults.MaxWidth)
                        .layout { measurable, constraints ->
                            val form = measurable.measure(constraints)
                            layout(form.width, form.height) {
                                if (show || motion.lost || formVisible) {
                                    form.place(0, 0)
                                } else {
                                    // 透明内容不再放置，旋转或分窗时仍按外层占位更新动画终点。
                                    coordinates?.let { motion.end = Rect(it.positionInWindow() - host.originInWindow, it.size.toSize()) }
                                }
                            }
                        }
                        .onGloballyPositioned { motion.end = Rect(it.positionInWindow() - host.originInWindow, it.size.toSize()) }
                        .graphicsLayer {
                            // 内容按对话框排好的样子画，整体缩放到此刻容器的宽度、顶边对齐，裁到容器里
                            val g = geometry()
                            if (g == null || motion.settled) return@graphicsLayer
                            val k = (g.rect.width / g.end.width).takeIf { it.isFinite() && it > 0f } ?: 1f
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = k
                            scaleY = k
                            translationX = g.rect.left - g.end.left
                            translationY = g.rect.top - g.end.top
                            alpha = dialogContentAlpha(g.size)
                            shape = MorphSheetClipShape(Rect(0f, 0f, g.end.width, g.rect.height / k), g.top / k, g.bottom / k, g.smooth)
                            clip = true
                        }
                        // 变形图层之内的坐标：对话框标题的位置按它算（和图层的缩放分开）
                        .onGloballyPositioned { dialogTitle.root = it }
                        .closingInert(show)
                        // 对话框上的按下不落到遮罩上（遮罩那一下是「点外部关闭」）
                        .pointerInput(Unit) {}
                        .semantics { paneTitle = pane }
                        .overlayInitialFocus(show),
                ) {
                    body(
                        // 共享字飞着的时候这一行由覆盖层统一画（见 drawFlight），落定那一帧自己画回来
                        Modifier.onGloballyPositioned { dialogTitle.node = it }.drawWithContent { if (!flying()) drawContent() },
                    ) { dialogTitle.layout = it }
                }
            }
            // 元素那一端：照元素交出来的样子画一份元素（元素原尺寸排），缩放到此刻容器的宽度、顶边对齐，面板长开时淡去
            if (appearance != null) {
                val faceBackground = appearance.background
                Box(
                    Modifier
                        .layout { measurable, constraints ->
                            val (w, h) = faceSize() ?: (1 to 1)
                            val placeable = measurable.measure(Constraints.fixed(w, h))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.placeWithLayer(0, 0) {
                                    val g = geometry()
                                    if (g == null) {
                                        alpha = 0f
                                        return@placeWithLayer
                                    }
                                    val k = g.rect.width / w
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    scaleX = k
                                    scaleY = k
                                    translationX = g.rect.left
                                    translationY = g.rect.top
                                    alpha = dialogFaceAlpha(g.size)
                                    shape = MorphSheetClipShape(
                                        Rect(0f, 0f, g.rect.width / k, g.rect.height / k), g.top / k, g.bottom / k, g.smooth,
                                    )
                                    clip = true
                                }
                            }
                        },
                ) {
                    if (faceBackground != null) Box(Modifier.matchParentSize(), content = faceBackground)
                    MorphFaceContent(
                        appearance,
                        overlayElementTitle,
                        Modifier
                            .matchParentSize()
                            .onGloballyPositioned { overlayElementTitle.root = it }
                            .drawWithContent {
                                drawContent()
                                // 按压压暗、压在元素上的装饰：元素那一端和元素自己一样
                                val tint = appearance.highlight()
                                if (tint.alpha > 0f) drawRect(tint)
                                val decoration = appearance.decoration
                                if (decoration != null) clipRect { decoration() }
                            },
                    )
                }
                // 共享字：元素里那一行一路飞成对话框标题
                Spacer(Modifier.fillMaxSize().drawBehind { drawFlight() })
            }
        }
    }
}

/** 从元素长出来的那一份状态与动画。 */
@Stable
internal class ElementGrowth {
    /** 覆盖层组合着（打开到收起演完）。 */
    var visible by mutableStateOf(false)
        private set
    private var closing = false

    /**
     * 覆盖层正替元素画着它。元素藏不藏读它，覆盖层画不画也读它：
     * 两边在同一个窗口、读同一份状态，打开那一帧一个藏一个出，收起落定那一帧一个停一个回来。
     */
    var coversElement by mutableStateOf(false)

    /** 收起时元素已经不在了、对话框又还没展开：原地淡出，不再往回缩。 */
    var lost by mutableStateOf(false)

    /** 对话框排好后的位置（覆盖层坐标）。 */
    var end by mutableStateOf<Rect?>(null)

    /** 最后一次看到的元素位置：元素在收起途中没了时用它把这一帧画完。 */
    var lastStart: Rect? = null

    // 和顶栏圆钮变菜单（GlassMenuMotion）同一种走法：中心与尺寸各走一根弹簧，展开时中心先到、尺寸随后舒展；
    // 收起两者同一根临界阻尼弹簧，同步缩回元素
    val center = Animatable(0f)
    val size = Animatable(0f)
    val fade = Animatable(1f)

    /** 跟手返回：此刻的进度都要乘上它的 factor。 */
    val back = PullBack { closing }
    val centerProgress: Float get() = center.value * back.factor
    val sizeProgress: Float get() = size.value * back.factor

    val settled: Boolean
        get() = !center.isRunning && !size.isRunning && center.value == 1f && size.value == 1f && back.amount == 0f

    /** 差不多展开了：普通对话框和变形在这一帧画出来是同一个样子。 */
    val nearlySettled: Boolean
        get() = abs(centerProgress - 1f) < 0.02f && abs(sizeProgress - 1f) < 0.02f

    suspend fun open() {
        visible = true
        closing = false
        lost = false
        fade.snapTo(1f)
        // 对话框排好了才开始：同一个窗口，排好的下一帧就能接手
        snapshotFlow { end != null }.first { it }
        // 硬切之一：覆盖层从这一帧起在元素那一端画元素，元素同一帧藏起来
        coversElement = true
        coroutineScope {
            launch { center.animateTo(1f, GrowCenterSpring) }
            launch { size.animateTo(1f, GrowSizeSpring) }
        }
    }

    /**
     * 缩回 [start]。元素已经不在了（删掉、挪进别的分组）而对话框是展开的时，返回 false：此刻和普通对话框画出来是同一帧，
     * 交给它去退场；还没展开就丢了的，没有地方可缩回，原地淡出。
     */
    suspend fun close(start: () -> Rect?): Boolean {
        if (!visible) return true
        closing = true
        val fromBack = back.fold(size.value, center, size)
        if (start() == null || !coversElement) {
            if (nearlySettled) {
                finish()
                return false
            }
            lost = true
            fade.animateTo(0f, tween(LostFadeMs))
        } else coroutineScope {
            val speed = fromBack.coerceIn(-MaxBackProgressVelocity, 0f)
            val springs = listOf(
                launch { size.animateTo(0f, CloseSpring, initialVelocity = speed) },
                launch { center.animateTo(0f, CloseSpring, initialVelocity = speed) },
            )
            // 终点：面板在屏幕上和元素重合到 HandoffPx 以内（临界阻尼的尾巴很长，不必等它爬到 0）
            snapshotFlow {
                val s = start() ?: return@snapshotFlow true
                val end = end ?: return@snapshotFlow true
                val travel = (end.center - s.center).getDistance().coerceAtLeast(1f)
                val grow = max(end.width - s.width, end.height - s.height).coerceAtLeast(1f)
                abs(center.value) <= HandoffPx / travel && abs(size.value) <= HandoffPx * 2f / grow
            }.first { it }
            springs.forEach { it.cancel() }
        }
        finish()
        return true
    }

    /** 硬切之二：此刻覆盖层在元素那一端画的就是元素本身，同一帧里覆盖层停画、元素回来。 */
    private suspend fun finish() {
        coversElement = false
        visible = false
        center.snapTo(0f)
        size.snapTo(0f)
        back.reset()
        end = null
        closing = false
    }

    fun frame(start: Rect, end: Rect): Rect {
        val c = androidx.compose.ui.geometry.lerp(start.center, end.center, centerProgress)
        val s = sizeProgress
        val w = lerp(start.width, end.width, s).coerceAtLeast(0f)
        val h = lerp(start.height, end.height, s).coerceAtLeast(0f)
        return Rect(c.x - w / 2f, c.y - h / 2f, c.x + w / 2f, c.y + h / 2f)
    }
}

private class MorphGeometry(
    val rect: Rect,
    val end: Rect,
    val top: Float,
    val bottom: Float,
    val size: Float,
    /** 圆角曲线：元素是圆弧时从 0 起步，终态是 平滑圆角。 */
    val smooth: Float,
)

/**
 * 退场途中的对话框不再收按下、也不再出现在无障碍树里：已经点过「确定」的按钮在收起动画里再点一下，
 * 不能把操作再做一遍。按下在最早一轮就吃掉，里面的按钮收不到。
 */
internal fun Modifier.closingInert(show: Boolean): Modifier =
    if (show) this else this.clearAndSetSemantics {}.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }

// 收起用临界阻尼、中心和尺寸同一根：冲过头再回来的话，交还那几帧就是两份错开的元素
private val CloseSpring = responseSpring(damping = 1f, response = 0.3f)

/** 跟手返回确认时交给收起的进度速度上限（每秒）。 */
private const val MaxBackProgressVelocity = 3f

/** 面板在元素外观底下淡入完的尺寸进度：远早于元素外观开始变淡，中途不透底。 */
private const val PanelFadeIn = 0.05f

/** 面板底色从元素那块底的颜色换成对话框底色用掉的尺寸进度。 */
private const val ColorBlend = 0.35f

/**
 * 元素那一端（除共享字以外）淡出、对话框内容淡入：两段有重叠（0.12..0.35），任何一帧两者透明度之和都不小于一半，
 * 中间不出现只剩面板的空档；共享字全程看得见。
 */
internal fun dialogFaceAlpha(size: Float): Float = 1f - smooth(size / 0.35f)

internal fun dialogContentAlpha(size: Float): Float = smooth((size - 0.12f) / 0.4f)

/** 元素不在了时原地淡出的时长。 */
private const val LostFadeMs = 180

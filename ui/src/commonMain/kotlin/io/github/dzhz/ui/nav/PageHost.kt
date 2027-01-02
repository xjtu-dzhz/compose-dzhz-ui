package io.github.dzhz.ui.nav

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import io.github.dzhz.ui.glass.base.LocalPreparationBudget
import io.github.dzhz.ui.glass.base.PreparationBudget
import io.github.dzhz.ui.page.LocalEnterAnimations
import io.github.dzhz.ui.page.LocalPageSettling
import io.github.dzhz.ui.page.LocalPageTransitionRunning
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.page.PageSignal
import io.github.dzhz.ui.page.excludeFromPageText
import io.github.dzhz.ui.platform.LocalMemoryPressure
import io.github.dzhz.ui.platform.LocalWindowCornerRadiusPx
import io.github.dzhz.ui.surface.LayerColors
import kotlin.reflect.KClass
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.runtime.NavChange
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.nav.transition.NavSettlePhase
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope

// 锚点在根布局坐标系里。嵌套导航共用最外层的画面和时钟，不能各自推进同一次转场。
private val LocalHasExpandOverlay = staticCompositionLocalOf { false }

// 宿主的静态圆角半径为 0，跳过这层空裁剪，避免首次进场加载 Squircle。
// 卡片和圆钮的动态圆角仍由 expandFromOrigin 按窗口大小和屏幕圆角绘制。
private val PageHostEffects = NavDisplayEffects(enableCornerClip = false)

/**
 * 整个应用的页面：栈底一页用 [rootPage] 登记，其余用 [page]。从卡片、圆钮打开的页从那一块长大，返回收回去；
 * 在页面里右滑也能返回，跟手、可以反悔。
 *
 * 转场中的页不接按压、不演入场。卡片接近落稳时，可用 [openingCardScroll] 登记能提前滚动的列表。
 * 被盖住的页算看不见（见 [LocalPageVisible]）、跟着往后退。
 * 压栈时要先调 [ExpandOrigins.onPush]。
 *
 * @param screenCornerPx 屏幕圆角，页面放大到全屏时四角和它接上
 * @param canSwipeBack 顶上那页能不能在页内右滑返回；横滑归页面自己用的（翻页、网页）给 false，系统的边缘返回照常
 */
@Composable
fun PageHost(
    backStack: PageStack,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    screenCornerPx: Float = LocalWindowCornerRadiusPx.current,
    canSwipeBack: () -> Boolean = { true },
    pages: PageEntries.(expand: (KClass<out PageRoute>) -> PageTransition) -> Unit,
) {
    val expand = rememberExpandTransitions(screenCornerPx)
    val nested = LocalHasExpandOverlay.current
    val returnPrep = if (!nested) remember { ReturnPreparation() } else null
    val budget = if (!nested) LocalPreparationBudget.current else null
    if (!nested) {
        DisposableEffect(Unit) {
            onDispose {
                returnPrep?.reset()
                ExpandOrigins.updateViewportSize(Size.Zero)
            }
        }
        LaunchedEffect(backStack, returnPrep, budget) {
            snapshotFlow {
                val covered = ExpandOrigins.coveredFromOrigin.value
                val idle = ExpandOrigins.contentTransition.value == null
                covered to idle
            }.collect { (covered, idle) ->
                val top = backStack.lastOrNull() as? PageRoute
                val origin = top?.let { ExpandOrigins.originOf(it::class) }
                returnPrep?.onDetailState(
                    coveredFromOrigin = covered,
                    settling = !idle,
                    origin = origin,
                    hasHomeBackdrop = origin != null && !origin.gone,
                )
                if (returnPrep != null && returnPrep.state == ReturnPreparation.State.SettledReady && !returnPrep.prepareReady) {
                    val rev = returnPrep.revision
                    withFrameNanos { }
                    val permit = if (budget != null) budget.request(PreparationBudget.Part.Return) else null
                    try {
                        if (budget == null || permit != null) {
                            val currentTop = backStack.lastOrNull() as? PageRoute
                            val currentOrigin = currentTop?.let { ExpandOrigins.originOf(it::class) }
                            if (currentOrigin != null && !currentOrigin.gone && ExpandOrigins.contentTransition.value == null) {
                                returnPrep.markReady(rev)
                            }
                        }
                    } finally {
                        permit?.release()
                    }
                }
            }
        }
    }
    val topRoute = backStack.lastOrNull() as? PageRoute
    val topRouteId = remember(backStack) { { (backStack.lastOrNull() as? PageRoute)?.id } }
    DisposableEffect(topRouteId) {
        val unregister = ExpandOrigins.registerHostTop(topRouteId)
        onDispose(unregister)
    }
    val lastStack = remember(backStack) { arrayOfNulls<PageRoute>(1) to intArrayOf(backStack.size) }
    SideEffect {
        val prevTop = lastStack.first[0]
        val prevSize = lastStack.second[0]
        val curSize = backStack.size
        lastStack.first[0] = topRoute
        lastStack.second[0] = curSize
        val cancelled = ExpandOrigins.cancelPendingIfPopped()
        if (!cancelled && prevTop != null && curSize == prevSize - 1 && backStack.none { it === prevTop }) {
            returnPrep?.consumeForReturn()
            ExpandOrigins.onPop(prevTop)
        }
    }
    Box(
        modifier.fillMaxSize()
            .let {
                if (!nested) it.onSizeChanged { s -> ExpandOrigins.updateViewportSize(Size(s.width.toFloat(), s.height.toFloat())) }
                else it
            }
            .swipeBack(
                enabled = { backStack.size > 1 && canSwipeBack() },
                onStart = { returnPrep?.onEdgeGestureStart() },
                onCancel = { returnPrep?.onEdgeGestureCancel() },
                onCommit = { returnPrep?.consumeForReturn() },
            ),
    ) {
        val scroll = remember(backStack) { OpeningScroll(backStack) }
        CompositionLocalProvider(
            LocalHasExpandOverlay provides true,
            LocalOpeningScroll provides scroll,
            LocalReturnPreparation provides returnPrep,
        ) {
            NavDisplay(backStack = backStack, onBack = onBack, effects = PageHostEffects) { pages(expand) }
        }
        if (!nested) ExpandOverlay(screenCornerPx)
        OpeningTouchGuard(backStack, scroll, screenCornerPx)
    }
}

/** 展开中让触点命中这一层，避免点到页面按钮。只有已登记的主列表能接手纵滑，外层的 swipeBack 仍可接管右滑。 */
@Composable
private fun BoxScope.OpeningTouchGuard(backStack: PageStack, scroll: OpeningScroll, cornerPx: Float) {
    val blocking by remember(backStack) {
        derivedStateOf {
            val live = ExpandOrigins.contentTransition.value ?: return@derivedStateOf false
            val top = backStack.lastOrNull() as? PageRoute ?: return@derivedStateOf false
            // 嵌套宿主共用叠加层，只有真正打开这张卡的宿主需要挡触摸。
            !live.popping && !live.ending && ExpandOrigins.originOf(top::class) === live.origin && !live.openingAtRest
        }
    }
    // 在放置阶段更新命中区域，落定时无需移除节点。未放置的子节点不参与命中。
    Layout(
        modifier = Modifier.matchParentSize(),
        content = {
            Spacer(Modifier.fillMaxSize().guardOpeningScroll(scroll, backStack.lastOrNull(), cornerPx))
        },
    ) { measurables, constraints ->
        val guard = measurables.single().measure(constraints)
        layout(guard.width, guard.height) {
            if (blocking || (scroll.heldBy != null && backStack.lastOrNull() === scroll.heldBy)) guard.place(0, 0)
        }
    }
}

/** 登记栈底的主界面。[seeThrough] 是背景透出系统壁纸时用：被盖住时整页淡掉，不然会透过上面那页看见它。 */
inline fun <reified T : PageRoute> PageEntries.rootPage(
    backStack: PageStack,
    seeThrough: Boolean = false,
    noinline content: @Composable () -> Unit,
) = entry<T> { RootPageFrame(backStack, seeThrough, content) }

/**
 * 登记一种页面。[background] 铺满、不跟着内容往后退；[behind] 是内容缩小后露出来的底色，自己画了背景就给 [Color.Unspecified]。
 */
inline fun <reified T : PageRoute> PageEntries.page(
    transition: PageTransition,
    noinline behind: @Composable () -> Color = { DzhzTheme.colors.page },
    noinline background: @Composable BoxScope.() -> Unit = {},
    noinline content: @Composable (T) -> Unit,
) = entry<T>(transition = transition, swipeDismiss = NavSwipeDirection.None) { route ->
    PageFrame(T::class, behind(), background) { content(route) }
}

/** 放大转场按页面类型缓存：每次重组换新对象会让页面跟着重跑。 */
@Composable
fun rememberExpandTransitions(screenCornerPx: Float): (KClass<out PageRoute>) -> PageTransition {
    val made = remember(screenCornerPx) { mutableMapOf<KClass<out PageRoute>, PageTransition>() }
    return { type -> made.getOrPut(type) { expandFromOrigin(type, screenCornerPx) } }
}

/** [page] 给页面套的那一层；自己写导航宿主时直接用。 */
@Composable
fun PageFrame(
    type: KClass<out PageRoute>,
    behind: Color = DzhzTheme.colors.page,
    background: @Composable BoxScope.() -> Unit = {},
    content: @Composable () -> Unit,
) = StableNavScope {
    val scope = LocalNavTransitionScope.current
    // 小于 0 是正在进出，大于 0 是被上面的页盖住
    val settling by remember(scope) { derivedStateOf { scope.relativeDepth < -0.001f } }
    val covered by remember(scope) { derivedStateOf { scope.relativeDepth > 0.001f } }
    val outerEnter = LocalEnterAnimations.current
    val outerVisible = LocalPageVisible.current
    // 只换信号里的值，不换 Local 的值，见 PageSignal
    val enter = remember(scope, outerEnter) { PageSignal { !settling && outerEnter.value } }
    val moving = remember(scope) { PageSignal { settling } }
    val visible = remember(scope, outerVisible) { PageSignal { outerVisible.value && !covered } }
    val isTransparent = behind.isSpecified && behind.alpha < 1f
    if (isTransparent) {
        DisposableEffect(type) {
            ExpandOrigins.acquireTransparent(type)
            onDispose { ExpandOrigins.releaseTransparent(type) }
        }
    }
    CompositionLocalProvider(LocalEnterAnimations provides enter, LocalPageSettling provides moving, LocalPageVisible provides visible) {
        // 转场只改画出来的样子，命中区域还是整屏原位：不拦的话，页面缩回卡片的路上点屏幕会点中它原位置上的按钮
        Box(Modifier.fillMaxSize().swallowTouches { settling && !scope.canUseOpeningPage(type) }) {
            RecedePage({ Recede.ofPage(type, scope.relativeDepth) }) {
                Box(Modifier.fillMaxSize(), content = background)
                RecedingPage(Modifier.fillMaxSize(), behind) { content() }
            }
        }
    }
}

/** 仅放行这次压入的详情页。返回、反悔和被盖住的页都沿用原有拦截。 */
private fun NavTransitionScope.canUseOpeningPage(type: KClass<out PageRoute>): Boolean {
    if (role != NavRole.Incoming || change != NavChange.Push || gesture != null ||
        settle?.phase == NavSettlePhase.Cancel || settle?.phase == NavSettlePhase.Commit
    ) return false
    val live = ExpandOrigins.contentTransition.value ?: return false
    return ExpandOrigins.originOf(type) === live.origin && live.openingAtRest
}

/** [rootPage] 给主界面套的那一层：被盖住时算看不见，按盖住的深度压暗。内容用 [RecedingContent] 包着的部分跟着往后退。 */
@Composable
fun RootPageFrame(backStack: PageStack, seeThrough: Boolean = false, content: @Composable () -> Unit) = StableNavScope {
    val scope = LocalNavTransitionScope.current
    // 压栈时先看栈顶，深度随后才开始变化。出栈后仍等上层页面退完再恢复可见性。
    val covered by remember(scope, backStack) {
        derivedStateOf { backStack.size > 1 || scope.relativeDepth > 0.001f }
    }
    val outerVisible = LocalPageVisible.current
    val visible = remember(scope, backStack, outerVisible) { PageSignal { outerVisible.value && !covered } }
    val pageBg = DzhzTheme.colors.page
    val rootCache = rememberGraphicsLayer()
    val blurCache = rememberGraphicsLayer()
    val preblur = rememberPreblurredBackdrop()
    var preblurOrigin by remember { mutableStateOf<ExpandOrigins.Origin?>(null) }
    var cachedTransition by remember { mutableStateOf<ExpandOrigins.ContentTransition?>(null) }
    var cachedBlurPx by remember { mutableFloatStateOf(Float.NaN) }
    var cachedSize by remember { mutableStateOf(IntSize.Zero) }
    val active = ExpandOrigins.contentTransition.value
    val lowMemory = LocalMemoryPressure.current
    DisposableEffect(Unit) {
        onDispose { preblur.release() }
    }
    SideEffect {
        val settledAtHome = backStack.size <= 1 && active == null
        if (settledAtHome || (lowMemory && active == null)) {
            if (preblurOrigin != null || preblur.isReady) {
                preblur.release()
                preblurOrigin = null
            }
        } else if (active != null && preblurOrigin != null && preblurOrigin !== active.origin) {
            preblur.release()
            preblurOrigin = null
        }
        if (active == null && (cachedTransition != null || !cachedBlurPx.isNaN())) {
            cachedTransition = null
            cachedBlurPx = Float.NaN
        }
    }
    val usePreblur = active != null && ExpandOrigins.isPreblurBehindActive(active.origin)
    val useStaticPreblur = usePreblur && active.overlayReady &&
        (ExpandOrigins.keepStaticUntilEnding(active) || active.away >= 1f)
    val usePopCache = !usePreblur && active != null && ExpandOrigins.isPopBehindCached(active.origin)
    val useStaticBackdrop = useStaticPreblur || usePopCache
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { if (seeThrough) alpha = 1f - scope.relativeDepth.coerceIn(0f, 1f) }
            .excludeFromPageText(covered),
    ) {
        Box(
            Modifier.fillMaxSize().drawWithContent {
                val curActive = ExpandOrigins.contentTransition.value
                if (curActive != null && ExpandOrigins.isPreblurBehindActive(curActive.origin)) {
                    if (!curActive.overlayReady || (!ExpandOrigins.keepStaticUntilEnding(curActive) && curActive.away < 1f)) {
                        drawContent()
                        return@drawWithContent
                    }
                    val intSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    if (intSize.width <= 0 || intSize.height <= 0) {
                        drawContent()
                        return@drawWithContent
                    }
                    if (preblurOrigin !== curActive.origin) {
                        preblur.release()
                        preblurOrigin = curActive.origin
                    }
                    val baked = preblur.ensureBaked(
                        this,
                        intSize,
                        pageBg,
                        Recede.MAX_BLUR.toPx(),
                        Recede.PREBLUR_DOWNSCALE,
                    ) {
                        this@drawWithContent.drawContent()
                    }
                    if (!baked) {
                        drawContent()
                        return@drawWithContent
                    }
                    val depth = Recede.ofRoot(scope.relativeDepth)
                    val popFade = if (curActive.returningToCard) {
                        val t = ((curActive.away - 1f) / 0.6f).coerceIn(0f, 1f)
                        t * t * (3f - 2f * t)
                    } else 1f
                    val blurAlpha = Recede.blurCrossfadeAlpha(depth) * popFade
                    drawRect(pageBg)
                    val s = Recede.scale(depth)
                    if (blurAlpha < 0.999f) {
                        if (s < 0.999f) {
                            withTransform({ scale(scaleX = s, scaleY = s, pivot = Offset(size.width / 2f, size.height / 2f)) }) {
                                preblur.drawSharp(this)
                            }
                        } else {
                            preblur.drawSharp(this)
                        }
                    }
                    return@drawWithContent
                }
                if (curActive == null || !ExpandOrigins.isPopBehindCached(curActive.origin)) {
                    drawContent()
                    return@drawWithContent
                }
                val intSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                if (intSize.width <= 0 || intSize.height <= 0) {
                    drawContent()
                    return@drawWithContent
                }
                if (cachedTransition !== curActive || cachedSize != intSize) {
                    rootCache.record(size = intSize) {
                        val recording = drawContext.canvas
                        this@drawWithContent.draw(this@drawWithContent, layoutDirection, recording, this@drawWithContent.size) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    cachedTransition = curActive
                    cachedSize = intSize
                    cachedBlurPx = Float.NaN
                }
                val depth = Recede.ofRoot(scope.relativeDepth)
                val blurPx = (if (ExpandOrigins.quantizeBlurEnabled) Recede.quantizedBlur(depth) else Recede.blur(depth)).toPx()
                if (blurPx != cachedBlurPx) {
                    blurCache.renderEffect = if (blurPx > 0.5f) BlurEffect(blurPx, blurPx, TileMode.Clamp) else null
                    blurCache.setRectOutline(Offset.Zero, intSize.toSize())
                    blurCache.clip = true
                    blurCache.record(size = intSize) {
                        drawRect(pageBg)
                        drawLayer(rootCache)
                    }
                    cachedBlurPx = blurPx
                }
                drawRect(pageBg)
                val s = Recede.scale(depth)
                if (s < 0.999f) {
                    withTransform({ scale(scaleX = s, scaleY = s, pivot = Offset(size.width / 2f, size.height / 2f)) }) {
                        drawLayer(blurCache)
                    }
                } else {
                    drawLayer(blurCache)
                }
            },
        ) {
            CompositionLocalProvider(LocalPageVisible provides visible) {
                RecedePage({ if (useStaticBackdrop) 0f else Recede.ofRoot(scope.relativeDepth) }) { content() }
            }
        }
        // 独立模糊层 sibling Box：不改动 blurLayer 自身属性，保持 OHOS LayerSnapshotCache 命中。
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val curActive = ExpandOrigins.contentTransition.value
                    if (curActive == null || !ExpandOrigins.isPreblurBehindActive(curActive.origin) ||
                        !curActive.overlayReady || (!ExpandOrigins.keepStaticUntilEnding(curActive) && curActive.away < 1f)
                    ) {
                        alpha = 0f
                        compositingStrategy = CompositingStrategy.Auto
                        return@graphicsLayer
                    }
                    val depth = Recede.ofRoot(scope.relativeDepth)
                    val popFade = if (curActive.returningToCard) {
                        val t = ((curActive.away - 1f) / 0.6f).coerceIn(0f, 1f)
                        t * t * (3f - 2f * t)
                    } else 1f
                    val blurAlpha = Recede.blurCrossfadeAlpha(depth) * popFade
                    if (blurAlpha <= 0.001f) {
                        alpha = 0f
                        compositingStrategy = CompositingStrategy.Auto
                        return@graphicsLayer
                    }
                    alpha = blurAlpha
                    val s = Recede.scale(depth)
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin.Center
                    compositingStrategy = if (blurAlpha >= 0.999f) CompositingStrategy.Auto else CompositingStrategy.ModulateAlpha
                }
                .drawBehind {
                    preblur.drawBlurred(this, 1f)
                },
        )
        RootPageShade { Recede.ofRoot(scope.relativeDepth) }
    }
}

/** 压暗仍按当帧深度画。把绘制失效限制在遮罩本身，避免每帧连同下面的主页一起重录。 */
@Composable
internal fun RootPageShade(depth: () -> Float) {
    Box(
        Modifier.fillMaxSize().graphicsLayer().drawBehind {
            val dim = Recede.dim(depth())
            if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
        },
    )
}

/** 从卡片长大的页，飞在半空的那一块画在这里。盖在所有页面上面。 */
@Composable
fun ExpandOverlay(screenCornerPx: Float) {
    val active = ExpandOrigins.contentTransition.value
    val faceLayer = rememberGraphicsLayer()
    val faceCache = remember(faceLayer) { OriginFaceCache(faceLayer) }
    val lowMemory = LocalMemoryPressure.current
    val covered = ExpandOrigins.coveredFromOrigin.value
    SideEffect {
        if ((active == null && !covered) || (lowMemory && active == null)) {
            faceCache.clear()
        } else if (active != null && faceCache.origin != null && faceCache.origin !== active.origin) {
            faceCache.clear()
        }
    }
    if (active != null) {
        // 自适应刷新率下没人声明就按低档出帧：转场在跑时每帧重画这一层，替整段转场要高帧率
        Box(
            Modifier.fillMaxSize().preferredFrameRate(FrameRateCategory.High)
                .drawBehind { ExpandOrigins.contentTransition.value?.progress },
        )
    }
    val overlayColor = if (active?.origin?.let { ExpandOrigins.isTransparentOrigin(it) } == true) {
        Color.Transparent
    } else {
        LayerColors.card
    }
    OriginContentOverlay(screenCornerPx, overlayColor, faceCache)
}

internal fun Modifier.swallowTouches(active: () -> Boolean): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (active()) event.changes.forEach { it.consume() }
        }
    }
}

/**
 * 导航库每次重组都给每一页新建一份 [NavTransitionScope]，经 [LocalNavTransitionScope] 往下传。Local 一换值，这一页的所有子组合
 * （页签插槽、列表项）下一次重组都不能跳过，进出栈时连栈底常驻的几页一起整页重跑。这里换成每页一个、终身不变的转发对象。
 */
@Composable
private fun StableNavScope(content: @Composable () -> Unit) {
    val live = rememberUpdatedState(LocalNavTransitionScope.current)
    val stable = remember { ForwardingNavTransitionScope(live) }
    // 只观察本页所在的导航树。另一窗口切到前台时，不能跟着切换等待的转场。
    val outer = LocalPageTransitionRunning.current
    val running = remember(outer) { PageSignal { stable.isRunning || outer.value } }
    CompositionLocalProvider(
        LocalNavTransitionScope provides stable,
        LocalPageTransitionRunning provides running,
        content = content,
    )
}

@Stable
private class ForwardingNavTransitionScope(private val live: State<NavTransitionScope>) : NavTransitionScope {
    override val relativeDepth get() = live.value.relativeDepth
    override val role get() = live.value.role
    override val change get() = live.value.change
    override val gesture get() = live.value.gesture
    override val isRunning get() = live.value.isRunning
    override val settle get() = live.value.settle
    override val layoutSize get() = live.value.layoutSize
    override val layoutDirection get() = live.value.layoutDirection
    override val density get() = live.value.density
}

package io.github.dzhz.ui.nav

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.dzhz.ui.motion.AppPageMotion
import io.github.dzhz.ui.motion.SystemMotion
import io.github.dzhz.ui.motion.HELD_PAGE_SCALE
import io.github.dzhz.ui.motion.smooth
import io.github.dzhz.ui.overlay.ElementAnchor
import io.github.dzhz.ui.overlay.ElementSurface
import io.github.dzhz.ui.overlay.ElementTransform
import io.github.dzhz.ui.surface.RoundRectIn
import io.github.dzhz.ui.util.singletonState
import kotlin.math.abs
import kotlin.reflect.KClass
import top.yukonga.miuix.kmp.nav.runtime.NavChange
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.nav.transition.NavSettlePhase
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

/**
 * 卡片 → 功能页的「从那一格放大出来」转场。
 *
 * miuix-nav v1 不支持跨页面的共享元素，所以做法是：点格子时记下它在屏幕上的矩形和圆角，
 * 目的地的转场读这个矩形，让窗口从那一格长到全屏；页面等比缩放到刚好铺满窗口，
 * 先在那一格上淡入页面内容，再整体放大，所以看起来是那一格长成了页面，返回时再缩回那一格。
 * 转场是 `relativeDepth` 的纯函数，返回和系统预测式返回用的是同一个深度，
 * 所以同一个函数倒着走就是「缩回那一格」，而且跟手、可以反悔。
 *
 * 没有起点的（从搜索、链接、别的页面打开的）走和 miuix-nav 默认转场一样的平移。
 */
object ExpandOrigins {

    /** 起点：格子在根布局里的矩形（px）、圆角半径（px），以及返回时画在窗口里的源元素快照。 */
    data class Origin(
        /** 点开那一刻的位置。读位置一律用 [bounds]。 */
        private val armedBounds: Rect,
        val cornerPx: Float,
        val snapshot: (@Composable (Modifier) -> Unit)? = null,
        /** 被点的那个元素：转场期间藏起来（经它的 [ElementAnchor]），飞走的是它自己，原地不留一份。 */
        val source: ZoomOrigin? = null,
        /** 圆钮自己的那块表面：转场从头到尾画的是它（见 [ButtonMorph]）。null = 画录下的画面。 */
        val surface: ElementSurface? = null,
        /** 点开那一刻被按下去的程度：内缩的比例（横、纵）、压暗的透明度。打开从这个样子出发（见 [CardZoom]）。 */
        val pressShrink: Float = 0f,
        val pressShrinkY: Float = pressShrink,
        val pressDim: Float = 0f,
        /** 起点是一颗圆钮（走 [ButtonZoom] 的容器变形），不是卡片。由登记的地方明说，不按尺寸猜。 */
        val round: Boolean = false,
        /**
         * 画的是元素录下的画面，不是能按任意尺寸重画的卡面：窗口长大时只有底板跟着长，画面保持原来的大小、糊着化开。
         * 硬拉到窗口那么大，横卡上的字会被竖着拉长。
         */
        val recorded: Boolean = false,
        /** 元素自己的底色，长大时底板从它渐渐换成页面的底色。没给就直接用页面的。 */
        val fill: Color = Color.Unspecified,
    ) {
        /**
         * 起点此刻在哪：每次现读被点的那个元素。页面滚动、重排之后它不在点开时的位置了，
         * 飞回去要落在它现在的位置上。元素读不到时：返回途中见过它，就停在最后见到的位置（[landing]）；
         * 没见过（比如被盖住的那页还没组合回来）才退回点开那一刻记下的矩形。
         */
        val bounds: Rect get() = source?.liveBounds() ?: fallbackBounds
        internal val fallbackBounds: Rect get() = landing ?: armedBounds

        /** 起点自己的大小，不受所在那一页正在后退缩小的影响：算窗口长到几成用它，否则「退多深」又反过来改自己。 */
        internal val size: Size get() = source?.localSize() ?: armedBounds.size

        /**
         * 返回途中最后一次见到原卡的位置（[ContentTransition.advance] 记）。原卡随后离开布局时卡面停在这里，
         * 不折回点开那一刻的位置；转场也就此结束（同 Compose 共享元素：目标被移除即取消）。
         */
        internal var landing: Rect? = null

        /** 这一页已经退回去了：导航库事后再让它画，一律不画（见 [ExpandOrigins.atRest]）。 */
        internal var gone = false

        /** 本次转场是否直接从根主界面打开（只有根页走 1/4 分辨率预模糊双层淡入）。 */
        internal var fromRoot = false
    }

    /** 一次内容交接。进度仅在图层读，逐帧更新不重组源卡片。 */
    class ContentTransition(
        val origin: Origin, progress: Float, full: Size, val popping: Boolean,
        /** 窗口的弹簧，卡片和圆钮同一种。 */
        internal val motion: CardMotion,
        /** 每次新建转场单调递增，供异步内容生产方做精确版本交接。 */
        internal val transitionEpoch: Long = 0L,
    ) {
        var progress by mutableFloatStateOf(progress)
            internal set
        var full by mutableStateOf(full)
            internal set

        // 只保留本次转场用到的资源，不挂在路由或整窗上。中途反向沿用同一组图层参数。
        internal var layers = CardLayers()
        private var openTarget = Rect(Offset.Zero, full)

        /** 开始返回那一刻，这一页的内容已经往后退了多深（见 [Recede.ofPage]）。 */
        internal var receded = 0f

        // 弹簧每走一步加一：读 [window] / [grown] 的图层跟着重画
        private var tick by mutableIntStateOf(0)
        private var ticks = 0

        /** 窗口此刻的矩形（绘制阶段读）。 */
        val window: Rect
            get() {
                tick
                return motion.rect
            }

        /** 窗口长到了几成（0 = 原件，1 = 全屏）：圆角、内容交接、底下那页退多深都按它走。 */
        val grown: Float
            get() {
                tick
                return motion.grown(origin.size, full)
            }

        /** 卡面还在动（返回落位、回弹没停稳）。 */
        internal val moving: Boolean get() = !motion.settled

        /** 只有普通卡片真正停在全屏时才交还输入。宽高进度取较大值，单看进度不能保证四边已经到位。 */
        internal val openingAtRest: Boolean
            get() {
                if (popping || held || origin.round || !overlayReady || ending) return false
                val at = window // 订阅弹簧的 tick；moving 自身不读快照状态
                return !moving && grown >= 0.95f &&
                    abs(at.left) < 0.5f && abs(at.top) < 0.5f &&
                    abs(at.right - full.width) < 0.5f && abs(at.bottom - full.height) < 0.5f
            }

        /** 拖着页面或取消手势时页面仍在栈中，不能把它当成已出栈的页面。 */
        internal val returningToCard: Boolean get() = popping && !held

        /** 返回的页面已经缩到看不见，原位上只剩卡片，余下的只是卡面停稳前的最后一小段。 */
        internal val landed: Boolean get() = returningToCard && grown <= CardZoom.PAGE_GONE

        // 只处理能用原卡内容重画的卡片。头图、录制画面和圆钮有自己的交接。
        private val customFace: Boolean
            get() = !origin.round && !origin.recorded && origin.snapshot != null && origin.source?.ownFace == true &&
                origin.source.headerHeight == null

        internal val landingFace: Boolean
            get() = returningToCard && overlayReady && !ending && !lost && customFace

        // 刚换向的那一帧可能还没追到落点。先用已知位置，不在测量阶段查询根坐标。
        private val faceDistance: Float get() = awayFrom(origin.fallbackBounds)

        // 原卡开始跟随时，详情不能再从上方正在淡出的替身里透出来。
        internal val faceAlignment: Float
            get() {
                if (!landingFace) return 0f
                // 远处只少量修正，越接近交接，文字越贴合原卡的实际缩放。
                val distance = faceDistance.coerceAtLeast(1f)
                return (1f - smooth((distance - 1f) / 3f)) / distance
            }

        internal fun detailAlpha(ordinary: Float): Float =
            if (landingFace) ordinary * smooth((faceDistance - 1f) / 0.4f) else ordinary

        internal fun coverAlpha(ordinary: Float): Float =
            if (landingFace) maxOf(
                if (reversingFace) CardZoom.veilAlpha(grown) else ordinary,
                1f - smooth((faceDistance - 1.4f) / 0.6f),
            ) else ordinary

        // 导航深度与弹簧进度不同。开合用同一条曲线，刚点开就返回时原卡也不会突然亮一下。
        internal fun faceScrim(depth: Float): Float =
            if (landingFace || (!popping && customFace)) depth * smooth((grown - 0.04f) / 0.44f) else depth

        /**
         * 返回时飞着的那一块离原位还有多远：1 以上 = 还远，0 = 就在原位。大小差到 [NEAR_SIZE]、位置差到短边的 [NEAR_SHIFT] 各算 1，取大的。
         * 小于 1 起由真元素自己接着飞（见 [ExpandOrigins.follow]），叠加层的替身同时淡出。
         */
        internal val away: Float
            get() {
                if (!returningToCard) return Float.MAX_VALUE
                // 底页缩放和叠加层的图层回调没有固定次序。交接双方都用帧初弹簧追的那个位置，
                // 否则同一帧里先后读到两份原卡坐标，替身的透明度就会随回调次序变化。
                return awayFrom(origin.landing ?: origin.bounds)
            }

        internal fun awayFrom(anchor: Rect): Float {
            val at = window
            val size = maxOf(
                kotlin.math.abs(at.width / anchor.width.coerceAtLeast(1f) - 1f),
                kotlin.math.abs(at.height / anchor.height.coerceAtLeast(1f) - 1f),
            ) / NEAR_SIZE
            val shift = (at.center - anchor.center).getDistance() / (anchor.minDimension.coerceAtLeast(1f) * NEAR_SHIFT)
            return maxOf(size, shift)
        }

        // 极早反向时弹簧仍有向外的速度。替身已在原位盖住原卡，继续保持不透明直到越过交接区，
        // 或在尚未飞出交接区就折返时从峰值平滑淡出，避免 1→0→再亮 的闪烁。
        internal var reversingNearOrigin = false
        internal var nearPeak = 0f
        private var nearFading = false

        // 展开未淡完就返回时沿用展开的卡面曲线，避免切换曲线时卡面突然消失。
        internal var reversingFace = false

        /** 叠加层的替身还剩几成：真卡片接手后在它上面淡掉，贴近原位之前就退完。 */
        internal val standIn: Float
            get() {
                if (ExpandOrigins.keepStaticUntilEnding(this)) return 1f
                if (reversingNearOrigin && landingFace) {
                    if (!nearFading) return 1f
                    val floor = minOf(STAND_IN_GONE, nearPeak * 0.5f)
                    val t = ((away - floor) / (nearPeak - floor).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
                    return smooth(t)
                }
                val t = ((away - STAND_IN_GONE) / (1f - STAND_IN_GONE)).coerceIn(0f, 1f)
                return smooth(t)
            }

        private var waits = 0

        /** 返回途中原卡离开了布局：叠加层就此收尾，不等卡面停稳（见 [advance]）。 */
        internal var lost = false
            private set

        /**
         * 弹簧走到这一帧的时间 [frameNanos]。由叠加层在每帧开头（绘制之前）调一次，导航库收尾之后也接着走（返回的落位和回弹常常比它晚停）。
         * 叠加层能画之前不走：开头组合新页面、叠加层那一两帧里卡片原地不动，画面恢复后从头演起。
         */
        internal fun advance(frameNanos: Long, scale: Float = SystemMotion.scale) {
            val m = motion
            if (origin.snapshot != null && !overlayReady && waits++ < READY_WAIT_FRAMES) return
            when {
                !popping || (held && !origin.round && (aligningCancel || endRequested)) -> {
                    if (openTarget.size != full) openTarget = Rect(Offset.Zero, full)
                    // 反悔末段保持跟手弹簧和速度，只把目标改为精确的全屏，和展开共用四边落位。
                    val mode = if (held) CardMotion.Mode.Held else CardMotion.Mode.Open
                    m.advance(frameNanos, openTarget, mode, scale, alignPage = !origin.round)
                }
                // 返回手势按着（或反悔后正弹回去）：整页带着阻尼缩小一截，松手才收成卡片
                held -> m.advance(frameNanos, heldWindow(full, progress, pull), CardMotion.Mode.Held, scale)
                else -> {
                    // 确认返回后才追原卡。每帧只做一次根坐标换算，落点和弹簧目标用同一份位置。
                    val live = origin.source?.liveBounds()
                    if (live != null) origin.landing = live
                    else if (origin.landing != null) {
                        // 又按返回或列表回收了原卡，停在最后见到的位置。
                        origin.gone = true
                        lost = true
                        return
                    }
                    m.advance(frameNanos, live ?: origin.fallbackBounds, CardMotion.Mode.Pop, scale)
                    if (reversingNearOrigin) {
                        val distance = faceDistance
                        when {
                            distance >= 1f -> reversingNearOrigin = false
                            !nearFading && distance >= nearPeak -> nearPeak = distance
                            else -> nearFading = true
                        }
                    }
                    if (reversingFace && CardZoom.veilAlpha(grown) <= 0f) reversingFace = false
                }
            }
            tick = ++ticks
        }

        /**
         * 叠加层已经组合、摆好过一帧，这一帧起可以画了。原卡等它为真才藏，叠加层等它为真才画：
         * 两边在同一帧换手。不等的话原卡先藏、叠加层的卡面晚一两帧才画得出来，点下去那一刻卡片会空一下。
         */
        var overlayReady by mutableStateOf(false)
            internal set

        /** 转场已结束：原卡放出来、叠加层同一帧不画，再留两帧才撤（见 [finishContent]）。 */
        var ending by mutableStateOf(false)
            internal set

        /**
         * 导航库报了结束，但还没切到 [ending]。结束通常是在绘制阶段报的，那一帧原卡已经按「藏着」画完了，
         * 叠加层却排在后面画：要是当场切，叠加层这一帧就不画了，两边都空，就是返回最后闪的那一下。
         * 所以只记一笔（不是 State，不触发重画），由叠加层在下一帧开头统一切，原卡和叠加层同一帧换手。
         */
        internal var endRequested = false

        /** 手指往哪边带、上下挪了多少（见 [heldWindow]）；反悔弹回去时沿用松手前的。 */
        internal var pull = Offset.Zero

        /** 最近一次上报时手势正按着：按住不动时导航库不续报，不能当残留收掉。 */
        internal var held = false

        /** 导航的取消弹簧还在运行，但剩余行程已进入全屏落位段。手势重新接管时立即退出。 */
        internal var aligningCancel = false

        /** 极短的返回可直接结束导航。几何还没到位就沿用已有的收尾，不再等一次导航事件。 */
        internal val restoringPage: Boolean
            get() = held && endRequested && !ending && !origin.round && window != Rect(Offset.Zero, full)

        /** 编程返回预种状态：在导航库把 d 推到 < 0 之前避免被 atRest 提前收尾。 */
        internal var pendingPop = false

        /** 距上次上报过了几帧：叠加层每帧加一，上报时清零（见 [OriginContentOverlay]）。 */
        internal var framesSinceReport = 0

        internal var lastRaw = 0f
    }

    /** 转场每帧上报后，这一帧页面怎么画。 */
    internal enum class Frame { Draw, Hide }

    /**
     * 一个导航宿主（窗口）自己的起点和转场状态。Android 上主界面和一镜到底的独立窗口各一份：
     * 独立窗口里压栈不能清掉主界面栈里那些页的返回落点，也不能动主界面的压暗。
     * 同一时刻只有前台那个窗口在点、在压栈、在播转场，所以全局只读写 [activate] 过的那一份。
     */
    class Scope internal constructor() {
        internal val contentState = mutableStateOf<ContentTransition?>(null)
        internal val coveredFromOriginState = mutableStateOf(false)
        internal var armed: Pair<String, Origin>? = null
        internal var pending by mutableStateOf<Origin?>(null)
        internal var pendingRouteId: String? = null
        internal var viewportSize: Size = Size.Zero
        internal var lastFrameNanos: Long = Long.MIN_VALUE
        internal var nextEpoch = 0L
        internal val transparentCounts = mutableStateMapOf<KClass<out PageRoute>, Int>()
        internal val hostTopProviders = mutableListOf<() -> String?>()

        /**
         * 按页面类型记。转场是按类型注册的（`entry<T>(transition = …)`），拿不到具体的路由值；
         * 同一类型同时在栈里出现两份的情况（比如同一类页的两份）实际不会从卡片触发。
         */
        internal val byType = mutableMapOf<KClass<out PageRoute>, Origin>()
    }

    /** 只有一个导航宿主的端（以及 Android 的主界面）用的那一份。 */
    // 状态对象在全局快照里建（见 singletonState）：常在组合里第一次用到，组合那次快照作废时不能连带作废它们
    val mainScope: Scope = singletonState { Scope() }

    private val scopeState = singletonState { mutableStateOf(mainScope) }
    private val scope: Scope get() = scopeState.value

    /** 另一个窗口要自己的一份（一镜到底的独立窗口）。 */
    fun newScope(): Scope = singletonState { Scope() }

    /** 窗口回到前台时切过去：之后的点击、压栈、转场都记在它的那一份上。 */
    fun activate(target: Scope) {
        scopeState.value = target
    }

    private val contentState get() = scope.contentState

    private val coveredFromOriginState get() = scope.coveredFromOriginState

    /**
     * 这个元素此刻正在转场里飞着（它的锚点据此藏起来，见 [ZoomOrigin.cover]）。绘制阶段读。
     * 直接由进行中的转场推出来，不单独存状态：转场一结束自然恢复，不会一直藏着。
     */
    internal fun isHidden(source: ZoomOrigin): Boolean {
        val transition = contentState.value ?: return false
        if (transition.origin.source !== source || transition.ending) return false
        // 没有叠加层的：页面自己缩回原处并淡出，最后一小段露出原件
        if (transition.origin.snapshot == null) return transition.progress > SOURCE_HANDOFF
        // 关闭全程保持静态底页的卡片：真元素保持隐藏直到 ending 同帧换手
        if (keepStaticUntilEnding(transition)) return transition.overlayReady
        // 返回飞到原位附近时真元素自己接手，不再藏。打开时等叠加层就绪、两边同一帧换手
        return transition.overlayReady && transition.away >= 1f
    }

    /**
     * 返回的最后一段由真元素自己飞：给出它相对原位该怎么画（元素本地像素、绕中心缩放，即锚点的
     * [ElementAnchor.followTransform]），不在这一段返回 null。
     * 真元素在它自己那一页里——压在顶栏下面、跟着页面滚动和缩放，气泡、投影这些旁边的东西也都是真的。
     * 飞行前半程用叠加层的替身（它得盖在一切之上），接近原位时换成真的，替身在上面淡掉：被顶栏盖着的看起来
     * 是钻到了栏下，没被盖的看不出交接；落地时它本来就是它，没有换人那一下。
     */
    internal fun follow(source: ZoomOrigin): ElementTransform? {
        val transition = contentState.value ?: return null
        if (transition.origin.source !== source || transition.ending || !transition.overlayReady) return null
        if (keepStaticUntilEnding(transition) || transition.away >= 1f) return null
        // 是否接手已经按帧初位置确定。实际绘制还要按此刻的底页缩放换回本地坐标。
        val live = source.liveBounds()
        val rest = live ?: transition.origin.fallbackBounds
        val size = source.localSize() ?: return null
        val at = transition.window
        val shift = at.topLeft - rest.topLeft
        // 原位是此刻现读的根坐标，要按这一页此刻被缩放到的比例换回本地
        val page = ((live?.width ?: size.width) / size.width).takeIf { it > 0f } ?: 1f
        return pivotAtCenter(
            shift / page, at.width / rest.width.coerceAtLeast(1f), at.height / rest.height.coerceAtLeast(1f), size,
        )
    }

    /**
     * 原件旁边跟着它一起藏的东西（角标气泡）该显示几成：飞行中为 0，真元素接手后随替身淡出而浮现，
     * 不在落地那一帧突然冒出来。绘制阶段读（经锚点的 [ElementAnchor.presence]）。
     */
    internal fun presence(source: ZoomOrigin): Float {
        val transition = contentState.value ?: return 1f
        if (transition.origin.source !== source || transition.ending) return 1f
        return 1f - transition.standIn
    }

    /** 紧贴主界面的那一页是从起点放大出来的：主界面被它盖住时才压暗（默认转场不压）。 */
    val coveredFromOrigin: State<Boolean> get() = coveredFromOriginState

    val contentTransition: State<ContentTransition?> get() = contentState

    /**
     * 转场占着，不该再从卡片发起一次：正在展开、手指拖着页面，或者返回的页面还看得见（连按两下返回，第二下不能点开底页的卡片）。
     * 页面看不见以后就放行，不等卡面停稳，上一次转场由 [onPush] 当场收掉。
     */
    val busy: Boolean get() = contentState.value?.let { !it.ending && !it.endRequested && !it.landed } == true

    /** 从卡片打开的页已经压栈，还没画出第一帧。 */
    internal val awaitingFirstFrame: Boolean get() = scope.pending != null

    /*
     * 谁在转场不靠猜，由页面自己的位置定（见 expandFromOrigin）：只有正在进出的那一页（−1 < d < 0）在转场，
     * 返回栈里同一时刻至多一页。它每帧调 [report]；停稳在栈顶的调 [atRest]，已经出屏的调 [offScreen]。
     * 别的页在动时，停着的、被盖住的、出了屏的页都不会登记转场，也顶不掉正在跑的那次。
     */

    /** 这一页停稳在栈顶（d = 0）：它的转场到此结束。 */
    internal fun atRest(origin: Origin): Frame {
        if (scope.pending === origin) {
            scope.pending = null
            scope.pendingRouteId = null
        }
        if (origin.gone) return Frame.Hide
        val current = contentState.value?.takeIf { it.origin === origin } ?: return Frame.Draw
        clearContent()
        // 返回演过半程却回到了「停稳」：是出栈收尾时导航库多报的一帧，这一页其实已经走了，不能整页画出来
        if (current.returningToCard && current.lastRaw < 0.5f) {
            origin.gone = true
            return Frame.Hide
        }
        return Frame.Draw
    }

    /** 这一页在屏幕外（d ≤ −1）：返回演完了，或打开还没开始。 */
    internal fun offScreen(origin: Origin) {
        val current = contentState.value?.takeIf { it.origin === origin } ?: return
        clearContent()
        if (current.returningToCard) origin.gone = true
    }

    /** 正在进出的那一页每帧上报（绘制阶段）。 */
    internal fun report(origin: Origin, progress: Float, full: Size, popping: Boolean, running: Boolean, held: Boolean, pull: Offset? = null): Frame {
        val pendingOpen = scope.pending === origin
        if (pendingOpen) {
            scope.pending = null
            scope.pendingRouteId = null
        }
        if (origin.gone) return Frame.Hide
        val current = contentState.value
        if (!running) {
            if (current?.origin === origin) clearContent()
            return Frame.Draw
        }
        val live = if (current?.origin !== origin || current.popping != popping || current.ending) {
            // 同一个起点换了方向（打开到一半就返回）：弹簧接着用，位置和速度都不断。
            // 别的起点那次到这儿必然已经不在动了（同一时刻只有一页在进出），直接换掉
            val carried = current?.takeIf { it.origin === origin && !it.ending }
            // 被顶掉的是另一页的返回（它的收起还没落地，这一页就开始进出了）：那一页之后不再画，同 [interrupt]
            if (current != null && current.origin !== origin && current.returningToCard) current.origin.gone = true
            val motion = when {
                carried != null -> carried.motion
                // 松手后还没画出展开的第一帧就返回，此时屏幕上仍是按下的卡片。
                popping && !pendingOpen -> CardMotion(Rect(0f, 0f, full.width, full.height))
                else -> CardMotion(pressed(origin))
            }
            // 被顶掉的那次返回还没落地：这一页的内容正被它压着往后退，接着从那个深度回来，不先跳回原大
            val receded = if (popping && current?.returningToCard == true && !current.ending) current.grown else 0f
            ContentTransition(origin, progress, full, popping, motion, ++scope.nextEpoch).also {
                it.receded = if (carried != null) carried.receded else receded
                if (carried != null) {
                    it.overlayReady = carried.overlayReady
                    it.layers = carried.layers
                    if (popping && !held && !carried.popping && it.landingFace) {
                        // 叠加层已经就绪且离开原位时，不管离原位多近都不能在换向那一帧突然撤掉替身。
                        val distance = it.awayFrom(origin.fallbackBounds)
                        if (carried.overlayReady && distance > 0f && distance < 1f) {
                            it.reversingNearOrigin = true
                            it.nearPeak = distance
                        }
                        it.reversingFace = CardZoom.veilAlpha(it.grown) > 0f
                    }
                }
                contentState.value = it
            }
        } else {
            current.progress = progress
            current.full = full
            current.pendingPop = false
            // 报了结束又接着动（返回手势反悔后重来）：撤销那次结束
            current.endRequested = false
            if (held) current.reversingNearOrigin = false
            current
        }
        live.lastRaw = progress
        live.held = held
        if (pull != null) live.pull = pull
        live.framesSinceReport = 0
        // 弹簧不在这里推：这里是绘制阶段，推一步就要改状态，而读这个状态的正是当前这一层——
        // 它会被立刻判成要重画、重画又推一步，同一帧里没完没了。弹簧只由叠加层在每帧开头推（见 OriginContentOverlay）
        return Frame.Draw
    }

    /** 点开那一刻卡片被按下去的样子：打开从它出发，不跳回原大。 */
    private fun pressed(origin: Origin): Rect {
        val from = origin.bounds
        val kx = 1f - origin.pressShrink
        val ky = 1f - origin.pressShrinkY
        return Rect(
            from.center.x - from.width * kx / 2f, from.center.y - from.height * ky / 2f,
            from.center.x + from.width * kx / 2f, from.center.y + from.height * ky / 2f,
        )
    }

    /**
     * 返回手势按着时整页画在哪（公式参考 Mochi 的 `gestureRect`，Apache-2.0）：拖到头也只缩到 [HELD_PAGE_SCALE]，
     * 往手指滑的方向偏一点，上下跟着手指挪一点。[pull] 的 x 是方向（1 向右，-1 向左），y 是手指上下走了多少像素。
     */
    internal fun heldWindow(full: Size, progress: Float, pull: Offset): Rect {
        val pulled = 1f - progress.coerceIn(0f, 1f)
        val s = lerp(1f, HELD_PAGE_SCALE, pulled)
        val limit = full.height * 0.04f
        val center = Offset(
            full.width / 2f + pull.x * full.width * 0.03f * pulled,
            full.height / 2f + (pull.y * 0.1f).coerceIn(-limit, limit) * (pulled * 4f).coerceAtMost(1f),
        )
        return Rect(center - Offset(full.width * s / 2f, full.height * s / 2f), Size(full.width * s, full.height * s))
    }

    internal fun mix(a: Rect, b: Rect, t: Float): Rect = Rect(
        lerp(a.left, b.left, t), lerp(a.top, b.top, t), lerp(a.right, b.right, t), lerp(a.bottom, b.bottom, t),
    )

    /**
     * 转场结束。不直接置空，也不当场切 [ContentTransition.ending]：这个调用常发生在绘制阶段，
     * 当场切会空出一帧什么都没画（卡片闪一下，见 [ContentTransition.endRequested]）。
     * 有叠加层的只记一笔，由 [OriginContentOverlay] 在下一帧开头切 ending、再留两帧撤掉。
     */
    internal fun clearContent() {
        val current = contentState.value ?: return
        if (current.origin.snapshot == null) {
            contentState.value = null
        } else {
            current.endRequested = true
        }
    }

    /** 叠加层收尾：只撤自己那一次，期间若已开始新的转场就不动。 */
    internal fun finishContent(transition: ContentTransition) {
        if (contentState.value === transition) contentState.value = null
    }

    /** 返回的卡面大小差到这么多以内、位置差到短边的这么多以内，才交给真卡片。 */
    private const val NEAR_SIZE = 0.14f
    private const val NEAR_SHIFT = 0.6f

    /** 离原位近到这个程度时，替身已经退完。 */
    private const val STAND_IN_GONE = 0.3f

    private var armed: Pair<String, Origin>?
        get() = scope.armed
        set(value) { scope.armed = value }

    private val byType get() = scope.byType

    /**
     * 元素被点时由 [ZoomOrigin.open] 调用（[routeId] 即 [PageRoute.id]）；随后那一次跳转如果正好去这个路由，就用这个起点。
     * 不对外：起点一律经元素的锚点登记，藏 / 交还才会和转场对得上。
     */
    internal fun arm(routeId: String, origin: Origin) {
        armed = routeId to origin
    }

    /**
     * 每次压栈时由应用调用：只有紧接在点击之后、去同一个路由的那一次才用起点，
     * 否则把这个类型的旧起点清掉，免得从搜索进同一页时从上次那一格飞出来。
     * 上一次转场还挂着就当场收掉（不在绘制阶段，不必等下一帧换手），不和新转场交错。
     */
    /** 可独立开关的首帧时钟种子（Cfix），默认关闭以便 A/B 对照。 */
    var seedFirstFrameEnabled: Boolean = false

    /** 可独立开关的底页模糊半径离散量化，默认关闭以便 A/B 对照。 */
    var quantizeBlurEnabled: Boolean = false

    /** 可独立开关的关闭期跳过全屏 Offscreen 滤镜拷贝（保留按住手势拖动亚像素采样）。 */
    var skipPopOffscreenTransform: Boolean = false

    /** 可独立开关的关闭期两级静态底页缓存（仅在程序/甩手关闭且远离原卡交接区时生效）。 */
    var cachePopBehindLayer: Boolean = false

    /** 可独立开关的根底页 1/4 分辨率预模糊 + 双层淡入（全过程只模糊一次，零切桶重编译）。 */
    var preblurBehindEnabled: Boolean = false

    /** 预模糊底图的降采样比例（默认 1/4，支持 1/8 对比测试）。 */
    var preblurDownscale: Float = Recede.PREBLUR_DOWNSCALE

    internal fun shouldPreblurBehind(
        origin: Origin?,
        active: ContentTransition?,
        transparent: Boolean,
        supported: Boolean = preblurBackdropSupported,
    ): Boolean = preblurBehindEnabled && supported && origin != null && active != null &&
        origin.fromRoot &&
        active.origin === origin &&
        !active.ending && !transparent

    internal fun isPreblurBehindActive(origin: Origin?): Boolean =
        shouldPreblurBehind(origin, contentState.value, origin != null && isTransparentOrigin(origin))

    /** 根页非圆钮非头图卡片走静态底页时，全程保持静态底页与顶层替身至 ending 同帧换手。 */
    internal fun keepStaticUntilEnding(transition: ContentTransition): Boolean =
        isPreblurBehindActive(transition.origin) &&
            transition.origin.snapshot != null &&
            !transition.origin.round &&
            transition.origin.source?.headerHeight == null

    internal fun shouldCachePopBehind(
        origin: Origin?,
        active: ContentTransition?,
        transparent: Boolean,
    ): Boolean = cachePopBehindLayer && origin != null && active != null &&
        active.origin === origin &&
        active.popping && !active.held && !active.ending &&
        active.away >= 1f && !transparent

    internal fun isPopBehindCached(origin: Origin?): Boolean =
        shouldCachePopBehind(origin, contentState.value, origin != null && isTransparentOrigin(origin))

    /** 记录与 withFrameNanos 同域的最近帧时间戳，供预种 CardMotion 首步推进。 */
    internal fun noteFrameNanos(nowNanos: Long) {
        if (nowNanos > 0L) scope.lastFrameNanos = nowNanos
    }

    /** 同步记录导航宿主视口尺寸，供 [onPush] 预种转场叠加层。 */
    internal fun updateViewportSize(size: Size) {
        scope.viewportSize = if (size.width > 0f && size.height > 0f) size else Size.Zero
    }

    /** 登记已挂载导航宿主的栈顶路由读取器，供嵌套宿主安全判定预种转场是否被弹出。 */
    internal fun registerHostTop(provider: () -> String?): () -> Unit {
        val target = scope
        target.hostTopProviders += provider
        return { target.hostTopProviders.remove(provider) }
    }

    /** 预种后尚未挂载目标页就被立即弹出时，同步取消预种转场，避免空跑或双画。 */
    internal fun cancelPendingIfPopped(): Boolean {
        val pendingId = scope.pendingRouteId ?: return false
        val providers = scope.hostTopProviders
        if (providers.isEmpty() || providers.any { it() == pendingId }) return false
        scope.pendingRouteId = null
        val pendingOrigin = scope.pending
        val current = contentState.value
        if (current != null && !current.popping && !current.ending && current.origin === pendingOrigin) {
            scope.pending = null
            if (!current.overlayReady) {
                current.origin.gone = true
                contentState.value = null
                return true
            }
            val reversed = ContentTransition(
                current.origin, progress = 0f, current.full, popping = true,
                current.motion, ++scope.nextEpoch,
            ).also {
                it.receded = current.receded
                it.overlayReady = true
                it.layers = current.layers
                it.endRequested = true
                if (it.landingFace) {
                    val distance = it.awayFrom(current.origin.fallbackBounds)
                    if (distance > 0f && distance < 1f) {
                        it.reversingNearOrigin = true
                        it.nearPeak = distance
                    }
                    it.reversingFace = CardZoom.veilAlpha(it.grown) > 0f
                }
            }
            contentState.value = reversed
            return false
        }
        return false
    }

    /** 编程返回时预种返回转场，与打开预种对称，省去等待导航库推进 d < 0 的空帧。 */
    fun onPop(route: PageRoute) {
        if (contentState.value != null) return
        val origin = byType[route::class] ?: return
        if (origin.gone || origin.round || origin.snapshot == null) return
        val full = scope.viewportSize
        if (full.width <= 0f || full.height <= 0f) return
        contentState.value = ContentTransition(
            origin, progress = 1f, full, popping = true,
            CardMotion(Rect(0f, 0f, full.width, full.height)), ++scope.nextEpoch,
        ).also {
            it.pendingPop = true
        }
    }

    internal fun acquireTransparent(type: KClass<out PageRoute>) {
        scope.transparentCounts[type] = (scope.transparentCounts[type] ?: 0) + 1
    }

    internal fun releaseTransparent(type: KClass<out PageRoute>) {
        val next = (scope.transparentCounts[type] ?: 0) - 1
        if (next <= 0) scope.transparentCounts.remove(type)
        else scope.transparentCounts[type] = next
    }

    internal fun isTransparent(type: KClass<out PageRoute>): Boolean =
        (scope.transparentCounts[type] ?: 0) > 0

    internal fun isTransparentOrigin(origin: Origin): Boolean =
        scope.byType.any { (type, registered) -> registered === origin && isTransparent(type) }

    fun onPush(route: PageRoute, aboveRoot: Boolean) {
        interrupt()
        val a = armed
        armed = null
        val fromOrigin = a != null && a.first == route.id
        if (fromOrigin) {
            a.second.fromRoot = aboveRoot
            byType[route::class] = a.second
            scope.pending = a.second
            val full = scope.viewportSize
            if (!a.second.round && a.second.snapshot != null && full.width > 0f && full.height > 0f) {
                scope.pendingRouteId = route.id
                val motion = CardMotion(pressed(a.second)).also {
                    if (seedFirstFrameEnabled && scope.lastFrameNanos > 0L) it.seedFirstFrame(scope.lastFrameNanos)
                }
                contentState.value = ContentTransition(
                    a.second, 0f, full, popping = false,
                    motion, ++scope.nextEpoch,
                )
            } else {
                scope.pendingRouteId = null
            }
        } else {
            byType.remove(route::class)
            scope.pendingRouteId = null
        }
        if (aboveRoot) coveredFromOriginState.value = fromOrigin
    }

    /**
     * 有新的去处顶掉了还在跑的转场（压了新页、切 tab 一路退回主页）：这一次当场收尾，不在绘制阶段，
     * 不必等下一帧换手。返回途中的那一页从此不画（[Origin.gone]）：它还在每帧上报，
     * 不标的话会被 [report] 当成新转场从全屏再缩一遍。
     */
    internal fun interrupt() {
        scope.pending = null
        scope.pendingRouteId = null
        val current = contentState.value ?: return
        if (current.returningToCard) current.origin.gone = true
        contentState.value = null
    }

    /**
     * 刚点的那一格没压进这个栈（交给一镜到底的独立窗口了）：只撤掉待用的起点。
     * 栈里已有页面的返回落点不动，不然从子页里开独立窗口，回来时那些子页都缩不回自己的格子。
     */
    fun disarm() {
        armed = null
    }

    /**
     * 主页的格子已经不在原来的位置了（比如切到了别的 tab），返回时不能再往那儿缩。
     * 应用在一路退回主页并切 tab 时调用。
     */
    fun clear() {
        interrupt()
        armed = null
        byType.clear()
        coveredFromOriginState.value = false
        scope.viewportSize = Size.Zero
        scope.lastFrameNanos = Long.MIN_VALUE
        scope.transparentCounts.clear()
    }

    /** 从压栈到叠加层第一次绘制之间，只有被点的卡片沿用松手时的缩放。 */
    internal fun pendingPress(source: ZoomOrigin): Origin? {
        // 展开首帧前已改为返回，也要保持按压，直到叠加层接手，避免先恢复原大再缩回去。
        val opening = scope.pending ?: contentState.value?.takeIf {
            !it.overlayReady && !it.ending && (!it.popping || it.grown == 0f)
        }?.origin
        return opening?.takeIf { it.source === source }
    }

    /** 本次进栈有没有起点。 */
    fun originOf(type: KClass<out PageRoute>): Origin? = byType[type]
}

/**
 * 顶栏圆钮 ↔ 整页（容器变形）的画法：窗口从按钮的矩形一路长到全屏，页面等比缩放铺满窗口、按窗口裁切。
 * 窗口怎么动和卡片一样由 [CardMotion] 的弹簧给，这里只管长到几成时画成什么样。
 */
object ButtonZoom {
    private const val FADE_END = 0.05f

    /** 没有起点、整屏平移的页程序跳转时用的曲线（见 [expandFromOrigin]），接近匀速。 */
    val Easing: Easing = CubicBezierEasing(0.3f, 0.15f, 0.6f, 0.95f)

    /** 起点是不是圆钮：圆钮和卡片共用几何，内容交接各自处理。 */
    fun isCircle(origin: ExpandOrigins.Origin): Boolean = origin.round

    /**
     * 圆钮变成页面时，页面内容的透明度：先是按钮长成的面板，长到一定大小后内容才在面板下浮出来。
     * 一上来就整页显出来的话，一按下去按钮就成了「装着整页缩略图的圆」。[grown]：窗口长到了几成。
     */
    fun contentAlpha(grown: Float): Float = smooth((grown - 0.09f) / 0.29f)

    /** 按钮长成的那块玻璃还剩几成，和 [contentAlpha] 交叉：页面浮出来它才退，中间不换成别的东西。 */
    fun coverAlpha(grown: Float): Float = 1f - smooth((grown - 0.14f) / 0.32f)

    /** 玻璃背后垫实了几成：贴近按钮时透出后面的画面，和真按钮一样；一离开就垫实，长大了也不透底。 */
    internal fun backing(grown: Float): Float = smooth(grown / 0.08f)

    /** 按钮的图标还剩几成；化开时越来越糊，和浮出来的页面在最糊的时候交接。 */
    internal fun iconAlpha(grown: Float): Float = 1f - smooth((grown - 0.04f) / 0.24f)

    /** 页面内容糊几成：显出来时最糊，长开的途中变清楚。 */
    internal fun contentBlur(grown: Float): Float = 1f - smooth((grown - 0.16f) / 0.5f)

    /** 图标化开、页面浮出来时最糊的程度，屏幕上的大小。和按钮变菜单一样。 */
    internal val MorphBlur = 18.dp

    /** 整页等比缩放铺满 [window]、按它裁切。[grown]：长到了几成，圆角、投影、起步的淡入按它走。 */
    fun draw(scope: GraphicsLayerScope, window: Rect, grown: Float, from: Rect, full: Size, endCorner: Float) = with(scope) {
        val width = window.width.coerceAtLeast(1f)
        val height = window.height.coerceAtLeast(1f)
        val s = maxOf(width / full.width, height / full.height).coerceIn(0.01f, 1f)
        transformOrigin = TransformOrigin(0f, 0f)
        scaleX = s
        scaleY = s
        translationX = window.left
        translationY = window.top
        // 裁切形状写在缩放前的页面坐标里
        shape = RoundRectIn(Rect(0f, 0f, width / s, height / s), lerp(from.minDimension / 2f, endCorner, grown) / s)
        clip = true
        // 飞行时带投影，铺满前收掉
        shadowElevation = 20.dp.toPx() * (1f - grown)
        alpha = (grown / FADE_END).coerceIn(0f, 1f)
    }
}

/**
 * 挂在底栏上的子页用：那里的返回栈只有它一页，从不进出，不读卡片的起点。
 * 读了的话，这一类页面从格子打开再返回后留下的「已退回」标记会让底栏上的它整页不画。
 */
// lazy：[ExpandMotion] 在本文件靠后声明，顶层属性按书写顺序初始化
val TabPageTransition: PageTransition by lazy { navGraphicsTransition(motion = ExpandMotion) { } }

/**
 * 给类型 [type] 的页面用的转场。起点每一帧现读，所以起点被清掉以后，返回动画会自动退回普通平移。
 *
 * `relativeDepth`（= animatedTop - index，已按源码核对）：
 * - `-1..0`：这一页正在进场或退场，-1 在屏幕外，0 是停稳的栈顶；
 * - `0..1`：这一页被上面一页盖住。miuix-nav 规定被盖住那一层的样子由**上面那一页**的转场决定，
 *   所以这里也要处理 `d > 0`：从格子放大出来时那一页按 [Recede] 往后退；
 *   没有起点时照搬默认转场的视差。
 *
 * @param screenCornerPx 全屏时的圆角，传屏幕的物理圆角，
 *   让放大到最后和系统的圆角裁剪接上。
 *
 * 有起点（放大 / 缩回）和没起点（整屏平移）的页要两种不同的时钟，转场却是按页面类型注册的一份。
 * 导航库在栈顶那一页换了之后才读 [PageTransition.motion]（压栈时 [ExpandOrigins.onPush] 已经记好起点），
 * 所以这里按此刻有没有起点现给：没起点的走 [PageSlideMotion]，和页内二级页同一条安卓标准曲线。
 */
fun expandFromOrigin(type: KClass<out PageRoute>, screenCornerPx: Float, transparent: Boolean = false): PageTransition {
    // 导航库这一次实际拿去跑的时钟：起点后来被清掉（切了 tab）时，返回仍按压栈那会儿的时钟画
    var clock: NavMotion = ExpandMotion
    val base = navGraphicsTransition(
        // 右滑返回由 [swipeBack] 发给系统的返回分发器，导航库自己那条会跳过页内的上一级
        dismissDirection = NavSwipeDirection.None,
        motion = ExpandMotion,
        scrim = { scope ->
            val depth = scope.relativeDepth.coerceIn(0f, 1f)
            val active = ExpandOrigins.contentTransition.value
            if (active != null && active.origin === ExpandOrigins.originOf(type)) active.faceScrim(depth) else depth
        },
    ) { scope ->
        val d = scope.relativeDepth
        val origin = ExpandOrigins.originOf(type)
        // 手势拖着的时候栈还没变，change 仍是上一次的「压栈」：要算作正在返回，不然会当成又打开一次、从卡片重新放大。
        // 反悔弹回全屏的那段也是同一次返回倒着走
        val byHand = scope.role != NavRole.Outgoing && scope.gesture != null ||
            scope.settle?.phase == NavSettlePhase.Cancel
        val popping = scope.change is NavChange.Pop || byHand
        // 平移页正常走的是 PageSlideMotion，曲线已经在时钟里，d 直接用。
        // 只有起点被清掉、库还在跑匀速时钟的那种返回，才在程序跳转时补一条曲线；跟手和松手后的落定保持线性
        val slideEased = clock === ExpandMotion && scope.gesture == null && scope.settle?.phase.let {
            it != NavSettlePhase.Commit &&
                it != NavSettlePhase.Cancel
        }
        val width = scope.layoutSize.width.toFloat()
        val rtl = scope.layoutDirection == LayoutDirection.Rtl
        // 手势是整个栈共用的一份：下面那页的返回手势按着时，已经出栈、还在退场的这一页也读得到它。
        // 那不是这一页的手势，不能当成「手指按着这一页」——否则收着的卡面会改去跟导航进度，被拉回去放大一截
        val ownGesture = scope.gesture != null && scope.role != NavRole.Outgoing
        if (d > 0f) {
            val active = ExpandOrigins.contentTransition.value
            val keepBehind = transparent || ExpandOrigins.isTransparent(type) ||
                (active != null && active.pendingPop && active.origin === origin)
            if (origin == null) {
                // 和 NavTransitions.MiuixDefault 一样：被盖住时往前缘视差四分之一屏宽，略微变淡；
                // 程序跳转时和上面那页同一条曲线
                val covered = d.coerceIn(0f, 1f)
                // 补曲线时（见 slideEased）进场和返回在 d 上方向相反：曲线按时间先后套，返回时镜像
                val cover = when {
                    !slideEased -> covered
                    popping -> 1f - ButtonZoom.Easing.transform(1f - covered)
                    else -> ButtonZoom.Easing.transform(covered)
                }
                translationX = (if (rtl) 1f else -1f) * cover * width * 0.25f
                // 整页变淡要整层离屏合成（默认 Auto）：不能用 ModulateAlpha 把透明度逐条乘到绘制上。
                // 页里有互相叠着的层——玻璃底栏的投影层和按外扩矩形裁出的材质贴片（Src 回填）——
                // 各乘一遍再叠，贴片边界就是一圈矩形断层，打开、返回二级页时底栏阴影被截成方块。
                alpha = 1f - 0.1f * cover
            } else {
                // 不透明详情页已铺满全屏且完全不透明时提前剔除底页模糊绘制，保留透明详情与返回路径。
                val fullyOccluded = !keepBehind && active != null && active.origin === origin &&
                    !active.popping && !active.held && !active.ending &&
                    active.grown >= 0.995f &&
                    CardZoom.pageAlpha(active.grown, false) >= 1f &&
                    abs(active.window.left) < 0.5f && abs(active.window.top) < 0.5f &&
                    abs(active.window.right - active.full.width) < 0.5f &&
                    abs(active.window.bottom - active.full.height) < 0.5f
                if (fullyOccluded) {
                    renderEffect = null
                    alpha = 0f
                    return@navGraphicsTransition
                }
                // 底页保留原来的模糊、缩放和压暗。被完全遮住时无需计算模糊；启用预模糊双层淡入或关闭期静态缓存时由 RootPageFrame 统一绘制。
                if (ExpandOrigins.isPreblurBehindActive(origin) || ExpandOrigins.isPopBehindCached(origin)) {
                    renderEffect = null
                } else if (d < 1f || keepBehind) {
                    blurBehind(Recede.behind(d.coerceAtMost(1f)))
                }
            }
            // 完全被盖住：这一页不用画了；透明详情下方仍须保留底页。
            if (d >= 1f && !keepBehind) alpha = 0f
            return@navGraphicsTransition
        }
        if (origin == null) {
            // 默认转场的进出场：从后缘整屏滑入、滑出。取整到整像素，避免圆角边缘在小数位置上闪一条细线
            val t = (-d).coerceIn(0f, 1f)
            val offset = when {
                !slideEased -> t
                popping -> ButtonZoom.Easing.transform(t)
                else -> 1f - ButtonZoom.Easing.transform(1f - t)
            }
            translationX = kotlin.math.round((if (rtl) -1f else 1f) * offset * width)
            // 上面那张卡还在往这一页上收，这一页就开始退场了（返回途中又按了返回）：被盖着时它的后退由
            // 上面那页的转场画，换成自己的转场后接着按同一个深度糊，不在换手那一帧跳回清晰（内容同理，见 Recede.ofPage）
            blurBehind(Recede.landing())
            return@navGraphicsTransition
        }
        // 停稳在栈顶：在动的是别的页（上面刚压进来或刚退走一页），这一页原样画
        if (d >= 0f) {
            val tail = ExpandOrigins.contentTransition.value
            val prePopping = tail?.origin === origin && tail.pendingPop
            if (!prePopping) {
                if (ExpandOrigins.atRest(origin) == ExpandOrigins.Frame.Hide) {
                    alpha = 0f
                    return@navGraphicsTransition
                }
                if (tail?.origin !== origin || !tail.restoringPage) return@navGraphicsTransition
            }
        }
        // 已经出屏
        if (d <= -1f) {
            ExpandOrigins.offScreen(origin)
            alpha = 0f
            return@navGraphicsTransition
        }
        // 0 = 还在原处，1 = 全屏。时钟是线性的：节奏全在 [CardMotion] 的弹簧里
        val p = (1f + d).coerceIn(0f, 1f)
        val full = Size(width, scope.layoutSize.height.toFloat())
        if (full.width <= 0f || full.height <= 0f) return@navGraphicsTransition

        val pull = scope.gesture?.takeIf { byHand }?.let {
            val side = if (it.swipeEdge == NavSwipeEdge.Right) -1f else 1f
            Offset(side, (it.touchY - it.initialTouchY).takeIf { dy -> dy.isFinite() } ?: 0f)
        }
        // 登记进度：叠加层和「藏原件」都读它
        val frame = if (d >= 0f) ExpandOrigins.Frame.Draw
        else ExpandOrigins.report(origin, p, full, popping, running = scope.isRunning, held = byHand, pull = pull)
        if (frame == ExpandOrigins.Frame.Hide) {
            alpha = 0f
            return@navGraphicsTransition
        }

        // 窗口在屏幕坐标里从被点的格子长到全屏。起始帧的窗口就是那一格的尺寸，
        // 页面按「铺满窗口」等比缩放，所以不会出现一张小页面浮在格子中间。
        // 内容交接和展开同时开始，不单独停在起点等待淡入。
        // 窗口由这一次转场自己的弹簧给（和叠加层读的是同一份）；没登记上（另一张卡正在飞）就按进度直线走
        val live = ExpandOrigins.contentTransition.value?.takeIf { it.origin === origin }
        val effectivePopping = popping || live?.pendingPop == true
        if (live != null && d < 0f) {
            // 取消弹簧会把最后一小段直接报成 0。在剩余 0.8% 以内提前接手，让四边以零速度到位。
            live.aligningCancel = scope.settle?.phase == NavSettlePhase.Cancel && p >= 0.992f
        }
        // 保留上面的 report 和导航时钟；交还输入时用全屏原位命中，不能让圆角或亚像素缝隙露出底页。
        if (live?.openingAtRest == true) return@navGraphicsTransition
        val window = live?.window ?: ExpandOrigins.mix(origin.bounds, Rect(0f, 0f, full.width, full.height), p)
        val grown = live?.grown ?: p
        // 圆钮：叠加层把按钮那块玻璃长成面板，页面内容晚一点从里面浮出来（见 ButtonMorph）
        if (ButtonZoom.isCircle(origin)) {
            ButtonZoom.draw(this, window, grown, origin.bounds, full, screenCornerPx)
            if (origin.snapshot != null) alpha = ButtonZoom.contentAlpha(grown)
            // 页面正缩着画：糊的半径按缩放换算回去，屏幕上才是那么糊；封个顶，太大了算不动
            val blur = (ButtonZoom.MorphBlur.toPx() * ButtonZoom.contentBlur(grown) / scaleX.coerceAtLeast(0.05f)).coerceAtMost(PAGE_BLUR_MAX_PX)
            val blurred = blur > 0.5f && alpha > 0f
            renderEffect = if (blurred) live?.layers?.pageBlur(blur) ?: BlurEffect(blur, blur, TileMode.Clamp) else null
            compositingStrategy = if (blurred) CompositingStrategy.Auto else modulateUnlessHidden(alpha)
            return@navGraphicsTransition
        }
        val s = CardZoom.pageScale(window, full)
        val radius = lerp(origin.cornerPx, screenCornerPx, grown) / s
        // 在展开初段淡入页面内容，中段之前页面就已经完全显出来。
        // 返回时页面一直保持不透明，缩到格子前最后一刻才淡出；中段的内容交接由叠加层完成。
        // 逐条绘制指令调透明度，避免整页先进离屏缓冲再合成。
        alpha = if (origin.snapshot != null) {
            // 卡片贴近原位时是透明玻璃，页面不能垫在下面透出来：面板底色铺满后才出现（见 CardZoom）
            val ordinary = CardZoom.pageAlpha(grown, effectivePopping)
            live?.detailAlpha(ordinary) ?: ordinary
        } else if (effectivePopping) {
            ((p - POP_FADE_END) / (POP_FADE_START - POP_FADE_END)).coerceIn(0f, 1f)
        } else {
            val fade = (p / ORIGIN_FADE_END).coerceIn(0f, 1f)
            smooth(fade)
        }
        // 录下的画面糊着化开，页面在同一处由糊变清，和圆钮一样
        val blur = if (!origin.recorded) 0f
        else (ButtonZoom.MorphBlur.toPx() * ButtonZoom.contentBlur(grown) / s).coerceAtMost(PAGE_BLUR_MAX_PX)
        val blurred = blur > 0.5f && alpha > 0f
        // 开关和跟手共用同一种采样，换向时文字仍随整页做亚像素变换。
        // 透明和模糊阶段沿用各自的合成方式，避免叠加第二个滤镜。
        // 启用 preblurBehindEnabled 时，非跟手打开与关闭双路径均走 1-pass 图层变换以省掉全屏 Offscreen 拷贝；
        // 仅启用 skipPopOffscreenTransform 时只跳过关闭期。手指按住慢拖始终保留亚像素采样。
        val skipOffscreen = !byHand && ((ExpandOrigins.skipPopOffscreenTransform && effectivePopping) || ExpandOrigins.preblurBehindEnabled)
        val sampled = if (!blurred && !skipOffscreen && alpha == 1f && live != null && !live.ending) {
            live.layers.transform(s, window.topLeft)
        } else null
        transformOrigin = TransformOrigin(0f, 0f)
        clip = true
        if (sampled != null && live != null) {
            scaleX = 1f
            scaleY = 1f
            translationX = 0f
            translationY = 0f
            shape = live.layers.clipAt(window, radius * s)
            renderEffect = sampled
            compositingStrategy = CompositingStrategy.Offscreen
        } else {
            scaleX = s
            scaleY = s
            translationX = window.left
            translationY = window.top
            val local = Rect(0f, 0f, window.width.coerceAtLeast(1f) / s, window.height.coerceAtLeast(1f) / s)
            shape = live?.layers?.clipAt(local, radius) ?: RoundRectIn(local, radius)
            renderEffect = if (blurred) live?.layers?.pageBlur(blur) ?: BlurEffect(blur, blur, TileMode.Clamp) else null
            compositingStrategy = if (blurred) CompositingStrategy.Auto else modulateUnlessHidden(alpha)
        }
        // 缩回去的页看不见以后，还要等导航时钟走完才撤，点击仍按图层的位置命中。移出屏幕，不再压着原卡
        if (effectivePopping && !byHand && alpha <= 0f) translationX = -2f * full.width
    }
    return object : PageTransition by base {
        override val motion: top.yukonga.miuix.kmp.nav.transition.NavMotion
            get() = (if (ExpandOrigins.originOf(type) == null) PageSlideMotion else ExpandMotion).also { clock = it }
    }
}

internal expect fun cardPageTransform(scale: Float, offset: Offset): RenderEffect?

/** 每种效果只保留最后一份。同帧重报或手势停住时精确复用，不舍入、不缓存页面画面。 */
internal class CardLayers {
    private var behindRadius = 0f
    private var behindEffect: RenderEffect? = null
    private var pageRadius = 0f
    private var pageEffect: RenderEffect? = null
    private var sampleScale = Float.NaN
    private var sampleOffset = Offset.Zero
    private var sampleEffect: RenderEffect? = null
    private var clipRect: Rect? = null
    private var clipRadius = 0f
    private var clipShape: RoundRectIn? = null

    fun transform(scale: Float, offset: Offset): RenderEffect? {
        // 首次收起或尾段与全屏原位对齐（误差 < 0.25px）时跳过全屏 Offscreen 滤镜拷贝。
        if (abs(scale - 1f) < 1e-4f && abs(offset.x) < 0.25f && abs(offset.y) < 0.25f) return null
        if (sampleScale != scale || sampleOffset != offset) {
            sampleEffect = cardPageTransform(scale, offset)
            sampleScale = scale
            sampleOffset = offset
        }
        return sampleEffect
    }

    fun clipAt(bounds: Rect, radius: Float): RoundRectIn {
        if (clipRadius == radius && clipRect == bounds) clipShape?.let { return it }
        clipRect = bounds
        clipRadius = radius
        return RoundRectIn(bounds, radius).also { clipShape = it }
    }

    fun behindBlur(radius: Float): RenderEffect {
        if (radius == behindRadius) behindEffect?.let { return it }
        behindRadius = radius
        return BlurEffect(radius, radius, TileMode.Clamp).also { behindEffect = it }
    }

    fun pageBlur(radius: Float): RenderEffect {
        if (radius == pageRadius) pageEffect?.let { return it }
        pageRadius = radius
        return BlurEffect(radius, radius, TileMode.Clamp).also { pageEffect = it }
    }
}

/** 底下那页整页糊掉，和上面那页拉开层次。[behind] 见 [Recede]。页面仍然铺满，糊到屏幕边也不露底。 */
private fun GraphicsLayerScope.blurBehind(behind: Float) {
    val blur = (if (ExpandOrigins.quantizeBlurEnabled) Recede.quantizedBlur(behind) else Recede.blur(behind)).toPx()
    clip = true
    renderEffect = if (blur > 0.5f) {
        ExpandOrigins.contentTransition.value?.layers?.behindBlur(blur) ?: BlurEffect(blur, blur, TileMode.Clamp)
    } else null
}

/**
 * 逐条指令调透明度（ModulateAlpha）省掉整页离屏，但它只淡这一层自己的绘制指令：页面里嵌套的子图层
 * （卡片、顶栏）和这一层的投影照样画。透明度到 0 时那些东西仍会缩在起点处显出来——圆钮返回最后
 * 那团发暗的内容和外面那圈投影就是它。到 0 时改回普通合成，系统整层跳过不画。
 */
private fun modulateUnlessHidden(alpha: Float): CompositingStrategy =
    if (alpha <= 0f) CompositingStrategy.Auto else CompositingStrategy.ModulateAlpha

/** 圆钮长成的页面最多糊这么多（缩放前的像素）。 */
private const val PAGE_BLUR_MAX_PX = 90f

/** 叠加层最多等这么多帧：迟迟不来也照常演，不能卡死在起点。 */
private const val READY_WAIT_FRAMES = 10

/** 进度低于它时原件显示，高于它时藏起来，和叠加层的淡入淡出同一段。 */
private const val SOURCE_HANDOFF = 0.05f

/** 页面内容在展开初段接入，不单独停留。 */
private const val ORIGIN_FADE_END = 0.08f

/** 返回时窗口缩回格子后在格子上淡出，交还给原来的格子。 */
private const val POP_FADE_START = 0.06f
private const val POP_FADE_END = 0.015f

/**
 * 格子放大 / 缩回的时钟，匀速：节奏在 [CardMotion] 的弹簧里。
 * 手势返回松手后也走这段固定时长，和按返回键一样：卡片飞回去由 [CardMotion] 的弹簧管，页面要留到它飞完才能撤。
 * 跟着手指的速度收尾的话，甩得快页面先没了，卡片还在半路，中间空掉一下。反悔弹回全屏仍用弹簧。
 */
private val ExpandMotion = NavMotion(
    commit = NavSettleSpec.Tween(
        durationMillis = EXPAND_DURATION_MS,
        easing = LinearEasing,
    ),
    cancel = NavSettleSpec.Spring(),
    programmatic = NavSettleSpec.Tween(
        durationMillis = EXPAND_DURATION_MS,
        easing = LinearEasing,
    ),
)

private const val EXPAND_DURATION_MS = 460

/**
 * 没有起点的整屏平移：安卓标准的 360ms、(0.4, 0, 0.2, 1)（[AppPageMotion]），曲线直接放在时钟里，
 * 和页内二级页同一个观感。返回手势的跟手与落定照旧（和 [ExpandMotion] 同一组弹簧）。
 */
private val PageSlideMotion = NavMotion(
    commit = NavSettleSpec.Spring(),
    cancel = NavSettleSpec.Spring(),
    programmatic = NavSettleSpec.Tween(
        durationMillis = AppPageMotion.DurationMillis,
        easing = AppPageMotion.Easing,
    ),
)

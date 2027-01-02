package io.github.dzhz.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.pow
import kotlin.reflect.KClass

/*
 * 上面打开一页时，底下这页往后退。
 *
 * 一页分两种层：会滚动的正文绕页面中心缩小；其余都不动，包括背景（底色、壁纸、头图）和贴着屏幕边的栏（顶栏、页面底部的操作区、悬浮按钮）。
 * 背景跟着缩，四周会露出一圈底色；顶栏跟着缩，那条横贯屏幕的模糊就离开两边，像一张缩小的贴纸。
 *
 * [RecedePage] 说这一页该退多深，[RecedingContent] 包住要退的内容，没有包进去的原样不动。
 * 不知道里面怎么排的整页用 [RecedingPage]：里面有页面骨架就只退骨架的正文，没有就整页退。
 * 模糊和压暗是整页的，由转场在外面加（见 [expandFromOrigin]）。退多少只认一个进度，见 [Recede]。
 */

/**
 * 底下那页的样子，全部由「上面那页长到了几成」（0..1，下面叫 behind）定：缩多少、糊多少、暗多少。
 *
 * 层次靠缩放：它走在前面、幅度也大，上面那页还没盖住多少时就看得出底下在退。
 * 模糊收在后面，半路上仍认得出内容，不会把缩放糊没了。
 */
object Recede {
    /** 内容退到最深时的大小。 */
    const val SCALE = 0.8f
    private const val DIM = 0.42f
    private val BLUR = 24.dp
    internal const val PREBLUR_DOWNSCALE = 0.25f
    internal val MAX_BLUR: Dp = BLUR

    /** 7 档对数平滑离散模糊半径，避免连续浮点半径导致 Skia 高斯模糊核反复重编译 shader。 */
    val BLUR_BUCKETS: List<Dp> = listOf(2.dp, 4.dp, 7.dp, 10.dp, 14.dp, 18.dp, 24.dp)

    /** 双层预模糊交叉淡入透明度：0.04 以下纯清晰，0.92 以上纯模糊，中间单调平滑过渡。 */
    fun blurCrossfadeAlpha(behind: Float): Float {
        val b = behind.coerceIn(0f, 1f)
        if (b <= 0.04f) return 0f
        if (b >= 0.92f) return 1f
        val t = (b - 0.04f) / 0.88f
        val curved = t * t * (2f - t)
        return curved * curved * (3f - 2f * curved)
    }

    fun scale(behind: Float): Float {
        val left = 1f - behind.coerceIn(0f, 1f)
        return lerp(1f, SCALE, 1f - left * left)
    }

    fun blur(behind: Float): Dp = BLUR * behind.coerceIn(0f, 1f).let { it * it }

    /** 将连续模糊半径量化到 [BLUR_BUCKETS]（<= 0.5.dp 归零），保持单调非递减。 */
    fun quantizedBlur(behind: Float): Dp {
        val raw = blur(behind)
        if (raw <= 0.5.dp) return 0.dp
        val rawValue = raw.value
        var best = BLUR_BUCKETS[0]
        var bestDiff = kotlin.math.abs(rawValue - best.value)
        for (i in 1 until BLUR_BUCKETS.size) {
            val candidate = BLUR_BUCKETS[i]
            val diff = kotlin.math.abs(rawValue - candidate.value)
            if (diff < bestDiff) {
                best = candidate
                bestDiff = diff
            }
        }
        return best
    }

    /** 压暗的不透明度。 */
    fun dim(behind: Float): Float = DIM * behind.coerceIn(0f, 1f).pow(1.5f)

    /**
     * 盖在上面的那页长到了几成。有从起点放大的转场在跑就跟它的窗口走，飞回去落地时这里正好归零；
     * 导航库自己给的 [navDepth] 在返回快结束时会停在 0.2 上下，转场一结束才跳回 0，只在没有转场时用。
     * 返回快落位时点开下一张，新页画出第一帧之前也没有转场，这时底页还没开始退，不能照 [navDepth] 缩一下。
     */
    internal fun behind(navDepth: Float): Float {
        val t = ExpandOrigins.contentTransition.value
            ?: return if (ExpandOrigins.awaitingFirstFrame) 0f else navDepth.coerceIn(0f, 1f)
        return if (t.ending) 0f else t.grown
    }

    /** 上面那张卡还在往这一页上收、这一页自己就开始退场了：接着按同一个进度画。没有这种情况为 0。 */
    internal fun landing(): Float =
        ExpandOrigins.contentTransition.value?.takeIf { it.popping && !it.ending }?.grown ?: 0f

    /** 栈底主界面此刻退多深。[navDepth] 是它在返回栈里被盖住的深度。绘制阶段读，下同。 */
    fun ofRoot(navDepth: Float): Float =
        if (navDepth > 0f && ExpandOrigins.coveredFromOrigin.value) behind(navDepth) else 0f

    /** [type] 这种子页此刻退多深。 */
    fun ofPage(type: KClass<out PageRoute>, navDepth: Float): Float {
        val t = ExpandOrigins.contentTransition.value ?: return 0f
        val own = ExpandOrigins.originOf(type)
        return when {
            navDepth > 0f -> if (t.origin === own) 0f else behind(navDepth)
            navDepth == 0f -> 0f
            own == null -> landing()
            // 退到一半自己就开始往原处收：随窗口收小回到原样
            t.origin === own -> t.receded * t.grown
            else -> 0f
        }
    }
}

/** 一页此刻退多深（0 = 没退，1 = 退到底），和这一页的位置（各块内容绕同一个中心缩）。 */
@Stable
class PageRecede internal constructor(internal val depth: () -> Float) {
    internal var page: LayoutCoordinates? by mutableStateOf(null)
}

private val LocalPageRecede = staticCompositionLocalOf<PageRecede?> { null }

/** [RecedingPage] 里有几处自己管了往后退；一处都没有才整页退。 */
@Stable
internal class RecedingScope {
    var taken by mutableIntStateOf(0)
}

internal val LocalRecedingScope = staticCompositionLocalOf<RecedingScope?> { null }

/** 在 [RecedingPage] 里用：往后退由这里自己管，外面不再整页退。 */
@Composable
internal fun TakeOverReceding() {
    val scope = LocalRecedingScope.current ?: return
    DisposableEffect(scope) {
        scope.taken++
        onDispose { scope.taken-- }
    }
}

/** 一页的最外层。[depth] 在绘制阶段读；套在另一页里时取两者中深的那个。 */
@Composable
fun RecedePage(depth: () -> Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val outer = LocalPageRecede.current
    val current by rememberUpdatedState(depth)
    val recede = remember(outer) { PageRecede { maxOf(outer?.depth?.invoke() ?: 0f, current()) } }
    CompositionLocalProvider(LocalPageRecede provides recede) {
        Box(modifier.fillMaxSize().onPlaced { recede.page = it }, propagateMinConstraints = true) { content() }
    }
}

/**
 * 跟着页面往后退的内容。一页可以有好几块，缩起来仍是一个整体。
 * 里面不会再退第二次。[behind] 是内容缩小后露出来的底色，背景另外画了的不用给。
 */
@Composable
fun RecedingContent(modifier: Modifier = Modifier, behind: Color = Color.Unspecified, content: @Composable BoxScope.() -> Unit) {
    TakeOverReceding()
    Receding(LocalPageRecede.current, { true }, modifier, behind) {
        CompositionLocalProvider(LocalPageRecede provides null, LocalRecedingScope provides null) { content() }
    }
}

/**
 * 整页：里面用了 `PageScaffold`、`AppPageScaffold`，或者自己用 [RecedingContent] 标了内容的，只退那一部分，贴着屏幕边的栏不动；
 * 都没有的（付款码、小游戏这类全屏页）整页一起退。`PageHost` 登记的页面已经包好。
 */
@Composable
fun RecedingPage(modifier: Modifier = Modifier, behind: Color = Color.Unspecified, content: @Composable BoxScope.() -> Unit) {
    TakeOverReceding()
    val recede = LocalPageRecede.current
    val scope = remember { RecedingScope() }
    Receding(recede, { scope.taken == 0 }, modifier, behind) {
        CompositionLocalProvider(LocalRecedingScope provides scope.takeIf { recede != null }) { content() }
    }
}

/**
 * 骨架的正文。自己给顶栏录采样层的页面用它：放在 `glassSource` 里面，骨架传 `recedeBody = false`，顶栏糊的就是缩着的正文，和栏下面露出来的对得上。
 * 不在 [RecedingPage] 里（弹层、面板）时原样画，不跟着底下的页退。
 */
@Composable
fun RecedingBody(content: @Composable () -> Unit) {
    if (LocalRecedingScope.current == null) content() else RecedingContent { content() }
}

/** 弹层、提示、独立窗口从页面里打开，却不在那一页里：不跟着它往后退，里面用了骨架也不算那一页的。 */
@Composable
internal fun OutsidePages(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPageRecede provides null, LocalRecedingScope provides null, content = content)

/** @param whole 此刻是不是由这一层来缩 */
@Composable
private fun Receding(recede: PageRecede?, whole: () -> Boolean, modifier: Modifier, behind: Color, content: @Composable BoxScope.() -> Unit) {
    // 这一块左上角在页面里的位置：缩放的中心要落在页面中心，不是这一块自己的中心
    var at by remember { mutableStateOf(Offset.Zero) }
    val receding by remember(recede) { derivedStateOf { recede != null && whole() && recede.depth() > 0f } }
    Box(
        if (recede == null) modifier else modifier
            // 只在是否露出底色发生变化时重画，页面进出但退后深度始终为零时复用正文。
            .drawBehind { if (behind.isSpecified && receding) drawRect(behind) }
            .onGloballyPositioned { node ->
                recede.page?.takeIf { it.isAttached }?.let { at = it.localPositionOf(node, Offset.Zero) }
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    // 不退的时候不要这一层：页面自己进出时是逐条绘制指令调透明度的，正文整个裹进子图层就淡不掉
                    if (!receding) placeable.place(0, 0) else placeable.placeWithLayer(0, 0) {
                        val page = recede.page?.size ?: return@placeWithLayer
                        if (size.width <= 0f || size.height <= 0f) return@placeWithLayer
                        recede(
                            Recede.scale(recede.depth()),
                            TransformOrigin((page.width / 2f - at.x) / size.width, (page.height / 2f - at.y) / size.height),
                        )
                    }
                }
            },
        propagateMinConstraints = true,
        content = content,
    )
}

/** 退后的画法：绕 [pivot] 缩到 [scale]。编辑态收拢卡片也用它。 */
fun GraphicsLayerScope.recede(scale: Float, pivot: TransformOrigin) {
    transformOrigin = pivot
    scaleX = scale
    scaleY = scale
}

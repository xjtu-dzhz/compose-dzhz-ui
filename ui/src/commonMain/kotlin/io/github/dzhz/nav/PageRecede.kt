package io.github.dzhz.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.util.lerp

/*
 * 上面打开一页时，底下这页往后退。
 *
 * 一页分两种层：背景（底色、壁纸、头图）一直铺满屏幕；内容（顶栏、正文、底栏）绕页面中心一起缩小。
 * 整页一起缩的话，背景也离开屏幕边，四周会露出一圈底色。
 *
 * [RecedePage] 说这一页该退多深，[RecedingContent] 包住要退的内容。没有包进去的就是背景，原样不动。
 * 模糊和压暗是整页的，由转场在外面加（见 [expandFromOrigin]）。
 */

/** 一页此刻退多深（0 = 没退，1 = 退到底），和这一页的位置（各块内容绕同一个中心缩）。 */
@Stable
class PageRecede internal constructor(internal val depth: () -> Float) {
    internal var page: LayoutCoordinates? by mutableStateOf(null)
}

private val LocalPageRecede = staticCompositionLocalOf<PageRecede?> { null }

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
 * 跟着页面往后退的内容。一页可以有好几块（正文、顶栏、底栏各一块），缩起来仍是一个整体。
 * 里面不会再退第二次。[behind] 是内容缩小后露出来的底色，背景另外画了的不用给。
 */
@Composable
fun RecedingContent(modifier: Modifier = Modifier, behind: Color = Color.Unspecified, content: @Composable BoxScope.() -> Unit) {
    val recede = LocalPageRecede.current
    // 这一块左上角在页面里的位置：缩放的中心要落在页面中心，不是这一块自己的中心
    var at by remember { mutableStateOf(Offset.Zero) }
    val receding by remember(recede) { derivedStateOf { recede != null && recede.depth() > 0f } }
    Box(
        if (recede == null) modifier else modifier
            .drawBehind { if (behind.isSpecified && recede.depth() > 0f) drawRect(behind) }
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
                            recede.depth(), ButtonZoom.RECEDE_SCALE,
                            TransformOrigin((page.width / 2f - at.x) / size.width, (page.height / 2f - at.y) / size.height),
                        )
                    }
                }
            },
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(LocalPageRecede provides null) { content() }
    }
}

/** 退后的画法：绕 [pivot] 缩到 [scale]。首页编辑态收拢卡片也用它。 */
fun GraphicsLayerScope.recede(depth: Float, scale: Float, pivot: TransformOrigin) {
    val s = lerp(1f, scale, depth)
    transformOrigin = pivot
    scaleX = s
    scaleY = s
}

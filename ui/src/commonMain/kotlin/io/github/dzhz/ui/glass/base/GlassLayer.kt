// 改自 kyant backdrop 2.0.1（https://github.com/Kyant0/AndroidLiquidGlass ，Apache-2.0，Copyright 2025 Kyant），见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.toIntSize
import kotlin.math.abs

/** 原样画一遍内容。[RecordGlassNode] 靠「是不是这一份」判断能不能把录下的那层直接当屏幕内容画。 */
private val DrawContentAsIs: ContentDrawScope.() -> Unit = { drawContent() }

/**
 * 玻璃取样用的一层：挂了 [recordGlass] 的那棵子树录在里面，玻璃按自己的位置从中取一块。两种玻璃都从这里取。
 *
 * [cache] 只在内容复杂、又被多个玻璃取样时才开（强制缓存成纹理）；自带效果的层平台本来就会离屏。
 */
@Composable
fun rememberGlassLayer(
    graphicsLayer: GraphicsLayer = rememberGraphicsLayer(),
    cache: Boolean = false,
    onDraw: ContentDrawScope.() -> Unit = DrawContentAsIs,
): GlassLayer = remember(graphicsLayer, cache, onDraw) {
    graphicsLayer.compositingStrategy = if (cache) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    GlassLayer(graphicsLayer, onDraw)
}

@Stable
class GlassLayer internal constructor(val graphicsLayer: GraphicsLayer, internal val onDraw: ContentDrawScope.() -> Unit) {
    internal var coordinates: LayoutCoordinates? by mutableStateOf(null)

    /**
     * 内容在绘制阶段真的重录了一遍时回调。不能靠 [onDraw] 被调用来判断：把这一层导出成位图时平台会把同一个录制块再执行一遍，
     * 那不是内容变了。
     */
    var onRecorded: (() -> Unit)? = null

    internal val drawsContent: Boolean get() = onDraw === DrawContentAsIs

    /** 把压在 [glass] 底下的那一块画出来。玻璃自己就录在这一层里时不画：画下去是无限递归。 */
    fun DrawScope.drawBehind(glass: LayoutCoordinates?) {
        val at = glass ?: return
        val layer = coordinates ?: return
        if (layer.encloses(at)) return
        val offset = try {
            layer.localPositionOf(at)
        } catch (_: Exception) {
            at.positionInWindow() - layer.positionInWindow()
        }
        withTransform({ translate(-offset.x, -offset.y) }) { drawLayer(graphicsLayer) }
    }

    /**
     * 玻璃相对这一层的位置：它不变，取到的内容就不变，不用重录。
     * 整页一起缩放、位移时全局位置每帧都变，相对位置却没动，所以不能按全局位置判断。
     */
    fun offsetOf(glass: LayoutCoordinates): Offset {
        val layer = coordinates?.takeIf { it.isAttached } ?: return glass.positionInWindow()
        return try {
            layer.localPositionOf(glass)
        } catch (_: Exception) {
            glass.positionInWindow() - layer.positionInWindow()
        }
    }
}

/** 两次取样位置是否算动过：变换矩阵求逆有浮点抖动，不足半像素不算。 */
fun Offset.movedFrom(previous: Offset): Boolean = abs(x - previous.x) >= 0.5f || abs(y - previous.y) >= 0.5f

private fun LayoutCoordinates.encloses(target: LayoutCoordinates): Boolean {
    if (!target.isAttached) return false
    var parent = target.parentCoordinates
    while (parent != null) {
        if (parent === this) return true
        parent = parent.parentCoordinates
    }
    return false
}

/** 把这一棵子树录进 [layer]，给玻璃取样。 */
fun Modifier.recordGlass(layer: GlassLayer): Modifier = this then RecordGlassElement(layer)

private data class RecordGlassElement(val layer: GlassLayer) : ModifierNodeElement<RecordGlassNode>() {
    override fun create() = RecordGlassNode(layer)

    override fun update(node: RecordGlassNode) {
        if (node.layer !== layer) {
            node.layer.coordinates = null
            node.layer = layer
        }
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "recordGlass"
        properties["layer"] = layer
    }
}

private class RecordGlassNode(var layer: GlassLayer) : DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {
    override fun ContentDrawScope.draw() {
        // 录下的和屏幕上该出现的一样时只渲染一遍：先录进层里，再把同一层画上屏。
        // 这种层是嵌套的（壳的内容层里套着页面的内容层），各画两遍会按层数相乘。
        // 自定义过 onDraw 的层，两边本来就不是一回事，各画各的
        if (layer.drawsContent) {
            record { layer.onDraw(this) }
            drawLayer(layer.graphicsLayer)
        } else {
            drawContent()
            record { layer.onDraw(this) }
        }
        layer.onRecorded?.invoke()
    }

    private fun ContentDrawScope.record(block: ContentDrawScope.() -> Unit) {
        val content = this
        val density = requireDensity()
        layer.graphicsLayer.record(size.toIntSize()) {
            val previous = drawContext.density
            drawContext.density = density
            try {
                content.block()
            } finally {
                drawContext.density = previous
            }
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        // 坐标对象换了，所有从它取样的玻璃都要重录
        if (coordinates.isAttached && layer.coordinates !== coordinates) layer.coordinates = coordinates
    }

    override fun onDetach() {
        layer.coordinates = null
    }
}

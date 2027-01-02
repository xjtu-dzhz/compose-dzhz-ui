// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toIntSize
import kotlin.math.ceil

/**
 * 每个源只挂到一个内容节点, 该子树不得采样自身。parent 用于叠加所属窗口。
 *
 * [sampleOnly]：源节点只录进采样层、不画上屏。给玻璃垫一条采样底色时用（顶栏外的分类胶囊、
 * 列表里的搜索头）：这条底色和后面的页面同色，画上屏毫无用处，反而会把上方兄弟节点伸进来的
 * 投影整块盖掉，在它上沿切出一条硬线。少画一遍，录制照旧。
 */
@Composable
fun rememberGlassBackdrop(
    parent: GlassBackdrop? = null,
    sampleOnly: Boolean = false,
    drawSource: ContentDrawScope.() -> Unit = { drawContent() },
): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    val snapshotLayer = rememberGraphicsLayer()
    val source = rememberUpdatedState(drawSource)
    return remember(layer, snapshotLayer, parent, sampleOnly) {
        GlassBackdrop(layer, snapshotLayer, parent, sampleOnly) { source.value(this) }
    }
}

fun Modifier.glassBackdrop(backdrop: GlassBackdrop): Modifier = then(BackdropElement(backdrop))

/** 共享降采样快照的缩放比例：玻璃消费方自带模糊，0.5x 面积仅 1/4，多玻璃共享同一份 FBO 纹理。 */
private const val SharedSnapshotScale = 0.5f

/** 只持有源图层和坐标, 不持有效果、组件动画或输入状态。 */
class GlassBackdrop internal constructor(
    private val layer: GraphicsLayer,
    private val snapshotLayer: GraphicsLayer,
    private val parent: GlassBackdrop?,
    private val sampleOnly: Boolean,
    private val drawSource: ContentDrawScope.() -> Unit,
) {
    // 主内容默认不离屏（Auto）：正文直接全分辨率画上屏。
    // 只有显式标记的静态根源才共享 0.5x 离屏快照，消费方数量本身不改变采样分辨率。
    // 顶栏表面 / 菜单层等小区域或隔离层可置 isolate = true，直接 1.0x 单次离屏共享。
    private var isolate = false
    /** 即使只有 1 个消费者也走 0.5x 离屏共享快照（用于包住整个导航树或静态壁纸的根采样源）。 */
    private var sharedSnapshot = false
    private var activeConsumers = 0
    private var sourceInvalidator: (() -> Unit)? = null
    private var preDrawEnabler: (() -> Unit)? = null
    private var snapshotSize = IntSize.Zero
    private var snapshotDensity: Density? = null
    private var snapshotLayoutDirection: LayoutDirection? = null
    private var snapshotRecorded = false
    private val redrawSignal = mutableStateOf(Unit, neverEqualPolicy())
    // 自上次通知以来有没有跨窗口的采样者读过信号。没人读时不写：每次写都会让 Recomposer 再排一帧空帧
    private var crossWindowReader = false
    private val sourceToTarget = Matrix()
    // 首次采样可能先于源绘制, 就绪状态必须唤醒已等待的消费者。
    private var recorded by mutableStateOf(false)
    internal var coordinates: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())

    init {
        layer.compositingStrategy = CompositingStrategy.Auto
        snapshotLayer.compositingStrategy = CompositingStrategy.Offscreen
    }

    internal fun setIsolated(isolated: Boolean) {
        isolate = isolated
        updateCompositingStrategy()
    }

    /** 只读返回最近一次已录制的非仅采样层；不改变消费者计数或录制行为。 */
    internal fun recordedLayer(): GraphicsLayer? =
        layer.takeIf { recorded && !sampleOnly && !it.isReleased && it.size.width > 0 && it.size.height > 0 }

    /** 开启后即使仅 1 个消费者也通过 0.5x 离屏快照采样，避免转场/拖动时反复重放重型子树。 */
    fun setSharedSnapshot(enabled: Boolean) {
        sharedSnapshot = enabled
    }

    /** 材质组合在退出动画期间仍须存在, 源及父链随该组合成对保留和释放。 */
    @Composable
    internal fun RetainWhileComposed() {
        DisposableEffect(this) {
            retain()
            onDispose { release() }
        }
    }

    internal fun retain() {
        val wasIdle = activeConsumers == 0
        activeConsumers++
        parent?.retain()
        // 从无消费者切到有消费者：若此前因无人采样跳过了录制，立刻通知源节点补录一帧
        if (wasIdle && !recorded) sourceInvalidator?.invoke()
    }

    internal fun release() {
        check(activeConsumers > 0) { "背景源消费者必须成对释放" }
        activeConsumers--
        parent?.release()
    }

    internal fun attachHost(invalidator: () -> Unit, enablePreDraw: () -> Unit) {
        sourceInvalidator = invalidator
        preDrawEnabler = enablePreDraw
        if (activeConsumers > 0 && !recorded) invalidator()
        if (crossWindowReader) enablePreDraw()
    }

    internal fun detachHost() {
        sourceInvalidator = null
        preDrawEnabler = null
    }

    private fun updateCompositingStrategy() {
        if (layer.isReleased) return
        layer.compositingStrategy = if (isolate) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }

    /**
     * 顶替本层被采样的那些源。本层包住的东西比采样者要的多时用：底栏的源包着所有页面和它们的顶栏，
     * 而顶栏的模糊、每颗顶栏按钮又各自引用了一遍页面——渲染线程每帧同步时，采样者每引用本层一次，
     * 就把这些嵌套的引用全部重走一遍。底栏要的只是页面正文，让可见页面把正文层登记进来顶替。
     * 读它的地方在绘制阶段，增减会让采样者自己重画。
     */
    private val substitutes = MobileGlassSources(this, GlassBackdrop::retain, GlassBackdrop::release)

    /** 登记一个顶替源；它随登记被留住（没有别的采样者时也照常录制）。 */
    internal fun addSubstitute(source: GlassBackdrop) {
        substitutes.add(source)
    }

    /**
     * 采样前先铺的底色，只进采样、不上屏（`GlassPageBackdrop.setBase` / `GlassBarBackdrop.setBase`）。
     * 页面底色常画在采样层外面，正文自己又不透底：不补的话采到透明像素，材质补丁（Src 回填）把采样区刷黑、
     * 圆钮发灰、模糊散不开。顶替源（只录了正文）和本层两条路都先铺它。
     */
    internal var base = Color.Transparent

    internal fun removeSubstitute(source: GlassBackdrop) {
        substitutes.remove(source)
    }

    /**
     * 目标 DrawScope 原点须对应 target; 扩展采样区由调用方平移。
     *
     * [target] 在采样源里面时这一层不画：源里录着它自己，画下去就是无限递归，整个进程直接没了。
     */
    fun draw(scope: DrawScope, target: LayoutCoordinates) {
        sample(target, scope, null)
    }

    internal fun sample(target: LayoutCoordinates, scope: DrawScope?, commands: BackdropSample?) {
        // 铺满当前裁剪区：补丁按自身位置平移画布，按 scope 尺寸画的矩形盖不到右端的附件
        if (base.alpha > 0f) {
            if (commands != null) commands.append(color = base) else checkNotNull(scope).fillClip(base)
        }
        if (!substitutes.needsShell) {
            val bodies = substitutes.bodies
            for (i in bodies.indices) bodies[i].sample(target, scope, commands)
            return
        }
        parent?.sample(target, scope, commands)
        val source = coordinates ?: return
        if (!recorded || !source.isAttached || !target.isAttached || source.encloses(target)) return
        // 同窗口沿用 RenderNode 依赖更新; 仅跨窗口懒开启 PreDraw 监听, 避免平时持续空转。
        if (source.findRootCoordinates() !== target.findRootCoordinates()) {
            crossWindowReader = true
            preDrawEnabler?.invoke()
            redrawSignal.value
            commands?.invalidate()
        }
        val width = source.size.width.toFloat()
        val height = source.size.height.toFloat()
        if (width <= 0f || height <= 0f) return
        val origin = target.screenToLocal(source.localToScreen(Offset.Zero))
        val right = target.screenToLocal(source.localToScreen(Offset(width, 0f)))
        val bottom = target.screenToLocal(source.localToScreen(Offset(0f, height)))
        if (!origin.isFinite || !right.isFinite || !bottom.isFinite) return
        // 仅对显式开启 sharedSnapshot 的静态根源（如全局壁纸）贴 0.5x 离屏快照：
        // 滚动页面若整屏离屏，会破坏 HWUI 裁剪剔除，导致每滚动 1px 都在 Sync 阶段整屏重绘。
        val useSnapshot = !isolate && sharedSnapshot && snapshotRecorded && !snapshotLayer.isReleased
        val drawTargetLayer = if (useSnapshot) snapshotLayer else layer
        val invScale = if (useSnapshot) 1f / SharedSnapshotScale else 1f
        val xAxis = (right - origin) * (invScale / width)
        val yAxis = (bottom - origin) * (invScale / height)
        // shortcut: 仅支持二维仿射; 组件引入三维翻转时需使用完整投影矩阵。
        sourceToTarget[0, 0] = xAxis.x
        sourceToTarget[0, 1] = xAxis.y
        sourceToTarget[1, 0] = yAxis.x
        sourceToTarget[1, 1] = yAxis.y
        sourceToTarget[3, 0] = origin.x
        sourceToTarget[3, 1] = origin.y
        if (commands != null) commands.append(layer = drawTargetLayer, transform = sourceToTarget)
        else checkNotNull(scope).withTransform({ transform(sourceToTarget) }) { drawLayer(drawTargetLayer) }
    }

    /** 仅在几何/密度变化时在源节点绘制后录制一次 0.5x 快照引用指令；内容滚动由 HWUI RenderNode 依赖自动单次更新。 */
    private fun ensureSharedSnapshot(density: Density, layoutDirection: LayoutDirection, sourceSize: IntSize) {
        if (snapshotLayer.isReleased || sourceSize.width <= 0 || sourceSize.height <= 0) return
        val halfSize = IntSize(
            ceil(sourceSize.width * SharedSnapshotScale).toInt().coerceAtLeast(1),
            ceil(sourceSize.height * SharedSnapshotScale).toInt().coerceAtLeast(1),
        )
        if (snapshotRecorded && snapshotSize == halfSize && snapshotDensity == density && snapshotLayoutDirection == layoutDirection) {
            return
        }
        snapshotLayer.clipTo(halfSize)
        snapshotLayer.record(density, layoutDirection, halfSize) {
            scale(SharedSnapshotScale, SharedSnapshotScale, Offset.Zero) {
                drawLayer(layer)
            }
        }
        snapshotSize = halfSize
        snapshotDensity = density
        snapshotLayoutDirection = layoutDirection
        snapshotRecorded = true
    }

    internal fun recordAndDraw(scope: ContentDrawScope) {
        // 无任何玻璃消费者时直接透传绘制，跳过离屏/图层录制
        if (activeConsumers == 0) {
            recorded = false
            snapshotRecorded = false
            if (!sampleOnly) drawSource(scope)
            return
        }
        scope.apply {
            // 使用 DrawScope 的 record 重定向 Canvas, 补底和 drawContent 共用同一份录制。
            layer.clipTo(size.toIntSize())
            layer.record { drawSource(this@apply) }
            if (!sampleOnly) drawLayer(layer)
        }
        if (!isolate && sharedSnapshot) {
            val size = IntSize(ceil(scope.size.width).toInt(), ceil(scope.size.height).toInt())
            ensureSharedSnapshot(Density(scope.density, scope.fontScale), scope.layoutDirection, size)
        }
        recorded = true
        invalidate()
    }

    /** 通知跨窗口的采样者重画；它重画时读信号会重新登记，同窗口的靠 RenderNode 依赖自动更新。 */
    internal fun invalidate() {
        if (!crossWindowReader) return
        crossWindowReader = false
        redrawSignal.value = Unit
    }

    internal fun detach() {
        coordinates = null
        recorded = false
        invalidate()
    }

}

/**
 * 同一目标的几个玻璃补丁共用本帧的图层顺序、补底和坐标变换。
 * 缓存的是绘制指令里的图层引用，背景更新仍由子层传播。每次绘制都重新检查源和几何。
 */
internal class BackdropSample {
    private class Command {
        var color = Color.Transparent
        var layer: GraphicsLayer? = null
        val matrix = Matrix()
    }

    private val commands = mutableListOf<Command>()
    private var count = 0
    var revision = 0L
        private set

    fun update(backdrop: GlassBackdrop, target: LayoutCoordinates) {
        count = 0
        backdrop.sample(target, null, this)
        if (count < commands.size) {
            commands.subList(count, commands.size).clear()
            invalidate()
        }
    }

    internal fun invalidate() { revision++ }

    internal fun append(color: Color = Color.Transparent, layer: GraphicsLayer? = null, transform: Matrix? = null) {
        if (count == commands.size) commands.add(Command())
        val command = commands[count++]
        if (command.layer === layer && command.color == color &&
            (transform == null || transform.values.contentEquals(command.matrix.values))
        ) return
        command.color = color
        command.layer = layer
        transform?.values?.copyInto(command.matrix.values)
        invalidate()
    }

    fun draw(scope: DrawScope) {
        for (i in commands.indices) {
            val command = commands[i]
            val layer = command.layer
            if (layer == null) scope.fillClip(command.color)
            else scope.withTransform({ transform(command.matrix) }) { drawLayer(layer) }
        }
    }
}

private data class BackdropElement(val backdrop: GlassBackdrop) : ModifierNodeElement<BackdropNode>() {
    override fun create() = BackdropNode(backdrop)

    override fun update(node: BackdropNode) {
        if (node.backdrop === backdrop) return
        val coordinates = node.backdrop.coordinates
        node.backdrop.detachHost()
        node.backdrop.detach()
        node.backdrop = backdrop
        backdrop.coordinates = coordinates
        if (node.isAttached) node.bindHost()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "glassBackdrop"
    }
}

private class BackdropNode(var backdrop: GlassBackdrop) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var stopPreDraw: (() -> Unit)? = null

    fun bindHost() {
        backdrop.attachHost(
            invalidator = { if (isAttached) invalidateDraw() },
            // 仅在出现跨窗口采样者（菜单/弹窗）时才监听每帧绘制，平时零开销。
            enablePreDraw = {
                if (isAttached && stopPreDraw == null) stopPreDraw = observePreDraw { backdrop.invalidate() }
            },
        )
    }

    override fun onAttach() = bindHost()

    override fun onDetach() {
        stopPreDraw?.invoke()
        stopPreDraw = null
        backdrop.detachHost()
        backdrop.detach()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        backdrop.coordinates = coordinates
    }

    override fun ContentDrawScope.draw() = backdrop.recordAndDraw(this)
}

/** [target] 是不是本节点的子孙；同一个节点不算。 */
private fun LayoutCoordinates.encloses(target: LayoutCoordinates): Boolean {
    var parent = target.parentCoordinates
    while (parent != null) {
        if (parent === this) return true
        parent = parent.parentCoordinates
    }
    return false
}

/** 铺满当前裁剪区，不管画布平移到了哪里。 */
internal fun DrawScope.fillClip(color: Color) {
    drawRect(color, Offset(-FarAway, -FarAway), Size(FarAway * 2f, FarAway * 2f))
}

/** 比任何窗口都大，又不至于让浮点丢精度。 */
private const val FarAway = 32_768f

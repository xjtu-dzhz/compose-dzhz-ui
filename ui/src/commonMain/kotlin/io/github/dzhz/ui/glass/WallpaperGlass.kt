package io.github.dzhz.ui.glass

import androidx.compose.ui.util.trace
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.PageWallpaperHost
import io.github.dzhz.ui.background.depthBlur
import io.github.dzhz.ui.background.heroFadeMask
import io.github.dzhz.ui.glass.base.GlassLayer
import io.github.dzhz.ui.glass.base.RuntimeShader
import io.github.dzhz.ui.glass.base.asComposeShader
import io.github.dzhz.ui.glass.base.isRuntimeShaderSupported
import io.github.dzhz.ui.glass.base.movedFrom
import io.github.dzhz.ui.glass.base.sharedShader
import io.github.dzhz.ui.glass.base.toLinearShader
import io.github.dzhz.ui.page.LocalPageTransitionRunning
import io.github.dzhz.ui.page.PageSignal
import io.github.dzhz.ui.surface.frostedCardFinish
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/*
 * 壁纸卡片的玻璃：背景快照 + 每张卡一趟着色器。
 *
 * 每张卡各开一条离屏流水线（采样、折射、高光、投影）的话，滚动时采样位置每帧都变，二十来张卡每帧整套重跑，会一路掉帧。
 *
 * 静态背景（底色 + 壁纸 + 遮罩）按实际像素渲染一次，降采样并模糊后只发布小图。
 * 每张卡直接画一个圆角矩形，折射和高光也在同一趟里算。
 * 不开离屏层、不逐卡模糊、不分配显存；卡片一动只重画它自己那块背景（单独一层，不连带卡面文字重录）。
 */

/** 模糊副本的分辨率（背景像素 × 它）：糊过的图本来没有细节，降采样存，取样时双线性放大。 */
private const val FROST_SCALE = 0.25f

/** 背景画完后等这么久再抓：壁纸淡入、连续重画时只抓最后一次。 */
private const val CAPTURE_SETTLE_MS = 120L

/** 抓完后隔这么久补抓一次（壁纸淡入 180ms，留足余量）。 */
private const val CAPTURE_FOLLOW_UP_MS = 450L

/** 手势可以一直按着，连续进出也不能让已更新的壁纸一直不生效。 */
private const val MAX_CAPTURE_DEFERRAL_MS = 1_500L

/**
 * 壁纸背景的快照与它在页面里的位置。卡片取样的坐标都相对背景层算。
 * 只在 UI 线程读写。
 */
@Stable
class WallpaperGlass {
    /** 背景层的坐标（`onGloballyPositioned` 回填）。 */
    var coordinates: LayoutCoordinates? = null
        set(value) {
            field = value
            // 同一个坐标对象会被重新测量，单独记住上一次的尺寸。裁切已变，不能再贴旧图。
            val size = value?.size ?: IntSize.Zero
            if (size != sourceSize) {
                sourceSize = size
                clear()
            }
        }

    internal var sourceSize by mutableStateOf(IntSize.Zero)
        private set

    /** 模糊快照（按背景层像素对齐，分辨率为 [FROST_SCALE] 倍）。 */
    var frostImage: ImageBitmap? by mutableStateOf(null)
        private set

    /** 着色器里用的模糊图（双线性、边缘夹取）。 */
    var frostShader: Shader? = null
        private set

    val ready: Boolean get() = frostImage != null

    internal val dirty = Channel<Unit>(Channel.CONFLATED)

    /** 背景那一层的录制方式：照常画。单独一份对象，背景层只当采样源、不替内容上屏。 */
    val recordBackground: ContentDrawScope.() -> Unit = { drawContent() }

    /**
     * 背景在绘制阶段重画了：随后抓新快照。挂在采样层的 `onRecorded` 上，不放进 [recordBackground]——
     * 抓快照（`toImageBitmap`）本身会把录制块再执行一遍，放在里面就是抓一次、通知一次、再抓一次，停不下来。
     */
    fun markDirty() {
        dirty.trySend(Unit)
    }

    internal fun publish(frost: ImageBitmap) {
        WallpaperGlassShader.invalidate()
        frostShader = frost.toLinearShader()
        frostImage = frost
    }

    internal fun clear() {
        WallpaperGlassShader.invalidate()
        frostShader = null
        frostImage = null
    }

    /** 卡片本地坐标 → 背景像素的映射（左上角 + 每个本地像素对应几个背景像素），拿不到返回 null。 */
    internal fun mappingOf(card: LayoutCoordinates): GlassMapping? {
        val bg = coordinates?.takeIf { it.isAttached } ?: return null
        return bg.mappingTo(card)
    }
}

private fun LayoutCoordinates.mappingTo(card: LayoutCoordinates): GlassMapping? {
    if (!card.isAttached) return null
    val w = card.size.width.toFloat()
    val h = card.size.height.toFloat()
    if (w <= 0f || h <= 0f) return null
    return runCatching {
        val origin = localPositionOf(card, Offset.Zero)
        val x = (localPositionOf(card, Offset(w, 0f)) - origin) / w
        val y = (localPositionOf(card, Offset(0f, h)) - origin) / h
        if (!origin.isFinite || !x.isFinite || !y.isFinite || abs(x.x * y.y - x.y * y.x) < 1e-6f) return null
        GlassMapping(origin, x, y)
    }.getOrNull()
}

/** 卡片本地 (x, y) 对应背景像素 origin + x × xAxis + y × yAxis，包含按压缩放和让位旋转。 */
internal data class GlassMapping(val origin: Offset, val xAxis: Offset, val yAxis: Offset) {
    fun movedFrom(other: GlassMapping?): Boolean =
        other == null ||
            abs(origin.x - other.origin.x) > 0.25f || abs(origin.y - other.origin.y) > 0.25f ||
            (xAxis - other.xAxis).getDistanceSquared() > 0.0005f * 0.0005f ||
            (yAxis - other.yAxis).getDistanceSquared() > 0.0005f * 0.0005f

    /** 背景相对原点的像素 → 卡片本地。常规滚动只需平移，按压只加缩放。 */
    fun undoAxes(transform: DrawTransform) {
        if (xAxis.y == 0f && yAxis.x == 0f) {
            if (xAxis.x != 1f || yAxis.y != 1f) transform.scale(1f / xAxis.x, 1f / yAxis.y, Offset.Zero)
            return
        }
        val det = xAxis.x * yAxis.y - yAxis.x * xAxis.y
        transform.transform(Matrix().apply {
            this[0, 0] = yAxis.y / det
            this[0, 1] = -xAxis.y / det
            this[1, 0] = -yAxis.x / det
            this[1, 1] = xAxis.x / det
        })
    }
}

/** 柔光卡用：把模糊快照里属于这张卡的那一块画上来（调用方负责裁成圆角）。 */
internal fun DrawScope.drawFrost(image: ImageBitmap, map: GlassMapping) {
    withTransform({
        map.undoAxes(this)
        translate(-map.origin.x, -map.origin.y)
    }) {
        drawImage(
            image,
            dstSize = IntSize((image.width / FROST_SCALE).roundToInt(), (image.height / FROST_SCALE).roundToInt()),
            filterQuality = FilterQuality.Low,
        )
    }
}

/**
 * 盖在整页背景上面、自己还在动的一张图（跟着滚走的头图），下沿淡进背景。压在它上面的卡片同时读两份快照，
 * 透出来的就是屏幕上此刻叠好的样子。下沿的位置按图自己的坐标给，图滚走、被拉大时不用改。
 *
 * [still] 是静止的图的快照；会动的图没有快照，给现糊的那一层 [live]。
 */
@Stable
class GlassFront internal constructor(
    internal val still: WallpaperGlass?,
    internal val live: GlassLayer?,
    /** 从哪开始淡、淡到哪没有，图自己的像素。 */
    internal val fadeStart: Float,
    internal val fadeEnd: Float,
    /** 整张图此刻的不透明度，绘制阶段读。 */
    internal val alpha: () -> Float,
) {
    internal val ready: Boolean get() = still?.ready == true || live != null

    internal fun mappingOf(card: LayoutCoordinates): GlassMapping? {
        still?.takeIf { it.ready }?.let { return it.mappingOf(card) }
        val layer = live?.coordinates?.takeIf { it.isAttached } ?: return null
        return layer.mappingTo(card)
    }

    /** 把属于这张卡的那一块画上来，调用方已经裁好圆角。 */
    internal fun DrawScope.drawFront(map: GlassMapping, card: LayoutCoordinates?) {
        // 图的下沿已经滚过卡片顶上了
        if (map.origin.y + minOf(0f, map.xAxis.y * size.width) + minOf(0f, map.yAxis.y * size.height) >= fadeEnd) return
        val keep = alpha().coerceIn(0f, 1f)
        if (keep <= 0f) return
        val bounds = Rect(Offset.Zero, size)
        drawContext.canvas.saveLayer(bounds, Paint().apply { this.alpha = keep })
        val image = still?.frostImage
        if (image != null) drawFrost(image, map)
        else if (live != null) withTransform({ map.undoAxes(this) }) { with(live) { drawBehind(card) } }
        // 蒙版的渐变也沿背景的竖直方向。卡片转动时，图的等高线在本地坐标里倾斜。
        val normal = Offset(map.xAxis.y, map.yAxis.y)
        val unit = normal / normal.getDistanceSquared()
        drawRect(heroFadeMask(unit * (fadeStart - map.origin.y), unit * (fadeEnd - map.origin.y)), blendMode = BlendMode.DstIn)
        drawContext.canvas.restore()
    }
}

/** 有壁纸细节的页面提供的玻璃（背景上没有可透的细节时为 null）。 */
val LocalWallpaperGlass = staticCompositionLocalOf<WallpaperGlass?> { null }

/**
 * 玻璃的快照源：[backgroundLayer] 是背景那一层的录制（`recordGlass` 的 `onDraw` 用 [WallpaperGlass.recordBackground]）。
 * [enabled] 为 false（背景没有可透的细节）时不抓、清掉旧快照。
 */
@Composable
fun rememberWallpaperGlass(
    backgroundLayer: GraphicsLayer,
    enabled: Boolean,
    frostRadius: Dp,
): WallpaperGlass {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val glass = remember(backgroundLayer, frostRadius, density, direction) { WallpaperGlass() }
    val sourceSize = glass.sourceSize
    val transition = LocalPageTransitionRunning.current
    val frostLayer = rememberGraphicsLayer()
    // 尺寸改变时取消旧的退避和补抓等待，等新尺寸稳定后再抓。
    LaunchedEffect(glass, enabled, sourceSize, transition) {
        if (!enabled) {
            glass.clear()
            return@LaunchedEffect
        }
        if (sourceSize != IntSize.Zero) glass.markDirty()
        // 上一次发布的画面的指纹：抓到的和它一样就不再发布
        var published: Int? = null
        /** 抓一次；画面和上次发布的不一样才发布，返回有没有变。 */
        suspend fun capture(readback: WallpaperReadback): Boolean {
            if (glass.sourceSize != sourceSize || backgroundLayer.isReleased) return false
            val recordedSize = backgroundLayer.size
            val (frost, print) = captureFrost(backgroundLayer, frostLayer, sourceSize, density, direction, frostRadius, readback)
                ?: return false
            // 重复发布相同画面可能令采样层自触发重绘，仍须对整张小图判重。
            if (glass.sourceSize != sourceSize || backgroundLayer.isReleased || backgroundLayer.size != recordedSize) return false
            if (print != null && glass.ready && print == published) return false
            published = print
            trace("compose-dzhz-ui:glass:publish") { glass.publish(frost) }
            return true
        }
        runWallpaperCaptures(glass.dirty, transition, { glass.ready }, ::capture)
    }
    return glass
}

internal data class FrostFrame(val image: ImageBitmap, val fingerprint: Int?)

/** 传给后台的参数不持有可变图层或绘制节点。 */
internal class FrostRequest(
    val source: IntSize,
    val small: IntSize,
    val density: Density,
    val direction: LayoutDirection,
    val blur: Float,
    val readback: WallpaperReadback,
)

internal expect suspend fun FrostRequest.render(background: GraphicsLayer, frost: GraphicsLayer): FrostFrame?

/** 先按原尺寸栅格化，再双线性缩小。直接缩放录制命令会改变渐变、抗锯齿和纹理的采样。 */
internal suspend fun captureFrost(
    background: GraphicsLayer,
    frost: GraphicsLayer,
    sourceSize: IntSize,
    density: Density,
    direction: LayoutDirection,
    radius: Dp,
    readback: WallpaperReadback,
): FrostFrame? {
    if (background.isReleased || frost.isReleased) return null
    val sourcePixels = background.size
    if (sourcePixels.width <= 0 || sourcePixels.height <= 0 ||
        (sourceSize != IntSize.Zero && sourceSize != sourcePixels)
    ) return null
    val small = IntSize(
        max(1, (sourcePixels.width * FROST_SCALE).roundToInt()),
        max(1, (sourcePixels.height * FROST_SCALE).roundToInt()),
    )
    val blur = with(density) { radius.toPx() } * FROST_SCALE
    val request = FrostRequest(sourcePixels, small, Density(density.density, density.fontScale), direction, blur, readback)
    val frame = try {
        request.render(background, frost) ?: return null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return null
    }
    if (background.isReleased || frost.isReleased || background.size != sourcePixels) return null
    return frame.takeIf { it.image.width == small.width && it.image.height == small.height }
}

/** 同一来源的连续抓取复用像素数组。补抓结束就放手，静止的壁纸只保留已发布的图片。 */
internal class WallpaperReadback {
    private var buffer: IntArray? = null
    private var raster: ImageBitmap? = null

    // 同一轮抓取串行使用一张未发布的 ARGB 工作图。最多保留 16 MiB，超大画面仍按原尺寸处理。
    internal fun workingBitmap(size: IntSize): ImageBitmap {
        raster?.takeIf { it.width == size.width && it.height == size.height }?.let { return it }
        raster = null
        return ImageBitmap(size.width, size.height).also {
            if (size.width.toLong() * size.height <= 4L * 1024 * 1024) raster = it
        }
    }

    fun fingerprint(image: ImageBitmap): Int {
        val count = image.width * image.height
        val pixels = buffer?.takeIf { it.size == count } ?: IntArray(count).also { buffer = it }
        image.readPixels(pixels)
        return pixels.contentHashCode()
    }

    suspend fun fingerprintOffMain(image: ImageBitmap): Int? = withContext(Dispatchers.Default) {
        try {
            fingerprint(image)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        raster = null
        buffer = null
    }
}

/** 只推迟已有快照时的整层读回。首次采样和尺寸变化后的重建仍按原时间执行。 */
@OptIn(FlowPreview::class)
internal suspend fun runWallpaperCaptures(
    dirty: Channel<Unit>,
    transition: PageSignal,
    ready: () -> Boolean,
    capture: suspend (WallpaperReadback) -> Boolean,
) {
    // 把原定读回前的最后 120 ms 当作静默窗口。窗口内哪怕只动一下，也从停稳时重新计时。
    suspend fun waitForQuiet() {
        if (!ready()) return delay(CAPTURE_SETTLE_MS)
        withTimeoutOrNull(CAPTURE_SETTLE_MS + MAX_CAPTURE_DEFERRAL_MS) {
            snapshotFlow { transition.value }.debounce(CAPTURE_SETTLE_MS).first { !it }
        }
    }

    // 补抓可以被新的重画通知替代。到原定时间再消费通知，避免重复推迟或提前进入下一轮。
    suspend fun needsFreshCycle(): Boolean = coroutineScope {
        delay(CAPTURE_FOLLOW_UP_MS - CAPTURE_SETTLE_MS)
        val quiet = launch(start = CoroutineStart.UNDISPATCHED) { waitForQuiet() }
        delay(CAPTURE_SETTLE_MS)
        select {
            dirty.onReceive { quiet.cancel(); true }
            quiet.onJoin { false }
        }
    }

    // 连着几轮都没变：背景在被反复重录但画面没动，等稳的时间逐轮加倍（最多 16 倍）。
    var idle = 0
    val readback = WallpaperReadback()
    try {
        for (signal in dirty) {
            delay((CAPTURE_SETTLE_MS shl idle.coerceAtMost(4)) - CAPTURE_SETTLE_MS)
            waitForQuiet()
            dirty.tryReceive() // CONFLATED 只保留一条，下一次采样已经包含这段时间的重画
            var changed = capture(readback)
            // 子图层解码、淡入不会触发外层重录。即使没有新通知也要补抓最后的画面。
            if (needsFreshCycle()) {
                dirty.trySend(Unit)
            } else {
                changed = capture(readback) || changed
                readback.release()
            }
            idle = if (changed) 0 else idle + 1
        }
    } finally {
        readback.release()
    }
}

/** 这台设备能不能跑玻璃着色器（Android 13 起）。 */
val wallpaperGlassSupported: Boolean by lazy { isRuntimeShaderSupported() }

/** 全进程一份：每次画之前设好参数再取快照，录下来的是当时那份，几张卡共用不会串。 */
internal object WallpaperGlassShader {
    private var shader: GlassProgram? = null
    private var failed = false

    val needsProgram: Boolean get() = shader == null && !failed && wallpaperGlassSupported

    /** 换了背景快照，下次全部参数重写一遍。 */
    fun invalidate() { shader?.invalidate() }

    fun obtain(): GlassProgram? {
        if (failed || !wallpaperGlassSupported) return null
        shader?.let { return it }
        // 只领取预编译的程序。记录上次 uniform 的可变 builder 仍由这个 GlassProgram 独占。
        return runCatching { GlassProgram(sharedShader(WallpaperGlassShaderString)) }
            .onFailure { failed = true }
            .getOrNull()
            ?.also { shader = it }
    }
}

/** 记着上次写过的参数，一样就不再写：滚动时每张卡每帧都要画，其实只有位置在变。记在着色器上而不是卡上，因为相邻两次画的多半是不同的卡。 */
internal class GlassProgram(val shader: RuntimeShader) {
    private val names = ArrayList<String>()
    private val last = ArrayList<FloatArray>()
    private var valid = false
    private var keep = false
    private var next = 0

    fun invalidate() { valid = false }

    /** [write] 里每次都按同样的顺序写同样的几个参数。写到一半出错，下次全部重写。 */
    fun bind(write: GlassProgram.() -> Unit) {
        keep = valid
        valid = false
        next = 0
        write()
        valid = true
    }

    fun set(name: String, a: Float) { if (changed(name, a)) shader.setFloatUniform(name, a) }

    fun set(name: String, a: Float, b: Float) { if (changed(name, a, b)) shader.setFloatUniform(name, a, b) }

    fun set(name: String, a: Float, b: Float, c: Float, d: Float) { if (changed(name, a, b, c, d)) shader.setFloatUniform(name, a, b, c, d) }

    private fun changed(name: String, a: Float, b: Float = 0f, c: Float = 0f, d: Float = 0f): Boolean {
        val i = next++
        if (i == names.size) { names += name; last += FloatArray(4) }
        check(names[i] == name) { "参数的先后变了：${names[i]} → $name" }
        val old = last[i]
        if (keep && old[0].toRawBits() == a.toRawBits() && old[1].toRawBits() == b.toRawBits() && old[2].toRawBits() == c.toRawBits() && old[3].toRawBits() == d.toRawBits()) return false
        old[0] = a; old[1] = b; old[2] = c; old[3] = d
        return true
    }
}

/**
 * 液态卡的玻璃面：画在卡片背后单独的一层里（由调用方单独放在卡片内容后面），位置一变只重画这一层。
 * [tint] 是卡面铺的那层白（预乘后在着色器里叠），[rimAlpha] 是轮廓高光的强度。
 */
fun Modifier.liquidGlass(glass: WallpaperGlass, radius: Dp, tint: Color, rimAlpha: Float, front: GlassFront? = null): Modifier =
    liquidGlass(glass, radius, tint, rimAlpha, front, preview = null)

/** 快照到齐时从现糊的背景层逐渐过渡到折射。整板共用一次动效，停稳后卸掉背景层。 */
internal class GlassPreview(val live: GlassLayer, val progress: State<Float>)

internal fun Modifier.liquidGlass(glass: WallpaperGlass, radius: Dp, tint: Color, rimAlpha: Float, front: GlassFront?, preview: GlassPreview?): Modifier =
    this then LiquidGlassElement(glass, radius, tint, rimAlpha, front, preview)

private data class LiquidGlassElement(
    val glass: WallpaperGlass,
    val radius: Dp,
    val tint: Color,
    val rimAlpha: Float,
    val front: GlassFront?,
    val preview: GlassPreview?,
) : ModifierNodeElement<LiquidGlassNode>() {
    override fun create() = LiquidGlassNode(glass, radius, tint, rimAlpha, front, preview)

    override fun update(node: LiquidGlassNode) {
        if (node.glass !== glass) node.mapping = null
        node.glass = glass
        node.preview = preview
        node.radius = radius
        node.tint = tint
        node.rimAlpha = rimAlpha
        if (node.front !== front) { node.front = front; node.frontMapping = null }
        node.invalidateDraw()
    }
}

private class LiquidGlassNode(
    var glass: WallpaperGlass,
    var radius: Dp,
    var tint: Color,
    var rimAlpha: Float,
    var front: GlassFront?,
    var preview: GlassPreview?,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    var mapping: GlassMapping? = null
    var frontMapping: GlassMapping? = null

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val next = glass.mappingOf(coordinates)
        val ahead = front?.mappingOf(coordinates)
        if (next?.movedFrom(mapping) == true || ahead?.movedFrom(frontMapping) == true) {
            mapping = next ?: mapping
            frontMapping = ahead ?: frontMapping
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        // 读快照（状态）：抓到新快照时这一层自动重画（只用模糊快照，不绑定未使用的 clear 着色器）
        val frost = glass.frostImage?.let { glass.frostShader }
        val r = radius.toPx().coerceAtMost(size.minDimension / 2f)
        // 第一次画时位置回调可能还没来（或背景层的坐标晚一步）：现算一次
        val map = mapping ?: glass.mappingOf(requireLayoutCoordinates())?.also { mapping = it }
        val program = if (frost != null) WallpaperGlassShader.obtain() else null
        val before = preview
        val amount = if (frost == null || program == null) 0f else before?.progress?.value ?: 1f
        if (before != null && map != null && amount < 1f) {
            val card = requireLayoutCoordinates()
            val mask = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(r))) }
            clipPath(mask) {
                withTransform({ map.undoAxes(this) }) { with(before.live) { drawBehind(card) } }
                front?.let { layer ->
                    val over = frontMapping ?: layer.mappingOf(card)
                    if (over != null) with(layer) { drawFront(over, card) }
                }
                drawRect(tint)
            }
            if (amount == 0f) {
                drawContent()
                return
            }
        }
        if (frost == null || map == null || program == null) {
            // 快照还没到的那几帧：先铺一层更浓的白，别透出没糊的壁纸
            drawRoundRect(tint.copy(alpha = (tint.alpha * 1.8f).coerceAtMost(0.9f)), cornerRadius = CornerRadius(r))
            drawContent()
            return
        }
        trace("compose-dzhz-ui:draw:liquidGlass") {
            val ahead = front
            val aheadImage = ahead?.still?.let { still -> still.frostImage?.let { still.frostShader } }
            val aheadMap = if (aheadImage == null) null else frontMapping ?: ahead.mappingOf(requireLayoutCoordinates())?.also { frontMapping = it }
            // 图每次都给：换卡就换图。没有压在图上时也得给一张，着色器的输入不能空着
            program.shader.setInputShader("frost", frost)
            program.shader.setInputShader("front", aheadImage ?: frost)
            program.bind {
                set("frontAlpha", if (aheadMap == null) 0f else ahead!!.alpha().coerceIn(0f, 1f))
                set("frontOrigin", aheadMap?.origin?.x ?: 0f, aheadMap?.origin?.y ?: 0f)
                set("frontAxes", aheadMap?.xAxis?.x ?: 1f, aheadMap?.xAxis?.y ?: 0f, aheadMap?.yAxis?.x ?: 0f, aheadMap?.yAxis?.y ?: 1f)
                set("frontFade", ahead?.fadeStart ?: 0f, ahead?.fadeEnd ?: 1f)
                set("size", size.width, size.height)
                set("cornerRadius", r)
                set("origin", map.origin.x, map.origin.y)
                set("axes", map.xAxis.x, map.xAxis.y, map.yAxis.x, map.yAxis.y)
                set("frostScale", FROST_SCALE)
                set("refractionHeight", REFRACTION_HEIGHT.toPx().coerceAtMost(r.coerceAtLeast(1f)))
                set("refractionAmount", -REFRACTION_AMOUNT.toPx())
                set("saturation", GLASS_SATURATION)
                set("dispersion", GLASS_DISPERSION)
                val a = tint.alpha
                set("tint", tint.red * a, tint.green * a, tint.blue * a, a)
                set("rimAlpha", rimAlpha)
                set("rimWidth", RIM_WIDTH.toPx())
            }
            drawRoundRect(ShaderBrush(program.shader.asComposeShader()), cornerRadius = CornerRadius(r), alpha = amount)
        }
        drawContent()
    }
}

/** 折射带宽度与最大位移：backdrop 库卡片示例是 lens(16dp, 32dp)；带宽不超过圆角。 */
private val REFRACTION_HEIGHT = 16.dp
private val REFRACTION_AMOUNT = 32.dp

/** 透出来的背景提多少饱和度（与 backdrop 的 `vibrancy()` 相同）。 */
private const val GLASS_SATURATION = 1.5f

/** 边缘色散：红、蓝两路相对折射位移各偏出的比例。 */
private const val GLASS_DISPERSION = 0.04f

/** 轮廓高光的宽度（库默认 0.5dp 线宽 + 0.25dp 柔边）。 */
private val RIM_WIDTH = 0.75.dp

/** 液态卡的背景模糊：库里卡片示例只糊 0–4dp，背景透得出来折射才看得见。 */
val LiquidGlassBlur = 4.dp

/** 液态卡铺的白：库示例几乎不铺（控制中心 5% 黑、按钮 30% 白），这里只留薄薄一层保字可读。 */
fun liquidGlassFill(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.04f else 0.14f)

/**
 * 玻璃着色器。本地坐标映射见 [GlassMapping]。
 * - 折射带以外：模糊快照；
 * - 折射带里：按圆角矩形法线混入指向中心的方向往里取（边缘把背景扭弯），带轻微色散；
 * - 提饱和度、叠卡面那层白，最后加一道细高光（左上、右下两角最亮）。
 * 参数对照 backdrop 库示例（Kyant0/AndroidLiquidGlass）：轻糊、强折射、细高光、几乎不铺白。
 */
internal const val WallpaperGlassShaderString = """
uniform shader frost;
uniform shader front;
uniform float frontAlpha;
uniform float2 frontOrigin;
uniform float4 frontAxes;
uniform float2 frontFade;
uniform float2 size;
uniform float cornerRadius;
uniform float2 origin;
uniform float4 axes;
uniform float frostScale;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float saturation;
uniform float dispersion;
uniform float4 tint;
uniform float rimAlpha;
uniform float rimWidth;

float sdRoundedRect(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - (halfSize - float2(radius));
    return length(max(q, 0.0)) - radius + min(max(q.x, q.y), 0.0);
}

// 与 backdrop 库（Kyant0/AndroidLiquidGlass）同一写法：圆角区里法线沿圆角连续转向，直边上才是轴向
float2 gradRoundedRect(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - (halfSize - float2(radius));
    if (q.x >= 0.0 || q.y >= 0.0) {
        return sign(p) * normalize(max(q, 0.0));
    }
    float gx = step(q.y, q.x);
    return sign(p) * float2(gx, 1.0 - gx);
}

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

float2 bg(float2 c) {
    return origin + c.x * axes.xy + c.y * axes.zw;
}

// 和 heroFadeMask 的几个停靠点一致
float frontKeep(float y) {
    float t = clamp((y - frontFade.x) / max(frontFade.y - frontFade.x, 1.0), 0.0, 1.0);
    if (t < 0.3) return mix(1.0, 0.82, t / 0.3);
    if (t < 0.65) return mix(0.82, 0.32, (t - 0.3) / 0.35);
    return mix(0.32, 0.0, (t - 0.65) / 0.35);
}

half4 frostAt(float2 c) {
    half4 back = frost.eval(bg(c) * frostScale);
    if (frontAlpha <= 0.0) return back;
    float2 q = frontOrigin + c.x * frontAxes.xy + c.y * frontAxes.zw;
    half4 over = front.eval(q * frostScale) * half(frontAlpha * frontKeep(q.y));
    return over + back * (1.0 - over.a);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float radius = min(cornerRadius, min(halfSize.x, halfSize.y));
    float sd = sdRoundedRect(p, halfSize, radius);
    float inside = max(-sd, 0.0);

    half4 color;
    if (inside >= refractionHeight) {
        color = frostAt(coord);
    } else {
        // backdrop 库 lens(depthEffect = true) 的同一套：法线混入指向中心的方向，边缘往里收得更圆润
        float edge = 1.0 - inside / refractionHeight;
        float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
        float2 n = normalize(gradRoundedRect(p, halfSize, gradRadius) + normalize(p + float2(0.0001)));
        float2 shift = circleMap(edge) * refractionAmount * n;
        float2 rc = coord + shift;
        color = frostAt(rc);
        if (dispersion > 0.0) {
            float2 k = shift * dispersion;
            color = half4(frostAt(rc + k).r, color.g, frostAt(rc - k).b, color.a);
        }
    }

    half luma = dot(color.rgb, half3(0.213, 0.715, 0.072));
    color = half4(clamp(mix(half3(luma), color.rgb, half(saturation)), half3(0.0), half3(color.a)), color.a);
    color = color * half(1.0 - tint.a) + half4(tint);

    // backdrop 库 HighlightStyle.Default(angle = 45°, falloff = 2)：仅在边缘 rimWidth 带内计算高光，
    // 跳过 95%+ 卡片内部像素的法线与点积运算
    if (inside < rimWidth && rimAlpha > 0.0) {
        float2 rn = gradRoundedRect(p, halfSize, min(radius * 1.5, min(halfSize.x, halfSize.y)));
        float facing = dot(rn, float2(0.7071, 0.7071));
        float rim = (1.0 - smoothstep(0.0, rimWidth, inside)) * facing * facing * rimAlpha;
        color.rgb = min(color.rgb + half3(rim) * color.a, half3(color.a));
    }
    return color;
}"""

/**
 * 柔光玻璃的直接画法（不开离屏层）：圆角裁切里贴 [frost]（已糊好的背景，按这张卡此刻的位置取那一块），
 * 再铺 [fill] 与 [softLight]，最后一圈从左上亮到右下淡的细描边。
 *
 * 卡片一动（滚动、拖拽补位）背景那一块就得跟着换：位置变化时只让这一张卡**重画**（不重组、不重排），
 * 画的只是一次贴图加几笔，比给每张卡各开一层离屏便宜得多。
 */
@Composable
fun Modifier.softGlass(
    /** 快照没到时贴的那一层（现糊）。 */
    frost: GlassLayer?,
    radius: Dp,
    fill: Color,
    softLight: Brush,
    dark: Boolean,
    reducedEffects: Boolean = false,
    /** 透不透出底下；false 只画薄色、柔光和细边。没有 [frost]、但确定快照已经在（`WallpaperGlass.ready`）时要自己给 true。 */
    sampled: Boolean = frost != null,
    /** 夹在背景和卡片之间、还在动的那张图。 */
    front: GlassFront? = null,
): Modifier {
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val moved = remember { mutableIntStateOf(0) }
    val lastOffset = remember { arrayOfNulls<Offset>(1) }
    // 有背景快照时贴快照（一次贴图）；还没有时贴糊好的背景层（那一层带模糊效果，每次画都要现糊）
    val glass = LocalWallpaperGlass.current
    val mapping = remember { arrayOfNulls<GlassMapping>(1) }
    val ahead = remember(front) { arrayOfNulls<GlassMapping>(1) }
    val finish = if (reducedEffects) Modifier else Modifier.frostedCardFinish(radius, fill, softLight, dark)
    return this
        .then(
            if (sampled) {
                Modifier.onGloballyPositioned {
                    coords[0] = it
                    val over = front?.mappingOf(it)
                    if (over != null && over.movedFrom(ahead[0])) {
                        ahead[0] = over
                        moved.intValue++
                    }
                    // 只有相对背景真的动了才重画：整页缩放时这里每帧回调，但取的那块背景没变
                    val map = glass?.mappingOf(it)
                    if (map != null) {
                        if (map.movedFrom(mapping[0])) {
                            mapping[0] = map
                            moved.intValue++
                        }
                        return@onGloballyPositioned
                    }
                    val offset = frost?.offsetOf(it) ?: return@onGloballyPositioned
                    val previous = lastOffset[0]
                    if (previous == null || offset.movedFrom(previous)) {
                        lastOffset[0] = offset
                        moved.intValue++
                    }
                }
            } else {
                Modifier
            },
        )
        .drawWithCache {
            val r = radius.toPx().coerceAtMost(size.minDimension / 2f)
            val outline = RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))
            val clip = if (sampled) Path().apply { addRoundRect(outline) } else null
            onDrawBehind {
                // 性能探针：柔光卡面重画
                trace("compose-dzhz-ui:draw:tileSoftGlass") {
                    if (sampled) {
                        moved.intValue // 位置变了就重画这一块
                        val image = glass?.frostImage
                        val map = mapping[0] ?: coords[0]?.let { glass?.mappingOf(it) }?.also { mapping[0] = it }
                        clipPath(requireNotNull(clip)) {
                            if (image != null && map != null) drawFrost(image, map)
                            else if (frost != null) withTransform({ map?.undoAxes(this) }) { with(frost) { drawBehind(coords[0]) } }
                            val over = front?.takeIf { it.ready }?.let { f -> ahead[0] ?: coords[0]?.let(f::mappingOf)?.also { ahead[0] = it } }
                            if (over != null) with(front) { drawFront(over, coords[0]) }
                        }
                    }
                    if (reducedEffects && fill.alpha > 0f) {
                        drawRoundRect(fill, cornerRadius = CornerRadius(r))
                    }
                }
            }
        }
        .then(finish)
}

val WallpaperGlassBlur = 10.dp

/*
 * 卡片玻璃的两条规则，主页和其余页（PageWallpaperHost）共用：主页就是 0 层。
 */

/** 背景糊到这么多 dp 以上，卡片再采一遍也看不出来了。 */
const val BLUR_HIDES_GLASS = 5

/**
 * 背景实际糊到 [blur]dp（用户设的模糊加上层级加的，见 depthBlur）时，卡片上还看不看得出模糊与折射。
 * 看不出（≥ [BLUR_HIDES_GLASS]）就不采样，卡片退成薄色底。
 */
fun wallpaperGlassHasDetail(blur: Int): Boolean =
    blur < BLUR_HIDES_GLASS

/** 卡片玻璃快照糊多少：开了液态折射用薄的 [LiquidGlassBlur]（透得出背景折射才看得见），否则 [WallpaperGlassBlur]。 */
fun cardFrostRadius(refraction: Boolean): Dp = if (refraction) LiquidGlassBlur else WallpaperGlassBlur

fun wallpaperGlassFill(dark: Boolean): Color =
    Color.White.copy(alpha = if (dark) 0.07f else 0.34f)

fun wallpaperGlassRimAlpha(dark: Boolean): Float = if (dark) 0.45f else 0.70f

@Composable
fun rememberWallpaperGlassLight(dark: Boolean): Brush = remember(dark) {
    Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.10f else 0.26f),
        0.55f to Color.Transparent,
    )
}

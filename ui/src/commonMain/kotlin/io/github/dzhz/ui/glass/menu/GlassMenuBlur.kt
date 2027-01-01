// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import io.github.dzhz.ui.glass.base.RuntimeShaderEffect
import io.github.dzhz.ui.glass.live.BackdropSample
import io.github.dzhz.ui.glass.live.GlassBackdrop
import io.github.dzhz.ui.glass.live.GlassShaderCache
import io.github.dzhz.ui.glass.live.clipTo
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import kotlin.math.ceil

@Composable
fun rememberGlassMenuBlur(backdrop: GlassBackdrop, background: Color): GlassMenuBlur =
    rememberGlassKawaseBlur(backdrop, background, GlassMenuBlurRadius)

/** 菜单固定 radius160; 弹窗使用原厂 integer/coui_dialog_blur_radius = 200。 */
private const val GlassMenuBlurRadius = 160

/** 原厂 BackgroundBlurDrawable 的 Fast Kawase 载体, radius 为引擎等级而不是像素。 */
@Composable
internal fun rememberGlassKawaseBlur(backdrop: GlassBackdrop, background: Color, radius: Int): GlassMenuBlur {
    backdrop.RetainWhileComposed()
    val layers = List(menuBlurLayerCount(radius, glassEffectsSupported, glassLayersAreRasterized)) { rememberGraphicsLayer() }
    return remember(backdrop, background, radius, layers) {
        GlassMenuBlur(backdrop, background, radius, layers)
    }
}

internal fun menuBlurLayerCount(radius: Int, shaders: Boolean, rasterized: Boolean): Int = when {
    radius == 0 -> 0
    !shaders -> 1 // 小图直接做一次普通模糊
    rasterized -> 10 // 四倍输入网格单独降采样，再做九遍 Kawase
    else -> 9 // 已按小图网格录制，第一遍直接处理原始输入
}

// 只有真正执行 4:1 降采样的那条路径才录制四倍网格。没有降采样着色器时，
// 下一级按原点直接画上一级，录得过大会把菜单裁成左上角四分之一宽高。
internal fun menuCaptureSize(blurSize: IntSize, downsample: Boolean): IntSize =
    if (downsample) IntSize(blurSize.width * 4, blurSize.height * 4) else blurSize

/** 移植 PJZ110 type2 的 Fast Kawase, radius 使用原厂引擎等级; 每轮保留独立像素网格。 */
class GlassMenuBlur internal constructor(
    private val backdrop: GlassBackdrop,
    private val background: Color,
    private val radius: Int,
    private val layers: List<GraphicsLayer>,
) {
    // 每次建 effect 前重设全部 uniform，全进程共用一份程序（见 GlassShaderCache）
    private val downsampleShader by lazy { GlassShaderCache.get(MenuDownsampleShader) }
    private val blurShader by lazy { GlassShaderCache.get(MenuKawaseShader) }
    private val downsample = layers.size == 10
    private var firstSize = IntSize.Zero
    private var recordedBlurSize = IntSize.Zero
    private var recordedDensity: Density? = null
    private var recordedLayoutDirection: LayoutDirection? = null
    private val sample = BackdropSample()
    private var recordedRevision = -1L
    private var recordedMenuSize = Size.Unspecified
    private var recordedScale = Float.NaN
    private var recordedTranslation = Offset.Unspecified

    init {
        layers.forEach { it.compositingStrategy = CompositingStrategy.Offscreen }
    }

    fun draw(scope: DrawScope, coordinates: LayoutCoordinates) = draw(scope, coordinates, 1f, Offset.Zero)

    /** coordinates 为未动画的锚点；变换与消费者的实际绘制使用同一帧数据。 */
    internal fun draw(scope: DrawScope, coordinates: LayoutCoordinates, sampleScale: Float, translation: Offset) {
        fun drawSource(target: DrawScope) {
            target.withTransform({
                scale(1f / sampleScale, 1f / sampleScale, Offset.Zero)
                translate(-translation.x, -translation.y)
            }) { sample.draw(this) }
        }
        val menuSize = scope.size
        if (!coordinates.isAttached || menuSize.width <= 0f || menuSize.height <= 0f) return
        sample.update(backdrop, coordinates)
        if (radius == 0) {
            scope.drawRect(background)
            drawSource(scope)
            return
        }
        val origin = coordinates.localToScreen(Offset.Zero)
        val right = coordinates.localToScreen(Offset(menuSize.width, 0f))
        val bottom = coordinates.localToScreen(Offset(0f, menuSize.height))
        val deviceWidth = (right - origin).getDistance() * sampleScale
        val deviceHeight = (bottom - origin).getDistance() * sampleScale
        if (!deviceWidth.isFinite() || !deviceHeight.isFinite() || deviceWidth <= 0f || deviceHeight <= 0f) {
            scope.drawRect(background)
            return
        }

        // native 以设备像素决定网格, 而不是 dp 或未变形的菜单尺寸。
        val blocksX = ceil(deviceWidth / 16f).toInt().coerceAtLeast(1)
        val blocksY = ceil(deviceHeight / 16f).toInt().coerceAtLeast(1)
        val blurSize = IntSize(blocksX * 2, blocksY * 2)
        // 图层不先画成图的端，缩小用的着色器会取到输入外面去：直接按小图录，后面九轮已经足够糊
        val captureSize = menuCaptureSize(blurSize, downsample)
        updateEffects(captureSize, blurSize)

        val density = recordedDensity
        val geometryChanged = recordedBlurSize != blurSize || density == null || density.density != scope.density ||
            density.fontScale != scope.fontScale || recordedLayoutDirection != scope.layoutDirection
        if (geometryChanged || recordedRevision != sample.revision || recordedMenuSize != menuSize ||
            recordedScale != sampleScale || recordedTranslation != translation
        ) {
            val recordingDensity = Density(scope.density, scope.fontScale)
            layers[0].clipTo(captureSize)
            layers[0].record(recordingDensity, scope.layoutDirection, captureSize) {
                // 补底也进入采样链, 不能在材质混色之后再补不透明背景。
                drawRect(background)
                withTransform({
                    scale(captureSize.width / menuSize.width, captureSize.height / menuSize.height, Offset.Zero)
                }) {
                    drawSource(this)
                }
            }
            recordedRevision = sample.revision
            recordedMenuSize = menuSize
            recordedScale = sampleScale
            recordedTranslation = translation
            if (geometryChanged) recordBlurPasses(recordingDensity, scope.layoutDirection, blurSize)
        }
        scope.withTransform({
            // native 使用输入区域与实际中间图尺寸的比值, 不是固定乘八。
            scale(menuSize.width / blurSize.width, menuSize.height / blurSize.height, Offset.Zero)
        }) {
            drawLayer(layers.last())
        }
    }

    private fun recordBlurPasses(recordingDensity: Density, direction: LayoutDirection, size: IntSize) {
        // 固定指令只引用前驱层; RenderNode 继续跟踪动态内容, GraphicsLayer 负责恢复被回收的指令。
        // 保存 Density 值, 不让恢复回调持有不断重定向的 DrawScope。
        for (index in 1..layers.lastIndex) {
            val previous = layers[index - 1]
            layers[index].clipTo(size)
            layers[index].record(recordingDensity, direction, size) {
                drawLayer(previous)
            }
        }
        recordedBlurSize = size
        recordedDensity = recordingDensity
        recordedLayoutDirection = direction
    }

    private fun updateEffects(captureSize: IntSize, blurSize: IntSize) {
        if (firstSize == captureSize) return
        firstSize = captureSize
        if (layers.size == 1) {
            val sigma = (radius / 160f) * 4f
            layers[0].renderEffect = BlurEffect(sigma, sigma, TileMode.Clamp)
            return
        }
        if (downsample) {
            downsampleShader.setFloatUniform("inputSize", captureSize.width.toFloat(), captureSize.height.toFloat())
            layers[0].renderEffect = RuntimeShaderEffect(downsampleShader, "child")
        }
        val shader = blurShader
        repeat(9) { index ->
            shader.setFloatUniform("inputSize", blurSize.width.toFloat(), blurSize.height.toFloat())
            // fastKawase 的 radius 分支先减十, p=10, 再执行 i=1..9; 160 对应原菜单取样。
            shader.setFloatUniform("in_blurOffset", (index + 1) * ((radius - 10f) / (9f * 10f)) / 8f)
            layers[index + if (downsample) 1 else 0].renderEffect = RuntimeShaderEffect(shader, "child")
        }
    }
}

// librenderengineextimpl.so: 0x2fd60; sampleChild 承接原 child shader 的 0.25 局部矩阵与 Clamp。
private const val MenuDownsampleShader = """
    uniform shader child;
    uniform float2 inputSize;
    half offset = 0.25;

    half4 sampleChild(float2 xy) {
        return child.eval(clamp(xy * 4.0, float2(0.5), inputSize - 0.5));
    }

    half4 main(float2 xy) {
        half4 c = sampleChild(xy + float2(+offset, +offset));
             c += sampleChild(xy + float2(+offset, -offset));
             c += sampleChild(xy + float2(-offset, -offset));
             c += sampleChild(xy + float2(-offset, +offset));
        return half4(c.rgb * 0.25, 1.0);
    }
"""

// librenderengineextimpl.so: 0x33f4a; 只增加逻辑图像边界 Clamp, 不采样 RenderNode 的对齐余量。
private const val MenuKawaseShader = """
    uniform shader child;
    uniform float2 inputSize;
    uniform float in_blurOffset;

    half4 sampleChild(float2 xy) {
        return child.eval(clamp(xy, float2(0.5), inputSize - 0.5));
    }

    half4 main(float2 xy) {
        half4 c = sampleChild(xy);
        c += sampleChild(xy + float2(+in_blurOffset, +in_blurOffset));
        c += sampleChild(xy + float2(+in_blurOffset, -in_blurOffset));
        c += sampleChild(xy + float2(-in_blurOffset, -in_blurOffset));
        c += sampleChild(xy + float2(-in_blurOffset, +in_blurOffset));
        return half4(c.rgb * 0.2, 1.0);
    }
"""

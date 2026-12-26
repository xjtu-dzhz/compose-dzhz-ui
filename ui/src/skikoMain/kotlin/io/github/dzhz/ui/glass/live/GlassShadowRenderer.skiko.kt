// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.dzhz.ui.glass.base.blur
import kotlin.math.max
import kotlin.math.min

internal actual fun GlassShadowRenderer(surfaceCount: Int): GlassShadowRenderer = BlurShadowRenderer(surfaceCount)

/**
 * 位置、大小和模糊用 Skia 算投影的那组公式，边缘用高斯模糊。
 *
 * 没有直接调 Skia 的 `ShadowUtils.drawShadow`：它的光源按画布的设备坐标算，玻璃件进了离屏层
 * （转场、淡出、菜单变形）坐标原点就变了，投影会跟着偏出去一截。这里光源始终相对主体。
 */
private class BlurShadowRenderer(surfaceCount: Int) : GlassShadowRenderer {
    private val ambient = Paint()
    private val spot = Paint()
    private val holes = arrayOfNulls<Hole>(surfaceCount)

    override fun draw(canvas: Canvas, slot: Int, width: Float, height: Float, sx: Float, sy: Float,
        windowX: Float, windowY: Float, alpha: Float, color: Int, elevation: Float,
        lightY: Float, lightZ: Float, lightRadius: Float, outline: GlassShadowOutline,
        radius: Float, clipping: Boolean) {
        if (!glassEffectsSupported) return
        if (alpha <= 0f || width <= 0f || height <= 0f || sx <= 0f || sy <= 0f || elevation <= 0f) return
        val shadow = Color(color)
        val corner = radius.coerceIn(0f, min(width, height) * 0.5f)
        canvas.save()
        if (clipping) {
            val size = Size(width, height)
            val hole = holes[slot]?.takeIf { it.size == size && it.outline == outline && it.corner == corner }
                ?: Hole(size, outline, corner, holePath(size, outline, corner)).also { holes[slot] = it }
            // 轮廓按没缩放的尺寸缓存，按压、形变时每帧只换缩放
            canvas.scale(sx, sy)
            canvas.clipPath(hole.path, ClipOp.Difference)
            canvas.scale(1f / sx, 1f / sy)
        }

        // 环境光：贴着主体一圈，往外扩一点
        val spread = min(elevation * 0.5f, 150f)
        val softness = 0.5f * spread * (1f + elevation / 128f)
        val outset = max(spread - softness, 0f) * 0.25f
        ambient.color = shadow.copy(alpha = shadow.alpha * alpha * 9f / 255f)
        ambient.blur(sigma(softness))
        caster(canvas, outline, -outset, -outset, width * sx + outset, height * sy + outset,
            corner * sx + outset, corner * sy + outset, ambient)

        // 点光源：在主体上方 lightY 处，照出来的影子按高度放大、往反方向挪
        val ratio = (elevation / (lightZ - elevation)).coerceIn(0f, 0.95f)
        val scale = (lightZ / (lightZ - elevation)).coerceIn(1f, 1.95f)
        val left = -ratio * sx * width * 0.5f
        val top = -ratio * sy * lightY
        spot.color = shadow.copy(alpha = shadow.alpha * alpha)
        spot.blur(sigma(lightRadius * ratio))
        caster(canvas, outline, left, top, left + width * sx * scale, top + height * sy * scale,
            corner * sx * scale, corner * sy * scale, spot)
        canvas.restore()
    }

    private fun caster(canvas: Canvas, outline: GlassShadowOutline, left: Float, top: Float, right: Float, bottom: Float,
        radiusX: Float, radiusY: Float, paint: Paint) {
        if (outline == GlassShadowOutline.Oval) canvas.drawOval(left, top, right, bottom, paint)
        else canvas.drawRoundRect(left, top, right, bottom, radiusX, radiusY, paint)
    }

    /** 模糊半径换成标准差，换算同 Skia。 */
    private fun sigma(blur: Float): Float = if (blur > 0f) blur * 0.57735f + 0.5f else 0f

    private fun holePath(size: Size, outline: GlassShadowOutline, corner: Float): Path = when (outline) {
        GlassShadowOutline.Oval -> Path().apply { addOval(Rect(Offset.Zero, size)) }
        GlassShadowOutline.RoundRect -> Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(corner))) }
        GlassShadowOutline.SmoothCapsule -> (GlassCapsuleShape.createOutline(size, LayoutDirection.Ltr, Density(1f)) as Outline.Generic).path
    }

    private class Hole(val size: Size, val outline: GlassShadowOutline, val corner: Float, val path: Path)
}

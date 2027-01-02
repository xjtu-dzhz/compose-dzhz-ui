package io.github.dzhz.ui.glass.base

import kotlin.math.ceil
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.impl.use

internal data class IntRegion(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val isEmpty: Boolean get() = width <= 0 || height <= 0
    val area: Long get() = width.toLong() * height.toLong()

    fun toRect(): Rect = Rect.makeLTRB(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
}

internal data class BlurCacheKey(
    val width: Int,
    val height: Int,
    val contentVersion: Long,
    val sigma: Float,
    val scale: Float,
    val originX: Float,
    val originY: Float,
)

internal data class BlurReusePlan(
    val canReuse: Boolean,
    val copySrc: IntRegion?,
    val copyDst: IntRegion?,
    /** 互不相交的待重算条带（绝不使用单次差集裁剪，避免 Skia 按外包围盒整图重算）。 */
    val dirtyStrips: List<IntRegion>,
    val reason: String,
)

/** 固定高斯核纯整数平移的条带复用规划器（任一输入不满足则回退整图）。 */
internal fun planIncrementalBlur(
    previous: BlurCacheKey?,
    current: BlurCacheKey,
    haloMargin: Int = ceil(current.sigma * 3f).toInt() + 1,
): BlurReusePlan {
    val full = IntRegion(0, 0, current.width, current.height)
    fun fullRedraw(reason: String) = BlurReusePlan(false, null, null, if (full.isEmpty) emptyList() else listOf(full), reason)

    if (full.isEmpty || !current.sigma.isFinite() || current.sigma <= 0f || !current.scale.isFinite() || current.scale <= 0f) {
        return fullRedraw("invalid")
    }
    if (previous == null) return fullRedraw("cold")
    if (previous.width != current.width || previous.height != current.height) return fullRedraw("size")
    if (previous.contentVersion != current.contentVersion) return fullRedraw("content")
    if (previous.sigma != current.sigma) return fullRedraw("sigma")
    if (previous.scale != current.scale) return fullRedraw("scale")

    val rawDx = current.originX - previous.originX
    val rawDy = current.originY - previous.originY
    if (!rawDx.isFinite() || !rawDy.isFinite()) return fullRedraw("origin")
    val dx = rawDx.toInt()
    val dy = rawDy.toInt()
    if (dx.toFloat() != rawDx || dy.toFloat() != rawDy) return fullRedraw("subpixel")
    if (dx == 0 && dy == 0) {
        return BlurReusePlan(true, full, full, emptyList(), "same-origin")
    }

    val halo = haloMargin.coerceAtLeast(0)
    val safeOldLeft = if (dx != 0) halo else 0
    val safeOldRight = if (dx != 0) current.width - halo else current.width
    val safeOldTop = if (dy != 0) halo else 0
    val safeOldBottom = if (dy != 0) current.height - halo else current.height

    val dstLeft = maxOf(safeOldLeft - dx, safeOldLeft)
    val dstRight = minOf(safeOldRight - dx, safeOldRight)
    val dstTop = maxOf(safeOldTop - dy, safeOldTop)
    val dstBottom = minOf(safeOldBottom - dy, safeOldBottom)
    val dst = IntRegion(dstLeft, dstTop, dstRight, dstBottom)
    if (dst.isEmpty) return fullRedraw("disjoint")

    val src = IntRegion(dstLeft + dx, dstTop + dy, dstRight + dx, dstBottom + dy)
    val strips = decomposeOutside(full, dst)
    return BlurReusePlan(true, src, dst, strips, "strip-reuse")
}

internal fun decomposeOutside(outer: IntRegion, inner: IntRegion): List<IntRegion> {
    if (inner.isEmpty) return if (outer.isEmpty) emptyList() else listOf(outer)
    val strips = ArrayList<IntRegion>(4)
    if (inner.top > outer.top) strips.add(IntRegion(outer.left, outer.top, outer.right, inner.top))
    if (inner.bottom < outer.bottom) strips.add(IntRegion(outer.left, inner.bottom, outer.right, outer.bottom))
    if (inner.left > outer.left) strips.add(IntRegion(outer.left, inner.top, inner.left, inner.bottom))
    if (inner.right < outer.right) strips.add(IntRegion(inner.right, inner.top, outer.right, inner.bottom))
    return strips
}

/**
 * 双缓冲 Skia 固定核平移复用原型（默认关闭，仅用于离线零差验证与显式实验）。
 * 每条脏带单独裁剪并用源图留边范围构建 blur 层，确保与整图重绘逐字节一致。
 */
internal class IncrementalBlurExecutor {
    private var previousKey: BlurCacheKey? = null
    private var previousBitmap: Bitmap? = null

    var reusedFrames: Int = 0
        private set
    var fullFrames: Int = 0
        private set
    var totalCopiedPixels: Long = 0L
        private set
    var lastPlan: BlurReusePlan? = null
        private set

    fun reset() {
        previousKey = null
        previousBitmap?.close()
        previousBitmap = null
    }

    fun render(
        source: Bitmap,
        key: BlurCacheKey,
        haloMargin: Int = ceil(key.sigma * 3f).toInt() + 1,
    ): Bitmap {
        val plan = planIncrementalBlur(previousKey, key, haloMargin)
        lastPlan = plan
        val out = Bitmap()
        check(out.allocN32Pixels(key.width, key.height, true))
        val prev = previousBitmap
        ImageFilter.makeBlur(key.sigma, key.sigma, FilterTileMode.CLAMP).use { blur ->
            Image.makeFromBitmap(source).use { image ->
                Canvas(out).use { canvas ->
                    canvas.clear(0)
                    if (plan.canReuse && prev != null && plan.copySrc != null && plan.copyDst != null) {
                        reusedFrames++
                        totalCopiedPixels += plan.copyDst.area
                        Image.makeFromBitmap(prev).use { prevImg ->
                            canvas.drawImageRect(prevImg, plan.copySrc.toRect(), plan.copyDst.toRect())
                        }
                    } else {
                        fullFrames++
                    }
                    Paint().use { paint ->
                        paint.imageFilter = blur
                        for (strip in plan.dirtyStrips) {
                            canvas.save()
                            try {
                                val clip = strip.toRect()
                                canvas.clipRect(clip, false)
                                val layerBounds = Rect.makeLTRB(
                                    (strip.left - haloMargin).coerceAtLeast(0).toFloat(),
                                    (strip.top - haloMargin).coerceAtLeast(0).toFloat(),
                                    (strip.right + haloMargin).coerceAtMost(key.width).toFloat(),
                                    (strip.bottom + haloMargin).coerceAtMost(key.height).toFloat(),
                                )
                                canvas.saveLayer(layerBounds, paint)
                                try {
                                    canvas.drawImage(image, 0f, 0f)
                                } finally {
                                    canvas.restore()
                                }
                            } finally {
                                canvas.restore()
                            }
                        }
                    }
                }
            }
        }
        previousBitmap?.close()
        previousBitmap = out
        previousKey = key
        return out
    }
}

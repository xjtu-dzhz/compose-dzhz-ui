package io.github.dzhz.ui.glass.base

import kotlin.math.ceil

/**
 * 声明式遮挡信息：只有图层所有者显式保证不透明、已就绪且无折射/镂空/阴影依赖时才允许剔除。
 */
internal data class OcclusionSpec(
    val rect: IntRegion,
    val cornerRadiusPx: Float,
    val isOpaque: Boolean,
    val isReady: Boolean,
    val alpha: Float,
    val hasLiveGlassOrRefraction: Boolean = false,
    val hasHollowRegions: Boolean = false,
    val hasShadowDependency: Boolean = false,
)

internal data class OcclusionResult(
    val culled: Boolean,
    val safeInner: IntRegion?,
    /** 互不相交的可见底页条带；回退时仅包含完整 bounds。 */
    val visibleStrips: List<IntRegion>,
    val reason: String,
)

/**
 * 计算安全的底页可见条带。保留完整圆角内缩与卷积留边，任一安全条件不满足即回退整图绘制。
 */
internal fun computeVisibleStrips(
    bounds: IntRegion,
    spec: OcclusionSpec?,
    haloPx: Int,
): OcclusionResult {
    fun fallback(reason: String) = OcclusionResult(
        culled = false,
        safeInner = null,
        visibleStrips = if (bounds.isEmpty) emptyList() else listOf(bounds),
        reason = reason,
    )
    if (bounds.isEmpty) return fallback("empty-bounds")
    if (spec == null) return fallback("no-occluder")
    if (!spec.isReady) return fallback("not-ready")
    if (!spec.isOpaque || !spec.alpha.isFinite() || spec.alpha < 1f) return fallback("translucent")
    if (spec.hasLiveGlassOrRefraction) return fallback("glass-dependency")
    if (spec.hasHollowRegions) return fallback("hollow")
    if (spec.hasShadowDependency) return fallback("shadow-dependency")
    if (spec.rect.isEmpty) return fallback("empty-occluder")

    val safeHalo = haloPx.coerceAtLeast(0)
    val cornerInset = if (spec.cornerRadiusPx.isFinite() && spec.cornerRadiusPx > 0f) {
        ceil(spec.cornerRadiusPx).toInt() + 1
    } else {
        0
    }
    val innerLeft = maxOf(bounds.left, spec.rect.left + cornerInset + safeHalo)
    val innerTop = maxOf(bounds.top, spec.rect.top + cornerInset + safeHalo)
    val innerRight = minOf(bounds.right, spec.rect.right - cornerInset - safeHalo)
    val innerBottom = minOf(bounds.bottom, spec.rect.bottom - cornerInset - safeHalo)
    val inner = IntRegion(innerLeft, innerTop, innerRight, innerBottom)
    if (inner.isEmpty) return fallback("inner-empty")

    return OcclusionResult(
        culled = true,
        safeInner = inner,
        visibleStrips = decomposeOutside(bounds, inner),
        reason = "culled",
    )
}

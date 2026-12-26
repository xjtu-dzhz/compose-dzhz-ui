package io.github.dzhz.ui.skin

import io.github.dzhz.ui.controls.hsvComponents
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.dzhz.ui.theme.contrast
import io.github.dzhz.ui.theme.readableOn

/**
 * 一套主题在某个明暗档下的全部颜色。作者只给主色和背景色，其余由 [deriveSkinTone] 推出来，
 * 承字的几个都保证和底色拉得开（见 [READABLE]）。红色不在这里：出错、删除用固定的红，主题改不了。
 */
@Immutable
data class SkinTone(
    val dark: Boolean,
    /** 作者挑的主色，用在选中块、开关这类整块上色的地方。 */
    val accent: Color,
    val onAccent: Color,
    /** 当字、当按钮底用的主色：主色太浅时压深、太暗时提亮到看得清。 */
    val primary: Color,
    val background: Color,
    val card: Color,
    val ink: Color,
    val summary: Color,
    /** 卡片描边。 */
    val outline: Color,
) {
    /** 卡片画面底色上的小字：各张底色不同，取正文色打薄一点，比 [summary] 稳。 */
    val summaryOnScene: Color get() = ink.copy(alpha = 0.74f)
}

/** 当前主题的颜色；没选主题时为 null，各处用默认的样子。 */
val LocalSkinTone = staticCompositionLocalOf<SkinTone?> { null }

/** 承字颜色和底色的最低对比度，比 WCAG AA 的 4.5 略高，留一点取整的余量。 */
internal const val READABLE = 4.6f

fun deriveSkinTone(accent: Color, background: Color, dark: Boolean): SkinTone {
    val card = if (dark) lerp(background, Color.White, 0.07f) else lerp(background, Color.White, 0.94f)
    val ink = if (dark) lerp(Color.White, accent, 0.12f) else accent.deepen(0.28f)
    return SkinTone(
        dark = dark,
        accent = accent,
        onAccent = readableOn(accent, preferred = if (dark) accent.deepen(0.22f) else ink),
        primary = accent.readable(against = listOf(card, background), dark = dark),
        background = background,
        card = card,
        ink = ink,
        summary = stepUntilReadable(lerp(ink, background, 0.42f), ink, listOf(card, background)),
        outline = if (dark) Color.White.copy(alpha = 0.10f) else lerp(background, accent, 0.34f),
    )
}

/** 色相不变，压到 [value] 这么亮、饱和度提到至少 0.5：直接混黑会发灰发脏。 */
private fun Color.deepen(value: Float): Color {
    val (h, s, _) = hsvComponents()
    return Color.hsv(h, if (s < 0.08f) s else s.coerceAtLeast(0.5f), value)
}

/** 沿着同一个色相压深（浅色）或提亮（深色），直到在 [against] 上都看得清。 */
private fun Color.readable(against: List<Color>, dark: Boolean): Color {
    if (against.all { contrast(this, it) >= READABLE }) return this
    if (dark) return stepUntilReadable(this, Color.White, against)
    val (h, s, v) = hsvComponents()
    val sat = if (s < 0.08f) s else s.coerceAtLeast(0.78f)
    var value = v
    while (value > 0.1f) {
        val c = Color.hsv(h, sat, value)
        if (against.all { contrast(c, it) >= READABLE }) return c
        value -= 0.02f
    }
    return Color.hsv(h, sat, 0.1f)
}

private fun stepUntilReadable(from: Color, toward: Color, against: List<Color>): Color {
    for (i in 0..20) {
        val c = lerp(from, toward, i / 20f)
        if (against.all { contrast(c, it) >= READABLE }) return c
    }
    return toward
}

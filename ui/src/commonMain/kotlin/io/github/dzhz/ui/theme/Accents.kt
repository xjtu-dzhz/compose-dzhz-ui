package io.github.dzhz.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * 一种点缀色，深浅各一份，写成字、画成图标在对应的底上都看得清。哪个功能用哪个色由应用分。
 * 表示成功、出错这类状态的用 [SemanticColors]。
 */
@Immutable
data class Accent(val light: Color, val dark: Color) {
    fun on(dark: Boolean): Color = if (dark) this.dark else light

    val color: Color @Composable get() = on(LocalIsDarkTheme.current)
}

object Accents {
    val Blue = Accent(Color(0xFF2450B2), Color(0xFFA8C3FF))
    val Teal = Accent(Color(0xFF08675F), Color(0xFF71D5C7))
    val Green = Accent(Color(0xFF25653B), Color(0xFF8CD7A4))
    val Purple = Accent(Color(0xFF653E9F), Color(0xFFC7ADFF))
    val Rose = Accent(Color(0xFF913B5D), Color(0xFFFFA9C5))
    val Amber = Accent(Color(0xFF81500C), Color(0xFFF5C77B))
    val Slate = Accent(Color(0xFF465667), Color(0xFFB6C7DA))
    val Cyan = Accent(Color(0xFF086E6A), Color(0xFF5CF5F0))
    val Violet = Accent(Color(0xFF5D4EA8), Color(0xFFA99BE8))
    val all = listOf(Blue, Teal, Green, Purple, Rose, Amber, Slate, Cyan, Violet)
}

/** 一组鲜亮的颜色，给圆点、图标底板、头像、图表这种色块用，深浅色下同一份。写字的用 [Accents]，它们更深，字才看得清。 */
object Brights {
    val Blue = Color(0xFF3D7BF7)
    val Teal = Color(0xFF14B8A6)
    val Green = Color(0xFF43B865)
    val Violet = Color(0xFF8B6CF0)
    val Rose = Color(0xFFF0689A)
    val Amber = Color(0xFFF5A524)
    val Slate = Color(0xFF8494A7)
    val all = listOf(Blue, Teal, Green, Violet, Rose, Amber, Slate)

    /** 按名字挑一个，同一个名字总是同一个颜色。 */
    fun of(name: String): Color {
        // 名字往往只差一两个字，要搅匀了再取，不然总落在那两三个颜色上
        var hash = -0x7ee3623b
        for (c in name) hash = (hash xor c.code) * 16777619
        hash = (hash xor (hash ushr 15)) * -0x7a143589
        return all[((hash xor (hash ushr 13)) and 0x7fffffff) % (all.size - 1)]
    }
}

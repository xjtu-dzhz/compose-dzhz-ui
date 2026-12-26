package io.github.dzhz.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit

/** 六级文字，字号见 [TextSizes]。页面里写 `DzhzTheme.type.body`。 */
object DzhzType {
    /** 次要说明、时间、计数。 */
    val note = style(TextSizes.Note)

    /** 正文里的小字、按钮边上的字。 */
    val small = style(TextSizes.Small)

    /** 正文、列表主文字、按钮。 */
    val body = style(TextSizes.Body)

    /** 区块标题。 */
    val title = style(TextSizes.Title)

    /** 页面大标题。 */
    val large = style(TextSizes.Large)

    /** 一屏里最大的那个数字。 */
    val display = style(TextSizes.Display)

    private fun style(size: TextUnit) = TextStyle(fontFamily = AppFontFamily, fontSize = size)
}

/** 同一级里加粗的。 */
val TextStyle.strong: TextStyle get() = copy(fontWeight = FontWeight.Bold)

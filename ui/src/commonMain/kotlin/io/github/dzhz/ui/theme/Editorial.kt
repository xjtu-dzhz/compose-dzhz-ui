package io.github.dzhz.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 杂志风排版的字号与字距，字体用系统默认。只给大标题、刊头、期号、大号数字用。 */
object Editorial {
    /** 刊头大字，如问候语。 */
    val masthead = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = TextSizes.Large, lineHeight = 32.sp, letterSpacing = 0.5.sp)

    /** 头条：最要紧的那一行、海报的主数字说明。 */
    val headline = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = TextSizes.Title, lineHeight = 27.sp, letterSpacing = 0.3.sp)

    /** 栏目标题，如「01 开始」里的「开始」。 */
    val section = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = TextSizes.Title, lineHeight = 24.sp, letterSpacing = 1.5.sp)

    /** 大号数字，等高数字对齐。 */
    val figure = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = TextSizes.Title, lineHeight = 24.sp, fontFeatureSettings = "lnum")

    /** 期号、栏目序号这类西文小字：大写、拉开字距。 */
    val kicker = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = TextSizes.Note, lineHeight = 14.sp, letterSpacing = 2.sp)

    /** 发丝线：分区靠线和留白，不靠框。 */
    val hairline: Dp = 0.6.dp
}


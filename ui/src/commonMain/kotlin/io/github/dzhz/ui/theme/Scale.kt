package io.github.dzhz.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 圆角一共五档，按「这块东西有多大」选，不写死数字。形状一律用 `ContinuousRoundedShape`，两头全圆的用 `ContinuousCapsule`。
 */
object Corners {
    /** 卡片里再套的一块、小图、行的按压底。 */
    val Block = 12.dp

    /** 菜单、输入框、可以点选的一格。 */
    val Menu = 18.dp

    /** 卡片。 */
    val Card = 26.dp

    /** 对话框。 */
    val Dialog = 36.dp

    /** 底部面板的上沿。 */
    val Sheet = 38.dp

    /** 套在里面的圆角：两条弧同心，里外才平行。 */
    fun inside(outer: Dp, gap: Dp): Dp = (outer - gap).coerceAtLeast(0.dp)
}

/** 字号一共六级。 */
object TextSizes {
    /** 次要说明、时间、计数。 */
    val Note = 12.sp

    /** 正文里的小字、按钮边上的字。 */
    val Small = 14.sp

    /** 正文、列表主文字、按钮。 */
    val Body = 16.sp

    /** 区块标题。 */
    val Title = 20.sp

    /** 页面大标题。 */
    val Large = 28.sp

    /** 一屏里最大的那个数字。 */
    val Display = 40.sp
}

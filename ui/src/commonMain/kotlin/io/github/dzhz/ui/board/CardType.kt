package io.github.dzhz.ui.board

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 卡片里一行文字占多高。
 *
 * 格子是 dp、文字是 sp：一格见方的边长由屏宽除四得来（手机上 ~76dp），系统字号调到 1.25x 以上，
 * 13sp 的行就要 16.25dp，而明细行高、图标槽一直按固定 dp 排，字就被卡片边缘切掉。
 * 所以凡是「先按文字定高、再按高排内容」的地方都从这儿取高度，不写死 dp。
 */
internal object CardType {

    /** 一行文字的高度：行高 sp × 系统字号倍率（1x 时 13sp 就是 13dp，1.5x 时是 19.5dp）。 */
    fun line(lineHeightSp: Float, fontScale: Float): Dp = (lineHeightSp * fontScale).dp

    /** 一行明细的高度：文字行高加固定留白，随字号一起长。 */
    fun row(lineHeightSp: Float, paddingDp: Float, fontScale: Float): Dp =
        line(lineHeightSp, fontScale) + paddingDp.dp
}

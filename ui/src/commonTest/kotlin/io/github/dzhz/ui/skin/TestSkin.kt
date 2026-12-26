package io.github.dzhz.ui.skin

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Orange = Color(0xFFF3A85C)
private val Block = SkinArt(Rect(0f, 0f, 40f, 40f), listOf(SkinShape("M4 40 L20 4 L36 40 Z", fill = Orange)))

/** 测试用的一套主题：每种小图都是一个橙色三角，只看控件有没有跟着换。 */
internal val TestSkin = AppSkin(
    id = "test",
    name = "测试",
    light = SkinSeed(Orange, Color(0xFFFBF4EA)),
    dark = SkinSeed(Orange, Color(0xFF1C1713)),
    wallpaper = SkinWallpaper(sky = listOf(Color(0xFFFBF4EA), Color(0xFFF6EBDD)), skyDark = listOf(Color(0xFF1C1713), Color(0xFF241D18))),
    card = SkinCard(outlineWidth = 1.dp, chipRadius = 10.dp),
    perch = SkinArt(Rect(0f, 0f, 60f, 14f), listOf(SkinShape("M4 14 L12 0 L20 14 Z M40 14 L48 0 L56 14 Z", fill = Orange))),
    loader = SkinLoader(Block, Block, Offset(20f, 20f), 16f, 10f),
    empty = Block,
    error = Block,
    closed = Block,
    progressTip = Block,
    switchThumb = SkinThumb(Block, Block),
)

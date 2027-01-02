package io.github.dzhz.ui.board

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.effect.PrivateContent
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.theme.contrast
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.CompactTypography
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.Editorial

/**
 * 整张壁纸的遮罩照顾不到恰好压在字下的小块亮斑或暗斑。只在正文背后给已合成的玻璃、
 * 着色和水印逐通道限亮（浅色字）或提亮（深色字），卡片其余位置不改，也不用逐帧读回壁纸。
 * 四周逐圈减弱，看不出是垫了一块。
 *
 * @param atLeast 至少要有的对比度
 * @param lineHeight 一行多高：上下只在首行顶上、末行底下的空白里减弱，多行时不能按整段的高度算
 */
@Composable
private fun Modifier.cardTextBacking(ink: Color, atLeast: Float = 4.5f, lineHeight: TextUnit = 15.sp): Modifier {
    if (LocalWallpaperGlass.current == null || LocalSkinTone.current != null || ink.alpha == 0f) return this
    return then(remember(ink, atLeast, lineHeight) {
        fun ratio(gray: Int): Float {
            val backing = Color(gray, gray, gray)
            return contrast(ink.compositeOver(backing), backing)
        }
        val onBlack = ratio(0)
        val onWhite = ratio(255)
        val mode: BlendMode
        val gray: Int
        if (maxOf(onBlack, onWhite) < atLeast) {
            // 半透明字的最佳底色可能在黑白之间。两端都不够时直接铺对比最高的灰，
            // 只限亮或提亮仍可能透出对比更差的底色。
            mode = BlendMode.SrcOver
            gray = (0..255).maxBy { ratio(it) }
        } else {
            val lightInk = onBlack > onWhite
            mode = if (lightInk) BlendMode.Darken else BlendMode.Lighten
            var safe = if (lightInk) 0 else 255
            var other = 255 - safe
            repeat(8) {
                val mid = (safe + other) / 2
                if (ratio(mid) >= atLeast) safe = mid else other = mid
            }
            gray = safe
        }
        val limit = Color(gray, gray, gray)
        // 限亮时越往外越接近白，提亮时越接近黑，到最外一圈就什么都不改。限亮和提亮叠着画只取最强的那一圈，不会越叠越重
        val fade = if (mode == BlendMode.SrcOver) listOf(limit)
            else (if (lineHeight.value > 20f) 6 else 3).let { rings ->
                List(rings) { lerp(limit, if (mode == BlendMode.Darken) Color.White else Color.Black, it / rings.toFloat()) }
            }
        Modifier.drawBehind {
            // 不出自己这一段：再往外会盖到已经画好的上一行字。只有一圈时没有减弱，垫满整段
            val blank = if (fade.size == 1) 0f else lineHeight.toPx() * 0.16f
            for (i in fade.indices.reversed()) {
                val side = (if (fade.size == 1) 3f else 1f + i * 5f / (fade.size - 1)).dp.toPx()
                val inset = blank * (1f - i / fade.size.toFloat())
                drawRoundRect(fade[i], Offset(-side, inset), Size(size.width + 2 * side, size.height - 2 * inset),
                    CornerRadius(4.dp.toPx()), blendMode = mode)
            }
        }
    })
}

/** 各形态排版共用的输入：状态文案、明细、配色（由 [BoardCard] 按当前卡面算好）。 */
internal class TileFaceInput(
    val stat: String?,
    val lines: List<CardLine>,
    val onLine: ((String) -> Unit)?,
    /** 状态够短、当大字数据排；否则是一句话。 */
    val figure: Boolean,
    val statColor: Color,
    val ink: Color,
    val muted: Color,
    val iconColor: Color,
    /** [stat] 要不要遮，和它成对：淡出的旧层用的也是这里的新 [stat]，不能去看那一层自己的 [CardFace.statVeil]。 */
    val statVeil: CardVeil? = null,
    /** 字要不要给角上的双层图标让开。主题自己画的图标和画面不用。 */
    val makesRoomForMark: Boolean = false,
) {
    /** 大号的彩色数字不必像小字那样垫足：又大又粗，3:1 就认得清，垫得越少越看不出来。[size] 是缩小以后实际的字号。 */
    fun statContrast(size: TextUnit): Float = if (figure && size.value >= 19f && statColor != ink && statColor.alpha == 1f) 3f else 4.5f
}

// 宽卡数字先按常规字号试排，不够宽时才用小号。只复用样式，宽度仍按当前字体和屏幕测量。
private object WideFigures {
    val regular = Editorial.figure.copy(fontSize = 19.sp, lineHeight = 23.sp)
    val smaller by lazy { listOf(17, 15, 14).map { regular.copy(fontSize = it.sp) } }
}

/** 按形态分派到各档排版。[face] 是淡入淡出里这一层自己的卡面，[w] 是落定的格宽。 */
@Composable
internal fun TileFaceInput.FaceOfShape(shape: CardShape, face: CardFace, w: Float) {
    when (shape) {
        CardShape.Icon -> IconFace(face)
        CardShape.Wide -> WideFace(face)
        CardShape.Tall -> TallFace(face)
        CardShape.Large -> LargeFace(face)
        CardShape.WideXL -> WideXLFace(face)
        CardShape.Panorama -> PanoramaFace(face)
        CardShape.Tower -> TowerFace(face)
        CardShape.Board -> BoardFace(face, w)
    }
}

/** 横向的卡片右边给角上的图标留出它那么宽，宽度按整张卡的大小算，和画图标的一致。 */
private fun Modifier.roomForMark(makesRoom: Boolean): Modifier = if (!makesRoom) this else layout { measurable, constraints ->
    val mark = cardMarkSize(constraints.maxWidth.toDp(), constraints.maxHeight.toDp()).roundToPx()
    val placeable = measurable.measure(Constraints.fixed((constraints.maxWidth - mark).coerceAtLeast(0), constraints.maxHeight))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
}

/** 1×1：左上角名称，图标在右下角；系统字号 1.5x 时最多两行不裁切。 */
@Composable
private fun TileFaceInput.IconFace(face: CardFace) {
    Box(
        Modifier.fillMaxSize().padding(horizontal = 9.dp, vertical = 9.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        Text(
            face.title,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            modifier = Modifier.cardTextBacking(ink),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 横条（2×1 起）：主题色名称 + 主要数据 + 一行说明。系统字号放大后按重要程度从上往下留。 */
@Composable
private fun TileFaceInput.WideFace(face: CardFace) {
    BoxWithConstraints(
        Modifier.fillMaxSize().roomForMark(makesRoomForMark).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val labelHeight = CardType.line(13f, fontScale)
        val detailHeight = with(LocalDensity.current) { CompactTypography.lineHeight.toDp() }
        val hasStat = !face.stat.isNullOrBlank()
        val statText = face.stat?.takeIf { hasStat } ?: lines.firstOrNull()?.text ?: face.heroText
        // 右边让给图标或主题的画面，宽度不够时先缩一两号，还放不下才退回正文
        // 标题、长句和明细肯定按正文排，不必先按大字把同一句再排一遍。
        val fit = if (figure) {
            val measurer = rememberTextMeasurer()
            val widthLimit = with(LocalDensity.current) { (maxWidth - 4.dp).toPx() }
            val text = AnnotatedString(statText)
            fun fits(style: TextStyle) = measurer.measure(text, style, maxLines = 1).size.width <= widthLimit
            when {
                fits(WideFigures.regular) -> WideFigures.regular
                face.scene != null || makesRoomForMark -> WideFigures.smaller.firstOrNull { fits(it) }
                else -> null
            }
        } else null
        val useFigure = fit != null
        val statHeight = CardType.line(if (useFigure) 23f else 16f, fontScale)
        val wideDetail = face.statDetail?.takeIf { it.isNotBlank() } ?: lines.firstOrNull()?.text
        val showDetail = (useFigure || face.isTitled) && wideDetail != null &&
            labelHeight + statHeight + detailHeight + 3.dp <= maxHeight
        val showLabel = labelHeight + statHeight + 3.dp +
            (if (showDetail) detailHeight else 0.dp) <= maxHeight
        val sentenceLines = if (!face.isTitled && labelHeight + 3.dp + statHeight * 2f <= maxHeight) 2 else 1
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
        ) {
            if (showLabel) {
                Text(
                    face.labelText,
                    fontSize = CompactTypography.fontSize,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = iconColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
            }
            Veiled(if (hasStat) face.statVeil else lines.firstOrNull()?.veil, statColor) {
                Text(
                    statText,
                    style = fit ?: DzhzTheme.type.small.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = statColor,
                    modifier = Modifier.cardTextBacking(statColor, fit?.let { statContrast(it.fontSize) } ?: 4.5f, fit?.lineHeight ?: 16.sp),
                    maxLines = if (useFigure) 1 else sentenceLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showDetail) {
                CardDetail(
                    face, wideDetail, CompactTypography.fontSize, CompactTypography.lineHeight, muted, maxLines = 1,
                    veil = if (face.statDetail.isNullOrBlank()) lines.firstOrNull()?.veil else face.detailVeil,
                )
            }
        }
    }
}

/** 竖条（1×2 起）：名称用主题色置顶、数据放大，剩下的高度列明细。 */
@Composable
private fun TileFaceInput.TallFace(face: CardFace) {
    if (!figure && (lines.isEmpty() || !lines.fitTall())) {
        CardEntry(face, iconColor, ink, muted, count = lines.size)
    } else {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Text(
                face.title,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = iconColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (stat != null) {
                Spacer(Modifier.height(7.dp))
                Veiled(statVeil, statColor) {
                    Text(
                        stat,
                        style = if (figure) {
                            Editorial.figure.copy(fontSize = 19.sp, lineHeight = 24.sp)
                        } else {
                            DzhzTheme.type.small.copy(fontSize = 12.sp, lineHeight = 16.sp)
                        },
                        color = statColor,
                        modifier = Modifier.cardTextBacking(statColor, statContrast(19.sp), if (figure) 24.sp else 16.sp),
                        maxLines = if (figure) 1 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!face.statDetail.isNullOrBlank()) {
                    CardDetail(face, face.statDetail, 10.5.sp, 14.sp, muted, maxLines = if (figure && lines.isEmpty()) 2 else 1)
                }
            }
            if (lines.isNotEmpty() && lines.fitTall()) {
                Spacer(Modifier.height(6.dp))
                TileLines(lines, ink, muted, onLine, compact = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** 大方块（2×2 起）：名称抬头 + 大字数据 + 明细 */
@Composable
private fun TileFaceInput.LargeFace(face: CardFace) {
    if (stat == null && lines.isEmpty()) {
        CardCentered(face, iconColor, ink, muted, subtitleLines = if (makesRoomForMark) 2 else 3)
    } else {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(LARGE_PADDING)) {
                TileHeader(face, markOnTop = lines.isNotEmpty() && !lines.onlyText())
                if (stat != null) {
                    Spacer(Modifier.height(7.dp))
                    Veiled(statVeil, statColor) {
                        Text(
                            stat,
                            style = if (figure) {
                                Editorial.figure.copy(fontSize = 26.sp, lineHeight = 31.sp)
                            } else {
                                DzhzTheme.type.small.copy(fontSize = 13.sp, lineHeight = 17.sp)
                            },
                            color = statColor,
                            modifier = Modifier.cardTextBacking(statColor, statContrast(26.sp), if (figure) 31.sp else 17.sp),
                            // 一共三行，再多就压到角上的图标
                            maxLines = if (figure || lines.isNotEmpty()) 1 else if (makesRoomForMark && !face.statDetail.isNullOrBlank()) 2 else 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!face.statDetail.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        CardDetail(face, face.statDetail, 10.5.sp, 14.sp, muted, maxLines = if (figure || lines.isNotEmpty() || makesRoomForMark) 1 else 2)
                    }
                }
                if (lines.isNotEmpty()) {
                    Spacer(Modifier.height(if (stat != null) 8.dp else 6.dp))
                    TileLines(
                        lines, ink, muted, onLine, compact = false, brief = true, modifier = Modifier.weight(1f),
                        aroundMark = makesRoomForMark && lines.onlyText(),
                    )
                }
            }
        }
    }
}

/** 长横条（3×1 起）：标题、大字数据在左，明细在右 */
@Composable
private fun TileFaceInput.WideXLFace(face: CardFace) {
    if (!figure && lines.isNotEmpty()) Row(
        Modifier.fillMaxSize().padding(start = 13.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(62.dp), verticalArrangement = Arrangement.Center) {
            Text(
                face.title,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                modifier = Modifier.cardTextBacking(ink),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        TileLines(lines, ink, muted, onLine, compact = false, modifier = Modifier.weight(1f).fillMaxHeight())
    } else BoxWithConstraints(
        Modifier.fillMaxSize().roomForMark(makesRoomForMark && lines.isEmpty()).padding(horizontal = 13.dp, vertical = 8.dp),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val labelHeight = CardType.line(13f, fontScale)
        val heroHeight = CardType.line(if (figure) 24f else 17f, fontScale)
        val detailHeight = if (!face.statDetail.isNullOrBlank()) {
            CardType.line(14f, fontScale) + 3.dp
        } else {
            0.dp
        }
        val showLabel = labelHeight + 2.dp + heroHeight + detailHeight <= maxHeight
        Row(
            Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                if (showLabel) {
                    Text(
                        face.labelText,
                        fontSize = CompactTypography.fontSize,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = iconColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                TileHero(face, stat ?: face.heroText.takeIf { it.isNotBlank() }, figure, statColor, muted, figureSize = 20, bodySize = 12.5f, bodyLines = 2, detailLines = 1, statVeil)
            }
            if (lines.isNotEmpty()) {
                Spacer(Modifier.width(20.dp))
                TileLines(lines, ink, muted, onLine, compact = true, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** 宽卡（3×2 起）：左半边大字数据 + 说明，右半边明细带说明 */
@Composable
private fun TileFaceInput.PanoramaFace(face: CardFace) {
    if (stat == null && lines.isEmpty()) {
        CardCentered(face, iconColor, ink, muted)
    } else {
        Row(Modifier.fillMaxSize().roomForMark(makesRoomForMark && lines.isEmpty()).padding(16.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                TileHeader(face, markOnTop = false)
                Spacer(Modifier.weight(1f))
                TileHero(face, stat, figure, statColor, muted, figureSize = 30, bodySize = 14f, bodyLines = 3, detailLines = 2, statVeil)
            }
            if (lines.isNotEmpty()) {
                Spacer(Modifier.width(20.dp))
                TileLinesRich(lines, ink, muted, onLine, columns = 1, modifier = Modifier.weight(1.2f).fillMaxHeight())
            }
        }
    }
}

/** 高卡（2×3 起）：数据再大一号，下面两行一条的明细铺满剩下的高度 */
@Composable
private fun TileFaceInput.TowerFace(face: CardFace) {
    if (stat == null && lines.isEmpty()) {
        CardCentered(face, iconColor, ink, muted)
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TileHeader(face, markOnTop = lines.isNotEmpty())
            Spacer(Modifier.height(12.dp))
            TileHero(face, stat, figure, statColor, muted, figureSize = 32, bodySize = 14f, bodyLines = 3, detailLines = 2, statVeil)
            if (lines.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                TileLinesRich(lines, ink, muted, onLine, columns = 1, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** 大板（3×3 起）：数据最大，明细收在内嵌底色里；四格宽时分两栏 */
@Composable
private fun TileFaceInput.BoardFace(face: CardFace, w: Float) {
    if (stat == null && lines.isEmpty()) {
        CardCentered(face, iconColor, ink, muted)
    } else {
        // 按落定的格数分栏（拖动缩放时不逐帧重组）
        val wideBoard = w >= 3.5f
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            TileHeader(face, markOnTop = lines.isNotEmpty())
            Spacer(Modifier.height(14.dp))
            TileHero(face, stat, figure, statColor, muted, figureSize = 40, bodySize = 15f, bodyLines = 3, detailLines = 2, statVeil)
            if (lines.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                TileLinesRich(
                    lines, ink, muted, onLine,
                    columns = if (wideBoard) 2 else 1,
                    modifier = Modifier.weight(1f)
                        .clip(ContinuousRoundedShape(Corners.Block))
                        .background(ink.copy(alpha = DetailFillAlpha))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * 大卡里的明细列表（最近几条、常用的几项……）：按剩余高度能放几行就放几行，
 * 不画半截。带链接的一行可点（编辑态与幽灵块上 [onLine] 为 null）。
 */
@Composable
private fun TileLines(
    lines: List<CardLine>,
    ink: Color,
    muted: Color,
    onLine: ((String) -> Unit)?,
    compact: Boolean,
    /** 窄卡（2×2）：有 [CardLine.badge] 的只显示它，把宽度让给标题。 */
    brief: Boolean = false,
    modifier: Modifier = Modifier,
    /** 右下角有图标：和它齐平的那几行收窄。 */
    aroundMark: Boolean = false,
) {
    // 行高按字号算：13sp 的行在 1.25x 下要 16.25dp，写死 16dp 会被切掉。
    // 行高随字号一起长，FitRows 也就自然少放几行，不会摆出半截。
    val rowHeight = CardType.row(
        lineHeightSp = if (compact) 13f else 15f,
        paddingDp = if (compact) 3f else 5f,
        fontScale = LocalDensity.current.fontScale,
    )
    FitRows(rowHeight, modifier, aroundMark) {
        for (i in 0 until minOf(lines.size, MAX_TILE_LINE_ROWS)) {
            TileLineRow(lines[i], rowHeight, ink, muted, onLine, compact, brief)
        }
    }
}

/** [TileLines] 的一行：圆点 + 正文 + 右侧说明，带链接的整行可点。 */
@Composable
private fun TileLineRow(
    line: CardLine,
    rowHeight: Dp,
    ink: Color,
    muted: Color,
    onLine: ((String) -> Unit)?,
    compact: Boolean,
    brief: Boolean,
) {
    val link = line.link
    Row(
        Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .lineLink(link, onLine, 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(4.dp).background(muted.copy(alpha = 0.55f), CircleShape))
        Spacer(Modifier.width(6.dp))
        Veiled(line.veil, ink, Modifier.weight(1f)) {
            Text(
                line.text,
                fontSize = if (compact) CompactTypography.fontSize else 11.5.sp,
                lineHeight = if (compact) 13.sp else 15.sp,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = it.cardTextBacking(ink),
            )
        }
        val detail = if (brief) line.badge ?: line.detail else line.detail
        if (!compact && !detail.isNullOrBlank()) {
            Spacer(Modifier.width(6.dp))
            // 说明不设上限时 Row 先量它，长作者名会把标题挤成省略号。上限是整行宽的 45%：
            // Row 先量不带权重的子项，轮到它时剩下的宽 = 整行 − 圆点 4dp − 两道间隔各 6dp
            val capped = Modifier.layout { measurable, constraints ->
                val rowWidth = constraints.maxWidth + LINE_FIXED_WIDTH.roundToPx()
                val cap = (rowWidth * 0.45f).toInt().coerceIn(constraints.minWidth, constraints.maxWidth)
                val placeable = measurable.measure(constraints.copy(maxWidth = cap))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            Veiled(line.veil, muted, capped) {
                Text(
                    detail,
                    it,
                    fontSize = CompactTypography.fontSize,
                    lineHeight = 13.sp,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 带链接的明细行整行可点；[onLine] 为 null（编辑态、幽灵块）时不可点。 */
@Composable
private fun Modifier.lineLink(link: String?, onLine: ((String) -> Unit)?, radius: Dp): Modifier =
    if (link != null && onLine != null) {
        clip(RoundedCornerShape(radius)).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = appSinkFeedback(),
            onClick = { onLine(link) },
        )
    } else {
        this
    }

/** 明细一行里不带权重的固定宽度（圆点 + 两道间隔），见 [TileLines] 里说明文字的上限。 */
private val LINE_FIXED_WIDTH = 16.dp

/** 卡片明细最多组合这么多行（四格高的大板按最矮的行高也放不下更多）。 */
private const val MAX_TILE_LINE_ROWS = 24

/**
 * 一列等高的行：按可用高度能放几行就摆几行，放不下的整行不摆（不画半截）。
 * 行都组合，只在测量时按高度取舍——不用 BoxWithConstraints，免得每张卡一个子组合。
 * [aroundMark]：这一列在大方块（[LARGE_PADDING] 的留白）里，伸到角上图标旁边的行给它让出宽度。
 */
@Composable
private fun FitRows(rowHeight: Dp, modifier: Modifier = Modifier, aroundMark: Boolean = false, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { measurables, constraints ->
        val h = rowHeight.roundToPx()
        val fit = if (constraints.hasBoundedHeight && h > 0) constraints.maxHeight / h else measurables.size
        val count = minOf(fit, measurables.size)
        val mark = if (aroundMark) {
            val card = constraints.maxWidth.toDp() + LARGE_PADDING * 2
            (cardMarkSize(card, card) - LARGE_PADDING).roundToPx()
        } else 0
        val placeables = Array(count) { i ->
            val beside = (i + 1) * h > constraints.maxHeight - mark
            measurables[i].measure(Constraints.fixed((constraints.maxWidth - if (beside) mark else 0).coerceAtLeast(0), h))
        }
        layout(constraints.maxWidth, (count * h).coerceIn(constraints.minHeight, constraints.maxHeight)) {
            placeables.forEachIndexed { i, p -> p.place(0, i * h) }
        }
    }
}

/** 大卡的抬头：名称；图标在右上角时（见 [CardMark.Top]）给它让开。 */
@Composable
private fun TileFaceInput.TileHeader(face: CardFace, markOnTop: Boolean) {
    Row(
        if (!markOnTop || !makesRoomForMark) Modifier else Modifier.layout { measurable, constraints ->
            // 按卡片的宽算，不会比图标实际占的少
            val card = constraints.maxWidth.toDp() + LARGE_PADDING * 2
            val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - (topMarkSize(card, card) - 8.dp).roundToPx()).coerceAtLeast(0)))
            layout(constraints.maxWidth, placeable.height) { placeable.place(0, 0) }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            face.title,
            fontSize = 13.5.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            modifier = Modifier.cardTextBacking(ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 主数据 + 说明。短数据（[figure]）按 [figureSize] 的大字排，一句话型按 [bodySize] 正文排，
 * 和小卡同一条判据，所以同一个功能在任何尺寸下强调的都是同一件事。
 */
@Composable
private fun TileFaceInput.TileHero(
    face: CardFace,
    stat: String?,
    figure: Boolean,
    statColor: Color,
    muted: Color,
    figureSize: Int,
    bodySize: Float,
    bodyLines: Int,
    detailLines: Int,
    statVeil: CardVeil?,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (stat != null) {
            Veiled(statVeil, statColor) {
                if (figure) FittingFigure(stat, figureSize, statColor, ::statContrast) else Text(
                    stat,
                    style = DzhzTheme.type.small.copy(fontSize = bodySize.sp, lineHeight = (bodySize * 1.35f).sp),
                    fontWeight = FontWeight.Medium,
                    color = statColor,
                    modifier = Modifier.cardTextBacking(statColor, lineHeight = (bodySize * 1.35f).sp),
                    maxLines = if (face.isTitled) 1 else bodyLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!face.statDetail.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            CardDetail(face, face.statDetail, 11.5.sp, 15.sp, muted, maxLines = detailLines)
        }
    }
}

/** 大号数字：一行放不下时逐档缩小，数字被截断就看错了。行高不变，下面的说明不挪。 */
@Composable
private fun FittingFigure(text: String, size: Int, color: Color, contrast: (TextUnit) -> Float) = BoxWithConstraints {
    val measurer = rememberTextMeasurer()
    val style = Editorial.figure.copy(lineHeight = (size * 1.2f).sp)
    val limit = constraints.maxWidth
    val fitted = remember(text, size, style, limit, measurer) {
        val steps = FigureSteps.map { style.copy(fontSize = (size * it).sp) }
        steps.firstOrNull { measurer.measure(text, it, maxLines = 1, softWrap = false).size.width <= limit } ?: steps.last()
    }
    Text(text, style = fitted, color = color, modifier = Modifier.cardTextBacking(color, contrast(fitted.fontSize), fitted.lineHeight), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private val FigureSteps = listOf(1f, 0.9f, 0.8f, 0.7f, 0.6f)

/** 大字是一条标题：只占一行，说明一定要露出来。 */
private val CardFace.isTitled: Boolean get() = !statDetailEnd.isNullOrBlank()

/** 要遮的内容用 [PrivateContent] 盖住，没有 [veil] 时就是 [text] 本身。[modifier] 交给 [text] 或外面的遮罩，只用一次。 */
@Composable
private fun Veiled(veil: CardVeil?, color: Color, modifier: Modifier = Modifier, text: @Composable (Modifier) -> Unit) {
    if (veil == null) text(modifier) else PrivateContent(veil.kind, veil.label, modifier, color) { text(Modifier) }
}

/** 大字下面的说明。带 [CardFace.statDetailEnd] 时只排一行，放不下先截前半截。 */
@Composable
private fun CardDetail(
    face: CardFace, text: String, fontSize: TextUnit, lineHeight: TextUnit, color: Color, maxLines: Int,
    veil: CardVeil? = face.detailVeil,
) = Veiled(veil, color) {
    val end = face.statDetailEnd?.takeIf { it.isNotBlank() }
    if (end == null) {
        Text(text, fontSize = fontSize, lineHeight = lineHeight, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    } else Row {
        Text(text, Modifier.weight(1f, fill = false), fontSize = fontSize, lineHeight = lineHeight, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(end, fontSize = fontSize, lineHeight = lineHeight, color = color, maxLines = 1, softWrap = false)
    }
}

/** 卡片上那一行大字：内置功能取副标题（状态/说明），插件页取页面标题。 */
private val CardFace.heroText: String get() = if (heroIsTitle) title else subtitle

/**
 * 大卡的明细：一条两行（正文 + 说明），按剩余高度能放几行放几行，不画半截。
 * [columns] 为 2 时按行两两排开（四格宽的大板）。带链接的一条可点。
 */
@Composable
private fun TileLinesRich(
    lines: List<CardLine>,
    ink: Color,
    muted: Color,
    onLine: ((String) -> Unit)?,
    columns: Int,
    modifier: Modifier = Modifier,
) {
    val anyDetail = lines.any { !it.detail.isNullOrBlank() }
    // 一条两行（正文 16sp + 说明 14sp）时两行都按字号放出来。
    val fontScale = LocalDensity.current.fontScale
    val rowHeight = if (anyDetail) {
        CardType.line(16f, fontScale) + CardType.line(14f, fontScale) + 10.dp
    } else {
        CardType.row(16f, 10f, fontScale)
    }
    FitRows(rowHeight, modifier) {
        val count = minOf(lines.size, MAX_TILE_LINE_ROWS * columns)
        for (start in 0 until count step columns) {
            val occupied = minOf(columns, count - start)
            Row(Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(occupied) { column ->
                    val line = lines[start + column]
                    val link = line.link
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .lineLink(link, onLine, 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(5.dp).background(muted.copy(alpha = 0.55f), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Veiled(line.veil, ink) {
                                Text(line.text, Modifier.cardTextBacking(ink), fontSize = 12.5.sp, lineHeight = 16.sp, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (!line.detail.isNullOrBlank()) Veiled(line.veil, muted) {
                                Text(line.detail, fontSize = 10.5.sp, lineHeight = 14.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                // 最后一行不满时补位，别让单条撑满两栏
                repeat(columns - occupied) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * 卡片内容的形态，由**实时**格数决定（见 [BoardCard] 里的判据）。
 *
 * - [Icon] 1×1、[Wide] 2×1、[Tall] 1×2 起、[Large] 2×2：最常见的四档；
 * - [WideXL] 3×1 起：横条右边再列两条明细；
 * - [Panorama] 3×2 起：左边大字数据，右边明细带说明；
 * - [Tower] 2×3 起：数据再大一号，下面两行一条的明细铺满；
 * - [Board] 3×3 起：数据最大，明细在内嵌底色里，四格宽时分两栏。
 */
internal enum class CardShape { Icon, Wide, WideXL, Tall, Large, Panorama, Tower, Board }

/**
 * 没有状态的功能：左上名称 + 说明，图标在右下角。
 */
@Composable
private fun CardCentered(
    face: CardFace,
    iconColor: Color,
    ink: Color,
    muted: Color,
    subtitleLines: Int = 3,
) {
    Column(
        Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        Text(
            face.title,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            modifier = Modifier.cardTextBacking(ink),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (face.subtitle.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(
                face.subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = muted,
                maxLines = subtitleLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 一格宽的竖条当入口用：左上名称 + 徽章/说明，图标在右下角。
 */
@Composable
private fun CardEntry(face: CardFace, iconColor: Color, ink: Color, muted: Color, count: Int) {
    Column(
        Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        Text(
            face.title,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            modifier = Modifier.cardTextBacking(ink),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (count > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                LocalUiWords.current.entries(count),
                fontSize = CompactTypography.fontSize,
                lineHeight = CompactTypography.lineHeight,
                fontWeight = FontWeight.SemiBold,
                color = iconColor,
                modifier = Modifier
                    .clip(ContinuousCapsule)
                    .background(iconColor.copy(alpha = EntryBadgeAlpha))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        } else if (face.subtitle.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                face.subtitle,
                fontSize = CompactTypography.fontSize,
                lineHeight = 13.sp,
                color = muted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 一格宽的竖条里一行明细最多放这么多字，再长就只剩省略号，竖条改当入口（见 [CardEntry]）。 */
private const val TALL_LINE_MAX_CHARS = 6

/** 大方块四周的留白。 */
private val LARGE_PADDING = 14.dp

/** 明细只有正文，右端没有说明和短标记。 */
internal fun List<CardLine>.onlyText() = all { it.detail.isNullOrBlank() && it.badge.isNullOrBlank() }

/** 明细短到一格宽的竖条里排得下。 */
internal fun List<CardLine>.fitTall() = none { it.text.length > TALL_LINE_MAX_CHARS }

/** 状态不超过这么多字才当大号数字排（¥128.50、12 周、3 门），再长就是一句话。 */
internal const val FIGURE_MAX_CHARS = 8

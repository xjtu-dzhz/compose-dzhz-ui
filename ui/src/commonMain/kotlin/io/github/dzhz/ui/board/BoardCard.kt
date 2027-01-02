package io.github.dzhz.ui.board

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import androidx.compose.foundation.border
import io.github.dzhz.ui.overlay.SmoothRoundedShape
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.effect.PrivacyGroup
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.glass.liquidGlass
import io.github.dzhz.ui.glass.liquidGlassFill
import io.github.dzhz.ui.glass.rememberWallpaperGlassLight
import io.github.dzhz.ui.glass.softGlass
import io.github.dzhz.ui.glass.wallpaperGlassFill
import io.github.dzhz.ui.glass.wallpaperGlassRimAlpha
import io.github.dzhz.ui.glass.wallpaperGlassSupported
import io.github.dzhz.ui.skin.LocalAppSkin
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.skin.drawSkinScene
import io.github.dzhz.ui.skin.propSize
import io.github.dzhz.ui.skin.sceneLayout
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

/**
 * 组件的材质与内容：尺寸决定排版，材质由 [BoardLook] 决定。
 *
 * 排版这一套是从「小组件」那种排法来的逐档设计：
 * 1×1 是「名称 + 图标」，横条是「小号名称 + 主要数据 + 一行说明」，竖条是
 * 「小号名称 + 大字数据 + 说明」，大方块字号再大一档；图标都在角上（见 [CardMark]）。各档共用同一条
 * 「大字 / 一句话」判定（见 [FIGURE_MAX_CHARS] 与 [CardFace.sentence]），所以同一个功能在任何
 * 尺寸下强调的都是同一件事。
 *
 * 与那一套唯一的差别：**1×1 一律画图标**，不拿状态数字顶替（小方块上认图标比读数字快）。
 * 网格统一是正方格，1×1 永远放得下图标与名称，所以这里没有任何「窄了就只剩图标」的降级档。
 *
 * 玻璃用的是壁纸玻璃（`liquidGlass`、`softGlass`），采样源是整页的背景层，透出来的是壁纸而不是别的卡片。
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun BoardCard(
    face: CardFace,
    w: Float,
    h: Float,
    look: BoardLook,
    /**
     * 卡片圆角（dp），**已由调用方按「短边的一半」截断**（见 [BoardItem]）。
     *
     * 之所以在这里直接收现成值：本层只看得到「占几格」，看不到一格实际多少 dp，
     * 算不出「拖到顶就是圆饼」需要的那个上限。
     */
    cornerRadius: Dp = Corners.Card,
    /**
     * 明细行此刻能不能点：只有常规态的真身可以（编辑态、拖拽幽灵不行）。点的那一刻才问，
     * 进出编辑态时卡面不必跟着重组。
     */
    interactive: () -> Boolean = NeverInteractive,
    modifier: Modifier = Modifier,
    /** 实时尺寸用于切换卡面形态；只在跨越形态阈值时重组。 */
    liveSpan: (() -> Offset)? = null,
    /**
     * 转场里用：文字内容固定按这个尺寸（px）排在左上，不随外框变。外框逐帧变大时只有材质和角上的图标
     * 跟着延出去，内容不重排、不重组——内容区里有按可用宽高取舍的排版，尺寸一变就整张重建。
     */
    contentSize: IntSize? = null,
) {
    val colors = DzhzTheme.colors
    val dark = LocalIsDarkTheme.current
    val tintColor = face.colors.tint(dark)
    val ground = if (!look.liquid && face.scene == null && LocalSkinTone.current == null) {
        remember(colors.page, tintColor, dark) { cardGround(cardFill(dark).compositeOver(colors.page), tintColor, dark) }
    } else null
    val toward = if (dark) Color.White else Color.Black
    val ink = remember(colors.ink, ground) {
        if (ground == null) colors.ink else readableCardText(colors.ink, ground, fillAlpha = DetailFillAlpha, toward = toward)
    }
    val muted = remember(colors.muted, ink, ground) {
        if (ground == null) colors.muted
        else readableCardText(colors.muted, ink.copy(alpha = DetailFillAlpha).compositeOver(ground), toward = toward)
    }
    // 画面有自己的底色，分类色压上去看不清：小标题改用次要字色
    val label = if (face.scene != null) LocalSkinTone.current?.summaryOnScene ?: muted else face.colors.label(dark)
    val iconColor = remember(label, ground) {
        if (ground == null) label else readableCardText(label, ground, fillAlpha = EntryBadgeAlpha, toward = toward)
    }
    val liquid = look.liquid
    val glassFrame = rememberTileGlassFrame(look, cornerRadius)

    // 明细第一条和状态是同一句（通知的状态就是最新一条标题）时，状态让给明细列表，免得一句话画两遍
    val stat = face.stat?.takeIf { s -> s.isNotBlank() && face.lines.none { it.text == s } }
    val lines = face.lines
    val onLink = face.onLink
    val onLine: ((String) -> Unit)? = if (onLink == null) null else { link -> if (interactive()) onLink(link) }
    // 状态短到 8 个字以内、又不是「一句话型」的功能，才当大字数据排（¥128.50、12 周、3 门）；
    // 其余是一句话（「今天没有安排」），压成大字就只剩个糊字
    val figure = stat != null && stat.length <= FIGURE_MAX_CHARS && !face.sentence
    // 数据的颜色：只有「出事了」才换色，其余一律跟正文走——大字本身已经够抢眼了
    val statInk = when (face.tone) {
        CardTone.ALERT -> if (dark) Color(0xFFFFB4AB) else DzhzTheme.colors.danger
        CardTone.ACCENT -> face.colors.tint(dark)
        CardTone.NORMAL, CardTone.MUTED -> ink
    }
    // 玻璃后面是壁纸，没有固定的底色：按主题这一侧的中间亮度调。否则浅色下的红字配黑底对比更高，会垫出一块黑
    val backed = LocalWallpaperGlass.current != null && LocalSkinTone.current == null && face.scene == null
    val statGround = ground ?: if (backed && statInk.alpha == 1f) glassTextGround(dark) else null
    val statColor = remember(statInk, ink, statGround) {
        if (statGround == null || statInk == ink) statInk else readableCardText(statInk, statGround, toward = toward)
    }
    val input = TileFaceInput(
        stat, lines, onLine, figure, statColor, ink, muted, iconColor, statVeil = face.statVeil.takeIf { stat != null },
        makesRoomForMark = face.scene == null && LocalAppSkin.current?.tiles == null,
    )
    // 形态按**实时**格数选：拖动把手缩放时逐帧判断，不等松手才重排。
    val shape by remember(w, h, liveSpan) {
        derivedStateOf { tileShapeOf(liveSpan?.invoke() ?: Offset(w, h)) }
    }

    Box(modifier.then(glassFrame.material)) {
        // 玻璃单独一层：位置一变它要重画，卡面的文字图标不跟着重录
        val backing = glassFrame.backing
        if (backing != null) Spacer(Modifier.matchParentSize().graphicsLayer().then(backing))
        // 同色渐变 + 角上的图标。裁切形状跟底下材质一致：玻璃按普通圆角画，套 squircle 角上会漏出一条
        val scene = face.scene
        val tone = LocalSkinTone.current
        // 主题给这张卡画了画面：底色、地面、主体铺满整张，替掉渐变和角上的图标
        val crowded = lines.isNotEmpty()
        if (scene != null && tone != null) Spacer(
            Modifier
                .matchParentSize()
                .then(if (liquid) Modifier.clip(RoundedCornerShape(cornerRadius)) else Modifier.clip(SmoothRoundedShape(cornerRadius)))
                .drawBehind {
                    drawSkinScene(
                        scene, tone,
                        layout = sceneLayout(size.width, size.height, density, crowded, scene.bleed, fontScale, scene.propSize),
                        alert = face.tone == CardTone.ALERT,
                        solid = !liquid,
                    )
                },
        ) else CardTintLayer(
            icon = face.icon,
            color = tintColor,
            dark = dark,
            glass = liquid,
            cornerRadius = cornerRadius,
            useSquircle = !liquid,
            modifier = Modifier.matchParentSize(),
            art = face.art,
            mark = markOf(shape, lines),
        )
        // 字让开画面：横卡往左收，竖的、方的往上收。逐帧按实际大小算，拖着改尺寸时一起动
        val yieldToScene = if (scene == null || tone == null) Modifier else Modifier.layout { measurable, constraints ->
            val room = sceneLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), density, crowded, scene.bleed, fontScale, scene.propSize)
            val placeable = measurable.measure(
                Constraints.fixed(
                    (constraints.maxWidth - room.endReserve).roundToInt().coerceAtLeast(0),
                    (constraints.maxHeight - room.bottomReserve).roundToInt().coerceAtLeast(0),
                ),
            )
            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
        }
        // 形态或内容变了都淡入淡出。淡出的旧层留着自己的说明，大字和明细用的是 [input] 里的新内容。
        // 要遮的内容整张卡一起揭开；揭开与否记在淡入淡出外面，数字刷新后不会又盖上。没有要遮的也包着：
        // 内容换成要遮的时组合位置不变，淡入淡出才接得上
        PrivacyGroup { androidx.compose.animation.core.updateTransition(shape to face, label = "tileFace").Crossfade(
            modifier = (if (contentSize == null) Modifier else Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(Constraints.fixed(contentSize.width, contentSize.height))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            }).then(yieldToScene),
            animationSpec = tween(240),
            contentKey = { (s, f) -> listOf(s, f.stat, f.statDetail, f.lines) },
        ) { (now, face) ->
            input.FaceOfShape(now, face, w)
        } }
    }
}

/** 卡面材质：[material] 是外层修饰，[backing] 是画在卡面背后单独一层的玻璃（null = 没有）。 */
private class TileGlassFrame(val material: Modifier, val backing: Modifier?)

@Composable
private fun rememberTileGlassFrame(
    look: BoardLook,
    radius: Dp,
): TileGlassFrame {
    val ink = DzhzTheme.colors.ink
    val dark = LocalIsDarkTheme.current
    val fill = cardFill(dark)
        // 实色卡片压在头图上时铺成不透明的：颜色和下面的卡一样，头图不从里面透出来
        .let { if (LocalHeadOverlap.current != null) it.compositeOver(DzhzTheme.colors.page) else it }
    val hairline = cardHairline(ink, dark)
    val hairlineWidth = with(LocalDensity.current) { 1f.toDp() }
    // 液态玻璃的白要比毛玻璃更薄：折射与高光是主角，填浓了就只剩一张白卡。
    // 只给采样档用；不采样那一档不铺白（铺白像蒙了一层白），颜色由 CardTintLayer 叠。
    val liquidFill = wallpaperGlassFill(dark)
    val softLight = rememberWallpaperGlassLight(dark)
    // 玻璃都不开离屏层，画在卡面背后单独的一层（[backing]）：卡片一动只重画那一层，不连带卡面文字重录。
    // - 液态折射：背景快照 + 单趟着色器（折射、边缘清晰、色散、饱和度、轮廓高光，见 WallpaperGlass）；
    //   快照没到时按相同半径与底色现糊，设备跑不了着色器时退回柔光玻璃；
    // - 柔光玻璃：贴模糊快照（快照没到时贴糊好的背景层）+ 白光 + 细描边；
    // - 没有壁纸细节（纯色 / 渐变 / 壁纸已被糊平）：不贴背景，卡片是透的。
    val tone = LocalSkinTone.current
    val liquid = look.liquid
    val sample = look.backdrop
    val glass = LocalWallpaperGlass.current
    val front = if (sample != null) LocalHeadOverlap.current?.front?.takeIf { it.ready } else null
    // 会动的头图没有快照，折射读不到，这几张改用柔光
    val refract = look.refraction && front?.live == null && sample != null && glass != null && wallpaperGlassSupported
    val material = when {
        // 不带投影：卡片打开 / 收回的连续转场里没有它，首尾会跳一下
        liquid -> Modifier
        tone != null -> Modifier
            .clip(SmoothRoundedShape(radius))
            .background(tone.card)
            .border(LocalAppSkin.current?.card?.outlineWidth?.takeIf { it > 0.dp } ?: hairlineWidth, tone.outline, SmoothRoundedShape(radius))
        else -> Modifier
            .clip(SmoothRoundedShape(radius))
            .background(fill)
            .border(hairlineWidth, hairline, SmoothRoundedShape(radius))
    }
    val backing: Modifier? = when {
        refract -> remember(glass, radius, dark, front, look.preview) {
            Modifier.liquidGlass(requireNotNull(glass), radius, tint = liquidGlassFill(dark), rimAlpha = wallpaperGlassRimAlpha(dark), front = front, preview = look.preview)
        }
        liquid -> Modifier.softGlass(sample, radius, fill = if (sample != null) liquidFill else Color.Transparent, softLight = softLight, dark = dark, front = front)
        else -> null
    }
    return TileGlassFrame(material, backing)
}

/** 明细右端还写着说明、铺到右下角时图标挪到右上角；右上角也排着字的形态只留淡淡的一枚。 */
private fun markOf(shape: CardShape, lines: List<CardLine>): CardMark = when {
    lines.isEmpty() || shape == CardShape.Large && lines.onlyText() -> CardMark.Corner
    shape == CardShape.Large || shape == CardShape.Tower || shape == CardShape.Board -> CardMark.Top
    shape == CardShape.WideXL || shape == CardShape.Panorama -> CardMark.Quiet
    shape == CardShape.Tall && lines.fitTall() -> CardMark.Quiet
    else -> CardMark.Corner
}

/**
 * 判据就是「几格宽 × 几格高」，阈值取半格（1.5）：一格见方是小块，一格高是横条，
 * 一格宽是竖条，两格都到是大方块——弹簧动画经过阈值也不会来回抖。
 */
private fun tileShapeOf(span: Offset): CardShape = when {
    span.x < 1.5f && span.y < 1.5f -> CardShape.Icon
    span.y < 1.5f -> if (span.x >= 2.5f) CardShape.WideXL else CardShape.Wide
    span.x < 1.5f -> CardShape.Tall
    span.x < 2.5f && span.y < 2.5f -> CardShape.Large
    span.y < 2.5f -> CardShape.Panorama
    span.x < 2.5f -> CardShape.Tower
    else -> CardShape.Board
}

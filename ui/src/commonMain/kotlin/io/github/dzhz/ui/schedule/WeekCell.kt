package io.github.dzhz.ui.schedule

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.geometry.Offset
import io.github.dzhz.ui.theme.contrast
import io.github.dzhz.ui.surface.Touch
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.addContinuousRoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import io.github.dzhz.ui.surface.drawSolid
import io.github.dzhz.ui.surface.wallpaperGlass
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.background.LocalPageWallpaper
import io.github.dzhz.ui.background.LocalWallpaperFrost
import io.github.dzhz.ui.glass.wallpaperGlassFill
import io.github.dzhz.ui.overlay.PreviewMenu
import io.github.dzhz.ui.overlay.Publish
import io.github.dzhz.ui.overlay.morphSource
import io.github.dzhz.ui.overlay.previewMenuAnchor
import io.github.dzhz.ui.overlay.rememberMorphSharedText
import io.github.dzhz.ui.overlay.rememberMorphSource
import io.github.dzhz.ui.overlay.rememberPreviewMenu
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.CompactTypography
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.readableOn

/**
 * 周表里的一格。平时是实底；页面垫着壁纸时换成透的玻璃，颜色压在玻璃上。能一路长成详情：名字那行字会飞过去。
 *
 * @param rows 占了几行高，决定放得下几行字
 * @param decoration 压在格子上面、不归它画的东西，按格子自己的坐标画；长成详情时一起带走
 */
@Composable
fun WeekCell(item: WeekItem, rows: Int, onClick: () -> Unit, menu: WeekItemMenu? = null, decoration: (DrawScope.(LayoutCoordinates) -> Unit)? = null) {
    val dark = LocalIsDarkTheme.current
    val scheme = DzhzTheme.colors
    val wallpaper = LocalPageWallpaper.current?.takeIf { it.skin == null }
    val fill = when {
        wallpaper == null -> remember(item.color, dark) { deepened(lerp(scheme.page, item.color, 0.92f)) }
        wallpaper.system -> lerp(scheme.card, item.color, if (dark) 0.34f else 0.22f).copy(alpha = 0.68f)
        else -> item.color.copy(alpha = if (dark) 0.34f else 0.30f)
    }
    val under = if (LocalWallpaperFrost.current != null) wallpaperGlassFill(dark) else Color.Transparent
    val ground = fill.compositeOver(under.compositeOver(scheme.page))
    val ink = if (wallpaper == null) Color.White else readableOn(ground, scheme.ink)
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall1, follow = false, press = false, letGoOnScroll = true)
    val look = CellLook(item, rows, ink, fill, wallpaper != null, tinted = wallpaper == null || !wallpaper.system, touch, dark)

    // 底和内容分成两份：格子自己用，长成详情时也交这两份，两头才对得上
    val source = rememberMorphSource(pressedScale = 0.96f)
    val now = rememberUpdatedState(look)
    val over = rememberUpdatedState(decoration)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val decor: DrawScope.() -> Unit = remember(source) { { place[0]?.let { at -> over.value?.invoke(this, at) } } }
    val back: @Composable BoxScope.() -> Unit = remember(source) { { CellBack(now.value) } }
    val face: @Composable BoxScope.() -> Unit = remember(source) { { CellFace(now.value) } }
    source.Publish(cornerRadius = Corners.Menu, decoration = decor, background = back, content = face)

    val preview = rememberPreviewMenu()
    if (menu != null) PreviewMenu(preview, cornerRadius = Corners.Menu, sourceColor = ground, preview = menu.preview) { menu.items(this, source.clickHandler(onClick)) }
    Box(
        Modifier.fillMaxSize().touchable(touch).previewMenuAnchor(preview).onPlaced { place[0] = it }
            .morphSource(source, onLongClick = if (menu == null) null else preview::open, onClick = onClick).clip(ContinuousRoundedShape(Corners.Menu)),
    ) {
        CellBack(look)
        CellFace(look)
    }
}

private class CellLook(val item: WeekItem, val rows: Int, val ink: Color, val fill: Color, val onWallpaper: Boolean, val tinted: Boolean, val touch: Touch, val dark: Boolean)

@Composable
private fun BoxScope.CellBack(look: CellLook) {
    // 格子和它长成详情时的那一份各取各的玻璃：同一份会共用位置，两边抢着改，采到的壁纸就错位
    val glass = if (look.onWallpaper) wallpaperGlass(Corners.Menu, look.fill) else null
    if (glass != null) Spacer(Modifier.matchParentSize().graphicsLayer().then(glass))
    if (look.tinted || glass == null) Spacer(
        // 没有壁纸时就是按钮那种实底；垫着壁纸时玻璃自己有光，颜色平着压上去。先铺满再画，长成详情时四角不露
        Modifier.matchParentSize().drawBehind {
            drawRect(look.fill)
            if (glass != null) { look.touch.light?.invoke(this); return@drawBehind }
            val box = Rect(Offset.Zero, size)
            val r = Corners.Menu.toPx()
            drawSolid(Path().apply { addContinuousRoundRect(box, r, r) }, box, look.fill, true, look.dark, touch = look.touch)
        },
    )
}

@Composable
private fun BoxScope.CellFace(look: CellLook) {
    val item = look.item
    val ink = look.ink
    val name = rememberMorphSharedText()
    Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp), Arrangement.spacedBy(1.dp), Alignment.CenterHorizontally) {
        if (item.tag.isNotBlank()) Line(item.tag, ink, 1, FontWeight.SemiBold, Modifier.clip(ContinuousCapsule).background(ink.copy(alpha = 0.2f)).padding(horizontal = 5.dp, vertical = 0.5.dp))
        Text(
            item.title, name.modifier, color = ink, fontSize = CompactTypography.fontSize, lineHeight = CompactTypography.lineHeight, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = if (look.rows >= 4) 5 else if (look.rows == 3) 4 else 2, overflow = TextOverflow.Ellipsis, onTextLayout = name.onTextLayout,
        )
        if (look.rows >= 2 && item.note.isNotBlank()) Line(item.note, ink.copy(alpha = 0.85f), 2)
        if (look.rows >= 2 && item.detail.isNotBlank()) Line(item.detail, ink.copy(alpha = 0.75f), 1)
    }
    if (item.dot != null) {
        val dot = item.dot.takeOrElse { ink }
        Canvas(Modifier.align(Alignment.TopEnd).padding(4.dp).size(6.dp)) {
            // 描一圈字的反色，免得和底色混在一起
            drawCircle(if (ink == Color.White) Color.Black else Color.White, 3.8.dp.toPx(), alpha = 0.35f)
            drawCircle(dot, 2.8.dp.toPx())
        }
    }
}

@Composable
private fun Line(text: String, color: Color, lines: Int, weight: FontWeight? = null, modifier: Modifier = Modifier) =
    Text(text, modifier, color = color, fontSize = CompactTypography.fontSize, lineHeight = CompactTypography.lineHeight, fontWeight = weight, textAlign = TextAlign.Center, maxLines = lines, overflow = TextOverflow.Ellipsis)

/** 压深到白字看得清为止，一整张表的字才都是白的；压深一点，色相不变。 */
internal fun deepened(color: Color): Color {
    var t = 0f
    var out = color
    while (contrast(out, Color.White) < 2.9f && t < 0.6f) { t += 0.04f; out = lerp(color, Color.Black, t) }
    return out
}

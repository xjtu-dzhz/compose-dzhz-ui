package io.github.dzhz.ui.head

import io.github.dzhz.ui.lists.Dot
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateContentSize
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.adaptive.LocalBottomBarHidden
import io.github.dzhz.ui.background.HeroFrame
import io.github.dzhz.ui.background.heroFadeMask
import io.github.dzhz.ui.board.BoardLook
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.glass.GlassFront
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.glass.WallpaperGlass
import io.github.dzhz.ui.glass.base.GlassLayer
import io.github.dzhz.ui.glass.base.recordGlass
import io.github.dzhz.ui.glass.base.rememberGlassLayer
import io.github.dzhz.ui.glass.cardFrostRadius
import io.github.dzhz.ui.glass.liquidGlass
import io.github.dzhz.ui.glass.liquidGlassFill
import io.github.dzhz.ui.glass.rememberWallpaperGlass
import io.github.dzhz.ui.glass.rememberWallpaperGlassLight
import io.github.dzhz.ui.glass.softGlass
import io.github.dzhz.ui.glass.wallpaperGlassRimAlpha
import io.github.dzhz.ui.glass.wallpaperGlassSupported
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.input.appSinkFeedback
import io.github.dzhz.ui.page.LocalPageVisible
import io.github.dzhz.ui.skin.SkinHero
import io.github.dzhz.ui.skin.skinHeroSubject
import io.github.dzhz.ui.theme.AppFontFamily
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.Editorial
import io.github.dzhz.ui.theme.LightStatusBarIcons
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.abs

/** 图从大卡底下继续往下铺多远：盖过第一组的标题，在第一排卡片后面淡完。图靠铺得远变大，不靠在内容之间留空。 */
private val Reach = 168.dp

/** 大卡底下这一截还是完整的图，第一组的标题落在里面，之后才开始变淡。 */
private val SolidPart = 62.dp

/** 会动的图糊多少：液体的折痕、像素的格子透过来像脏东西，要糊到只剩颜色。 */
private val MovingBlur = 20.dp

private val CardRadius = Corners.Card

/** 大卡、小行右端的箭头离卡边都是这么远。 */
private val CardEnd = 14.dp

/**
 * 页面的头部。图画在滚动内容**后面**，跟着内容走：往上滑时一起滚走；下拉时从顶边中点等比放大，正好补上内容让出来的那一截。
 * 卡片板直接把它交给 `BoardScaffold`；别的页自己把 [HeadPicture] 放在背景和滚动内容之间。[HeadContent] 放滚动内容最上面，里面放 [HeadCard]。
 */
@Stable
class HeadState internal constructor(internal val scroll: ScrollState) {
    var image: HeadImage by mutableStateOf(HeadImage.None)
        internal set

    /** 图上的字色和次要字色。 */
    var ink by mutableStateOf(Color.White)
        internal set
    val muted: Color get() = ink.copy(alpha = 0.78f)

    /** 字是浅色的：状态栏图标也要跟着变浅。 */
    val lightInk: Boolean get() = ink == Color.White

    /** 大卡的玻璃按深色那一档配：图上是浅色字，压在白玻璃上看不见。 */
    internal val darkGlass: Boolean get() = ink.luminance() > 0.5f

    /** 图和大卡此刻的位置比例，裁剪自选图片时照它画示意；还没量到为 null。 */
    var frame: HeroFrame? by mutableStateOf(null)
        internal set

    internal var width by mutableIntStateOf(0)
    internal var height by mutableIntStateOf(0)

    /** 大卡在头部里的位置；空的 = 这会儿没有大卡。 */
    internal var card by mutableStateOf(Rect.Zero)
    internal var content: LayoutCoordinates? = null

    /** 整页内容此刻被下拉推下去多少。 */
    internal var pull by mutableFloatStateOf(0f)
        private set
    private var root: LayoutCoordinates? = null

    internal var glass: WallpaperGlass? by mutableStateOf(null)
    /** 图自己的快照，纯色也有；大卡用的是 [glass]。 */
    internal var still: WallpaperGlass? by mutableStateOf(null)
    internal var frost: GlassLayer? by mutableStateOf(null)
    internal var capture: Modifier by mutableStateOf(Modifier)
    internal var refraction by mutableStateOf(false)

    /** 图此刻的不透明度，由 [HeadPicture] 给。 */
    internal var pictureAlpha: () -> Float by mutableStateOf({ 1f })

    /** 压在图上面的玻璃卡片从这里取样，没有图时为 null。 */
    var front: GlassFront? by mutableStateOf(null)
        internal set

    /** 挂在不随下拉移动的外层。 */
    val rootModifier: Modifier = Modifier.onGloballyPositioned { root = it }

    /** 挂在下拉容器里、会被推下去的那一层。 */
    val pulledModifier: Modifier = Modifier.onGloballyPositioned { node ->
        val base = root?.takeIf { it.isAttached && node.isAttached } ?: return@onGloballyPositioned
        val next = base.localPositionOf(node, Offset.Zero).y.coerceAtLeast(0f)
        if (abs(next - pull) > 0.5f || (next == 0f && pull != 0f)) pull = next
    }
}

/** [refraction] 开着时静止的图带折射；没有头图时大卡从整页背景（[page]）取样。 */
@Composable
fun rememberHead(scroll: ScrollState, image: HeadImage, refraction: Boolean = true, page: BoardLook? = null): HeadState {
    val state = remember(scroll) { HeadState(scroll) }
    val solid = image is HeadImage.Solid
    val still = image is HeadImage.Photo || image is HeadImage.Skin || image is HeadImage.Drawn && !image.moving
    val live = image is HeadImage.Drawn && image.moving
    val layer = rememberGraphicsLayer()
    val glass = rememberWallpaperGlass(layer, enabled = still || solid, frostRadius = cardFrostRadius(refraction))
    val source = rememberGlassLayer(layer, onDraw = glass.recordBackground).also { it.onRecorded = glass::markDirty }
    val frostLayer = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { MovingBlur.toPx() }
    remember(frostLayer, radius) { frostLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp) }
    val frost = rememberGlassLayer(frostLayer, onDraw = RecordHead)
    state.image = image
    state.ink = headInk(image)
    state.refraction = refraction
    state.glass = if (image == HeadImage.None) page?.glass else glass.takeIf { still }
    state.still = glass.takeIf { still || solid }
    state.frost = frost.takeIf { live }
    state.capture = remember(source, frost, glass, still, solid, live) {
        when {
            still || solid -> Modifier.recordGlass(source).onGloballyPositioned { glass.coordinates = it }
            live -> Modifier.recordGlass(frost)
            else -> Modifier
        }
    }
    return state
}

private val RecordHead: ContentDrawScope.() -> Unit = { drawContent() }

/**
 * 铺满顶端，向下淡入页面背景。与滚动容器放在同一个 Box，先放头图，再放滚动内容。
 * 首帧等 [HeadContent] 量完才放置头图，父容器需按 TopStart 对齐，不能按头图占位高度裁剪。
 * [alpha] 在绘制阶段读。
 */
@Composable
fun HeadPicture(head: HeadState, animated: Boolean = true, alpha: () -> Float = { 1f }) {
    val covered by remember(head) { derivedStateOf { head.scroll.value > head.height / 3 } }
    LightStatusBarIcons(head.lightInk && !covered && LocalPageVisible.current.value && LocalBottomBarHidden.current?.value != true)
    val initial = head.height == 0
    // 只提前画现成的底色，不把图片解码和自绘动画移到启动首帧。
    if (initial && !head.image.hasStaticFill) return
    val density = LocalDensity.current
    val height = with(density) { head.height.toDp() } + Reach
    val frame = with(density) {
        HeroFrame.of(Size(head.width.toFloat(), height.toPx()), head.card, fade = (Reach - SolidPart).toPx(), width = head.width.toDp())
    }
    // 没有图时也照样报：从「无」改选图片，裁剪框要用
    if (!initial) LaunchedEffect(frame) { head.frame = frame }
    val still = head.still
    val live = head.frost
    val none = head.image == HeadImage.None
    SideEffect { head.pictureAlpha = alpha }
    val front = remember(head, none, initial, still, live, height, density) {
        if (none || initial) null else with(density) { GlassFront(still, live, (height - (Reach - SolidPart)).toPx(), height.toPx()) { head.pictureAlpha() } }
    }
    SideEffect { head.front = front }
    if (none) return
    // 图案路径首次绘制时才解析。首帧沿用同一渐变和字色遮罩，下一帧再画完整图案。
    val image = head.image
    val picture = if (initial && image is HeadImage.Skin && (image.hero.pattern != null || image.hero.patternDark != null)) {
        HeadImage.Skin(SkinHero(image.hero.sky, image.hero.skyDark, lightText = image.hero.lightText))
    } else image
    Box(
        Modifier
            .fillMaxWidth()
            .then(if (initial) Modifier.initialHeadSize(head) else Modifier.height(height))
            .graphicsLayer {
                this.alpha = alpha()
                transformOrigin = TransformOrigin(0.5f, 0f)
                val s = if (size.height > 0f) (size.height + head.pull) / size.height else 1f
                scaleX = s
                scaleY = s
                translationY = -head.scroll.value.toFloat()
                // 底部的渐隐要把图连同罩层一起擦淡
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val fade = heroFadeMask(size.height - (Reach - SolidPart).toPx(), size.height)
                onDrawWithContent {
                    drawContent()
                    drawRect(fade, blendMode = BlendMode.DstIn)
                }
            },
    ) { HeadPainting(picture, Modifier.matchParentSize().then(head.capture), animated) }
}

private val HeadImage.hasStaticFill: Boolean
    get() = this is HeadImage.Solid || this is HeadImage.Skin && hero.image == null && hero.imageDark == null

/** 首次组合还不知道头部高度。等同一帧的滚动内容都量完，再按实测尺寸放入头图。 */
private fun Modifier.initialHeadSize(head: HeadState) = layout { measurable, constraints ->
    layout(constraints.minWidth, constraints.minHeight) {
        if (head.height > 0) {
            val height = constraints.constrainHeight(head.height + Reach.roundToPx())
            measurable.measure(constraints.copy(minHeight = height, maxHeight = height)).place(0, 0)
        }
    }
}

/** 滚动内容最上面那一段；它有多高，后面的图就铺多远。 */
@Composable
fun HeadContent(head: HeadState, contentWidth: Dp, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Box(
    Modifier.fillMaxWidth().onSizeChanged { head.width = it.width; head.height = it.height }.onGloballyPositioned { head.content = it },
    contentAlignment = Alignment.TopCenter,
) { Column(Modifier.padding(LocalHeadSides.current).then(modifier).widthIn(max = contentWidth).fillMaxWidth(), content = content) }

/** 卡片板两侧让给侧栏多少：只有里面的内容让开，图和头部自己的宽度照整页算，裁剪框的比例才对得上。 */
internal val LocalHeadSides = compositionLocalOf { PaddingValues(0.dp) }

/**
 * 头图上那张大卡：一块玻璃，贴着头图取样，主题头图的主体站在它的上沿。
 * 里面从上到下放 [HeadLead]、[HeadLine] 这几种行，自己排也行。
 */
@Composable
fun HeadCard(head: HeadState, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    DisposableEffect(head) { onDispose { head.card = Rect.Zero } }
    Box(
        modifier
            .fillMaxWidth()
            .skinHeroSubject((head.image as? HeadImage.Skin)?.hero, LocalIsDarkTheme.current)
            .onGloballyPositioned { card ->
                head.content?.takeIf { it.isAttached }?.let { head.card = it.localBoundingBoxOf(card, clipBounds = false) }
            },
    ) {
        CompositionLocalProvider(LocalWallpaperGlass provides head.glass) { Box(Modifier.matchParentSize().headGlass(head)) }
        // 里面换了行、多了少了一件，卡跟着连续变高变矮，下面的内容一起走
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(CardRadius)).animateContentSize(spring(1f, 320f)), content = content)
    }
}

/** 静止的图贴它的快照（设备支持且开了折射就带折射），会动的贴现糊的那一层，纯色只铺薄色。 */
@Composable
private fun Modifier.headGlass(head: HeadState): Modifier {
    val source = head.glass?.takeIf { it.ready }
    val dark = head.darkGlass
    val light = rememberWallpaperGlassLight(dark)
    if (source != null && head.refraction && wallpaperGlassSupported) {
        return liquidGlass(source, CardRadius, tint = liquidGlassFill(dark), rimAlpha = wallpaperGlassRimAlpha(dark))
    }
    val fill = when {
        source != null -> Color.White.copy(alpha = if (dark) 0.08f else 0.34f)
        dark -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.62f)
    }
    return softGlass(head.frost, CardRadius, fill = fill, softLight = light, dark = dark, sampled = source != null || head.frost != null)
}

/**
 * 主角那一行：左边大号时间，右边标题、说明，说明后面跟一句要紧的（[eta]，「还有 12 分钟」）。
 * 没有时间时标题自己撑起来，右端给一个箭头。
 */
@Composable
fun HeadLead(
    head: HeadState,
    title: String,
    onClick: () -> Unit,
    time: String? = null,
    timeNote: String? = null,
    detail: String? = null,
    detailIcon: ImageVector? = null,
    eta: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    arrow: Boolean = time == null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) = Row(
    Modifier
        .fillMaxWidth()
        .headClick(onClick, onLongClick, onLongClickLabel)
        .heightIn(min = if (time == null) 68.dp else 84.dp)
        .padding(start = 18.dp, end = CardEnd, top = 13.dp, bottom = 13.dp)
        .height(IntrinsicSize.Min),
    verticalAlignment = Alignment.CenterVertically,
) {
    val ink = head.ink
    val muted = head.muted
    if (time != null) {
        Column {
            Text(time, style = Editorial.figure.copy(fontSize = TextSizes.Display, lineHeight = 44.sp, fontWeight = FontWeight.Light), color = ink, maxLines = 1, softWrap = false)
            if (!timeNote.isNullOrBlank()) Text(timeNote, fontSize = TextSizes.Note, lineHeight = 16.sp, color = muted, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(18.dp))
    }
    Column(Modifier.weight(1f)) {
        Text(title, style = HeadTitle.copy(fontSize = TextSizes.Body, lineHeight = 23.sp), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val note = detail?.takeIf { it.isNotBlank() }
        if (note != null || trailing != null || !eta.isNullOrBlank()) Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (note != null) {
                if (detailIcon != null) {
                    Icon(detailIcon, null, Modifier.size(13.dp), tint = muted)
                    Spacer(Modifier.width(3.dp))
                }
                Text(note, Modifier.weight(1f, fill = false), fontSize = TextSizes.Note, lineHeight = 17.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            trailing?.invoke()
            if (!eta.isNullOrBlank()) Text(
                if (note != null) " · $eta" else eta, fontSize = TextSizes.Note, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold,
                color = ink, maxLines = 1, softWrap = false,
            )
        }
    }
    if (arrow) Icon(Glyphs.ArrowRight, null, Modifier.size(16.dp), tint = muted)
}

/**
 * 大卡里的一行小事；[note] 非空时它自己当主角，标题加一句来源。[urgent] 在字的左边点一颗暖色的点。
 * [more] 是右端「还有 N 件」，点它走 [onMore]。
 */
@Composable
fun HeadLine(
    head: HeadState,
    text: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    urgent: Boolean = false,
    solo: Boolean = note != null,
    more: Int = 0,
    /** 右边那几个字换个说法，比如「2 件逾期」；不给就是「还有 N 件」。 */
    moreText: String? = null,
    onClick: (() -> Unit)? = null,
    onMore: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) = Row(
    modifier.fillMaxWidth().heightIn(min = if (note != null) 68.dp else if (solo) 46.dp else 40.dp).height(IntrinsicSize.Min),
    verticalAlignment = Alignment.CenterVertically,
) {
    val pad = if (solo) 11.dp else 9.dp
    Row(
        Modifier.weight(1f).fillMaxHeight()
            .then(if (onClick == null) Modifier else Modifier.headClick(onClick, onLongClick, onLongClickLabel))
            .padding(start = 18.dp, end = 8.dp, top = pad, bottom = pad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (urgent) {
            Dot(if (head.lightInk) WarmAccent else DzhzTheme.colors.danger, size = 7.dp)
            Spacer(Modifier.width(9.dp))
        }
        Column {
            val style = when {
                note != null -> HeadTitle.copy(fontSize = TextSizes.Body, lineHeight = 22.sp)
                solo -> HeadTitle.copy(fontSize = TextSizes.Small, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
                else -> HeadTitle.copy(fontSize = TextSizes.Note, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
            }
            Text(text, style = style, color = head.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (note != null) {
                Spacer(Modifier.height(2.dp))
                Text(note, fontSize = TextSizes.Note, lineHeight = 17.sp, color = head.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (more > 0 || onClick != null) Row(
        Modifier.fillMaxHeight()
            .clickable(remember { MutableInteractionSource() }, appSinkFeedback(sink = false), onClick = if (more > 0) onMore else onClick ?: onMore)
            .padding(start = 6.dp, end = CardEnd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (more > 0) Text(moreText ?: LocalUiWords.current.andMore(more), fontSize = TextSizes.Note, lineHeight = 18.sp, color = head.muted, maxLines = 1, softWrap = false)
        Icon(Glyphs.ArrowRight, null, Modifier.size(16.dp), tint = head.muted)
    }
}

@Composable
private fun Modifier.headClick(onClick: () -> Unit, onLongClick: (() -> Unit)?, label: String?): Modifier {
    val source = remember { MutableInteractionSource() }
    return if (onLongClick == null) clickable(source, appSinkFeedback(sink = false), onClick = onClick)
    else appCombinedClickable(source, appSinkFeedback(sink = false), onClick = onClick, onLongClick = onLongClick, onLongClickLabel = label)
}

private val HeadTitle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold)

/** 深色头图上提醒用的暖色，只画小竖条，不承字。 */
private val WarmAccent = Color(0xFFFFB4A6)
